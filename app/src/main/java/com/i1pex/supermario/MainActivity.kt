package com.mmd.chickenattack

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.random.Random
import kotlin.math.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContentView(ChickenAttackView(this))
    }
}

private data class Shot(var x:Float,var y:Float,var vy:Float)
private data class Chicken(var x:Float,var y:Float,var vx:Float,var hp:Int=1,var eggTimer:Float=1.5f)
private data class Egg(var x:Float,var y:Float,var vy:Float)
private data class Boom(var x:Float,var y:Float,var age:Float=0f)

private class ChickenAttackView(context: Activity) : View(context) {
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val rng=Random(System.currentTimeMillis())
    private val shots= mutableListOf<Shot>()
    private val chickens= mutableListOf<Chicken>()
    private val eggs= mutableListOf<Egg>()
    private val booms= mutableListOf<Boom>()
    private val tone=ToneGenerator(AudioManager.STREAM_MUSIC,65)
    private var playerX=0f; private var targetX=0f
    private var score=0; private var lives=3; private var level=1
    private var state=0 // 0 title, 1 playing, 2 game over
    private var last=0L; private var spawn=0f; private var fire=0f
    private var touchDown=false
    private val stars=ArrayList<FloatArray>()
    override fun onDetachedFromWindow(){ tone.release(); super.onDetachedFromWindow() }

    override fun onDraw(c:Canvas){
        super.onDraw(c)
        val now=System.nanoTime(); val dt=if(last==0L) .016f else ((now-last)/1e9f).coerceIn(0f,.04f); last=now
        if(width==0||height==0)return
        if(stars.isEmpty()) repeat(75){stars.add(floatArrayOf(rng.nextFloat()*width,rng.nextFloat()*height,rng.nextFloat()*2+1))}
        background(c,dt)
        if(state==1) update(dt)
        chickens.forEach{drawChicken(c,it)}
        shots.forEach{p.color=Color.rgb(80,255,255); c.drawRoundRect(it.x-3,it.y-12,it.x+3,it.y+12,3f,3f,p)}
        eggs.forEach{p.color=Color.rgb(255,195,70);c.drawOval(it.x-6,it.y-8,it.x+6,it.y+8,p)}
        booms.forEach{val r=12+it.age*65;p.color=Color.argb((255*(1-it.age/.42f)).toInt().coerceIn(0,255),255,145,35);c.drawCircle(it.x,it.y,r,p);p.color=Color.YELLOW;c.drawCircle(it.x,it.y,r*.48f,p)}
        if(state!=0) drawPlane(c,playerX,height*.84f)
        hud(c)
        if(state==0) overlay(c,"MMD CHICKEN ATTACK","Tap to start • Move your finger to fly")
        if(state==2) overlay(c,"GAME OVER","Score $score  •  Tap to play again")
        postInvalidateDelayed(16)
    }

    private fun background(c:Canvas,dt:Float){
        c.drawColor(Color.rgb(5,12,39))
        p.color=Color.rgb(16,35,79);c.drawRect(0f,height*.62f,width.toFloat(),height.toFloat(),p)
        stars.forEach{it[1]+=it[2]*dt*18;if(it[1]>height)it[1]=0f;p.color=Color.argb(150,180,220,255);c.drawCircle(it[0],it[1],it[2],p)}
        p.color=Color.rgb(28,48,96);c.drawCircle(width*.78f,height*.24f,42f,p)
        p.color=Color.rgb(70,93,145);c.drawCircle(width*.78f-12,height*.24f-10,7f,p)
        p.color=Color.rgb(18,30,65);c.drawRect(0f,height*.96f,width.toFloat(),height.toFloat(),p)
    }
    private fun update(dt:Float){
        playerX+=(targetX-playerX)*min(1f,dt*10);playerX=playerX.coerceIn(42f,width-42f)
        fire+=dt;if(fire>.19f){fire=0f;shots.add(Shot(playerX,height*.79f,-620f));tone.startTone(ToneGenerator.TONE_PROP_BEEP,35)}
        spawn+=dt
        val interval=max(.35f,1.15f-level*.055f)
        if(spawn>interval){spawn=0f
            val row=1+(level/3).coerceAtMost(2)
            repeat(row){val x=45+rng.nextFloat()*(width-90);chickens.add(Chicken(x,-35f,(if(rng.nextBoolean())1 else -1)*(45+level*5f)))}
        }
        val si=shots.iterator();while(si.hasNext()){val s=si.next();s.y+=s.vy*dt;if(s.y< -20)si.remove()}
        val ci=chickens.iterator();while(ci.hasNext()){val ch=ci.next();ch.x+=ch.vx*dt
            if(ch.x<35||ch.x>width-35)ch.vx=-ch.vx
            ch.y+= (18+level*2)*dt;ch.eggTimer-=dt
            if(ch.eggTimer<=0){eggs.add(Egg(ch.x,ch.y+15,210f+level*9));ch.eggTimer=2.2f+rng.nextFloat()}
            val hit=shots.firstOrNull{abs(it.x-ch.x)<27&&abs(it.y-ch.y)<24}
            if(hit!=null){shots.remove(hit);ci.remove();score+=10;level=1+score/150;booms.add(Boom(ch.x,ch.y));tone.startTone(ToneGenerator.TONE_PROP_ACK,80)}
            else if(ch.y>height+40){ci.remove()}
        }
        val ei=eggs.iterator();while(ei.hasNext()){val e=ei.next();e.y+=e.vy*dt;if(e.y>height+10){ei.remove();continue}
            if(abs(e.x-playerX)<28&&abs(e.y-height*.84f)<25){ei.remove();lives--;booms.add(Boom(playerX,height*.84f));tone.startTone(ToneGenerator.TONE_SUP_ERROR,180);if(lives<=0)state=2}
        }
        booms.forEach{it.age+=dt};booms.removeAll{it.age>.42f}
    }
    private fun drawChicken(c:Canvas,ch:Chicken){
        c.save();c.translate(ch.x,ch.y)
        p.color=Color.rgb(245,239,215);c.drawOval(-23f,-19f,23f,20f,p)
        p.color=Color.rgb(220,65,48);c.drawOval(-9f,-31f,8f,-12f,p);c.drawCircle(-5f,-27f,8f,p)
        p.color=Color.rgb(242,177,45);val beak=Path().apply{moveTo(18f,-5f);lineTo(32f,1f);lineTo(17f,6f);close()};c.drawPath(beak,p)
        p.color=Color.BLACK;c.drawCircle(11f,-8f,3f,p)
        p.color=Color.rgb(225,155,48);c.drawOval(-12f,12f,2f,25f,p);c.drawOval(7f,12f,21f,25f,p)
        p.color=Color.rgb(180,205,225);c.drawOval(-29f,-4f,-10f,9f,p);c.drawOval(4f,-4f,29f,9f,p)
        c.restore()
    }
    private fun drawPlane(c:Canvas,x:Float,y:Float){
        c.save();c.translate(x,y)
        p.color=Color.rgb(30,180,235)
        val wing=Path().apply{moveTo(-42f,18f);lineTo(-18f,-5f);lineTo(18f,-5f);lineTo(42f,18f);lineTo(27f,25f);lineTo(-27f,25f);close()};c.drawPath(wing,p)
        p.color=Color.rgb(225,239,250);c.drawRoundRect(-13f,-43f,13f,29f,12f,12f,p)
        p.color=Color.rgb(255,172,40);c.drawRoundRect(-8f,-31f,8f,-10f,7f,7f,p)
        p.color=Color.rgb(40,100,170);c.drawRoundRect(-8f,17f,8f,33f,4f,4f,p)
        p.color=Color.rgb(255,210,65);c.drawCircle(0f,-40f,5f,p)
        c.restore()
    }
    private fun hud(c:Canvas){
        p.color=0xCC101D3A.toInt();c.drawRoundRect(14f,12f, width-14f,57f,13f,13f,p)
        p.color=Color.WHITE;p.textSize=20f;p.typeface=android.graphics.Typeface.DEFAULT_BOLD;p.textAlign=Paint.Align.LEFT
        c.drawText("SCORE  $score",28f,41f,p);p.textAlign=Paint.Align.CENTER;c.drawText("LEVEL $level",width/2f,41f,p)
        p.textAlign=Paint.Align.RIGHT;p.color=Color.rgb(255,120,110);c.drawText("♥ ".repeat(lives),width-28f,41f,p)
    }
    private fun overlay(c:Canvas,title:String,sub:String){
        p.color=0xD9000718.toInt();c.drawRect(0f,0f,width.toFloat(),height.toFloat(),p)
        p.textAlign=Paint.Align.CENTER;p.typeface=android.graphics.Typeface.DEFAULT_BOLD
        p.color=Color.rgb(255,207,66);p.textSize=min(width*.075f,48f);c.drawText(title,width/2f,height*.43f,p)
        p.color=Color.WHITE;p.textSize=20f;c.drawText(sub,width/2f,height*.55f,p)
        p.color=Color.rgb(118,222,255);p.textSize=15f;c.drawText("DRAG TO MOVE  •  AUTO FIRE",width/2f,height*.65f,p)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        when(e.action){
            MotionEvent.ACTION_DOWN->{touchDown=true;if(state!=1){reset();state=1};targetX=e.x;return true}
            MotionEvent.ACTION_MOVE->{if(touchDown)targetX=e.x;return true}
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{touchDown=false;return true}
        };return true
    }
    private fun reset(){shots.clear();chickens.clear();eggs.clear();booms.clear();score=0;level=1;lives=3;spawn=0f;fire=0f;playerX=width/2f;targetX=playerX}
}
