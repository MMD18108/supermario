package com.mmd.chickenattack

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.*
import android.widget.Toast
import android.media.ToneGenerator
import android.media.AudioManager
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContentView(ChickenGameView())
    }
}

private data class Chicken(var x: Float, var y: Float, var speed: Float, var phase: Float, var hp: Int = 1)
private data class Shot(var x: Float, var y: Float, var vy: Float)
private data class Egg(var x: Float, var y: Float, var vy: Float)

class ChickenGameView : View {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rand = Random(System.currentTimeMillis())
    private val chickens = mutableListOf<Chicken>()
    private val shots = mutableListOf<Shot>()
    private val eggs = mutableListOf<Egg>()
    private val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 55)
    private var last = System.currentTimeMillis()
    private var spawn = 0f
    private var fire = 0f
    private var score = 0
    private var lives = 3
    private var level = 1
    private var playerX = 0f
    private var targetX = 0f
    private var gameOver = false
    private var paused = false
    private var pointerDown = false
    private var worldTime = 0f
    private var flash = 0f
    private val stars = Array(75) { floatArrayOf(rand.nextFloat(), rand.nextFloat(), rand.nextFloat()*2.5f+0.7f) }
    private val sky = intArrayOf(Color.rgb(13,25,61), Color.rgb(19,64,91), Color.rgb(67,35,86), Color.rgb(16,54,49))

    constructor(context: android.content.Context) : super(context) { isFocusable = true }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w=width.toFloat(); val h=height.toFloat()
        if (playerX==0f) { playerX=w/2; targetX=playerX }
        val now=System.currentTimeMillis(); val dt=((now-last).coerceAtMost(40))/1000f; last=now
        if (!gameOver && !paused) update(dt,w,h)
        drawBackground(c,w,h)
        chickens.forEach { drawChicken(c,it) }
        shots.forEach { p.color=Color.YELLOW; c.drawRoundRect(it.x-3,it.y-13,it.x+3,it.y+8,4f,4f,p); p.color=Color.WHITE; c.drawCircle(it.x,it.y-9,2f,p) }
        eggs.forEach { p.color=Color.rgb(255,205,105); c.drawOval(it.x-5,it.y-7,it.x+5,it.y+7,p) }
        drawPlane(c,playerX,h-75f)
        drawHud(c,w)
        if (gameOver) drawOverlay(c,w,h,"GAME OVER","Tap to play again")
        else if (paused) drawOverlay(c,w,h,"PAUSED","Tap to continue")
        postInvalidateDelayed(16)
    }

    private fun update(dt:Float,w:Float,h:Float) {
        worldTime+=dt; spawn+=dt; fire+=dt; flash=(flash-dt).coerceAtLeast(0f)
        playerX += (targetX-playerX)*min(1f,dt*11f)
        if (fire>0.20f) { fire=0f; shots.add(Shot(playerX,h-120f,-650f)) }
        if (spawn>max(0.42f,1.15f-level*0.045f)) { spawn=0f; chickens.add(Chicken(rand.nextFloat()*(w-90f)+45f,-50f,95f+level*9f,rand.nextFloat()*6.28f,if(level%5==0) 2 else 1)) }
        chickens.forEach { it.y+=it.speed*dt; it.x+=sin(worldTime*2+it.phase)*28f*dt
            if (rand.nextFloat()<dt*0.22f && it.y>0) eggs.add(Egg(it.x,it.y+20f,210f+level*8f)) }
        shots.forEach { it.y+=it.vy*dt }
        eggs.forEach { it.y+=it.vy*dt }
        val si=shots.iterator()
        while(si.hasNext()) { val s=si.next(); val hit=chickens.firstOrNull { abs(it.x-s.x)<29f && abs(it.y-s.y)<30f }
            if(hit!=null) { hit.hp--; si.remove(); if(hit.hp<=0){ chickens.remove(hit); score+=10; level=1+score/150; tone.startTone(ToneGenerator.TONE_PROP_BEEP,55) } }
            else if(s.y< -20) si.remove()
        }
        val ei=eggs.iterator()
        while(ei.hasNext()){val e=ei.next(); if(e.y>h-100 && abs(e.x-playerX)<35){ei.remove();lives--;flash=0.25f;if(lives<=0)gameOver=true} else if(e.y>h+20)ei.remove()}
        chickens.removeAll { if(it.y>h+10){ lives--; if(lives<=0)gameOver=true; true } else false }
    }

    private fun drawBackground(c:Canvas,w:Float,h:Float) {
        val world=((level-1)/5)%4
        p.shader=LinearGradient(0f,0f,0f,h,sky[world],Color.rgb(5,9,24),Shader.TileMode.CLAMP); c.drawRect(0f,0f,w,h,p); p.shader=null
        stars.forEachIndexed { i,s -> p.color=Color.argb(110+((sin(worldTime*2+i)*70).toInt()),255,255,255); c.drawCircle(s[0]*w,s[1]*h,s[2],p) }
        p.color=Color.argb(40,100,210,255); c.drawCircle(w*0.82f,h*0.22f,42f,p)
        p.color=Color.argb(30,255,255,255); for(i in 0..5)c.drawCircle((i*190f+worldTime*16)% (w+120)-50,h*0.25f+(i%3)*25f,22f,p)
        p.color=Color.argb(70,0,0,0); c.drawRect(0f,h-38f,w,h,p)
    }
    private fun drawChicken(c:Canvas,ch:Chicken){
        c.save(); c.translate(ch.x,ch.y)
        p.color=Color.rgb(250,238,205); c.drawOval(-24f,-19f,24f,20f,p)
        p.color=Color.WHITE; c.drawCircle(-8f,-5f,7f,p); c.drawCircle(9f,-5f,7f,p)
        p.color=Color.BLACK;c.drawCircle(-7f,-5f,2.5f,p);c.drawCircle(10f,-5f,2.5f,p)
        p.color=Color.rgb(245,145,35); val beak=Path().apply{moveTo(-4f,3f);lineTo(5f,3f);lineTo(0f,11f);close()};c.drawPath(beak,p)
        p.color=Color.RED; c.drawOval(-10f,-29f,0f,-16f,p);c.drawOval(1f,-31f,11f,-16f,p)
        p.color=Color.rgb(220,70,55);c.drawOval(-35f,-5f,-17f,9f,p);c.drawOval(17f,-5f,35f,9f,p)
        c.restore()
    }
    private fun drawPlane(c:Canvas,x:Float,y:Float){
        c.save();c.translate(x,y)
        p.color=Color.rgb(55,190,245); val body=Path().apply{moveTo(0f,-43f);lineTo(17f,22f);lineTo(7f,17f);lineTo(0f,25f);lineTo(-7f,17f);lineTo(-17f,22f);close()};c.drawPath(body,p)
        p.color=Color.rgb(225,240,255);c.drawOval(-7f,-20f,7f,6f,p)
        p.color=Color.rgb(35,110,190);c.drawRoundRect(-34f,5f,34f,15f,7f,7f,p)
        p.color=Color.YELLOW;c.drawCircle(0f,-33f,4f,p)
        c.restore()
    }
    private fun drawHud(c:Canvas,w:Float){
        p.typeface=Typeface.create("sans-serif-black",Typeface.BOLD);p.textSize=23f;p.color=Color.WHITE
        c.drawText("MMD CHICKEN ATTACK",22f,34f,p)
        p.textSize=18f;p.color=Color.YELLOW;c.drawText("SCORE  $score",22f,63f,p)
        p.color=Color.WHITE;c.drawText("LEVEL  $level",w/2-45f,34f,p)
        p.color=Color.rgb(255,105,105);c.drawText("♥  $lives",w-95f,34f,p)
        p.color=Color.argb(150,255,255,255);p.textSize=12f;c.drawText("DRAG TO MOVE  •  AUTO FIRE",w/2-85f,height-15f,p)
    }
    private fun drawOverlay(c:Canvas,w:Float,h:Float,title:String,sub:String){
        p.color=Color.argb(190,0,0,0);c.drawRect(0f,0f,w,h,p)
        p.textAlign=Paint.Align.CENTER;p.typeface=Typeface.create("sans-serif-black",Typeface.BOLD);p.textSize=42f;p.color=Color.YELLOW;c.drawText(title,w/2,h/2-10,p)
        p.textSize=19f;p.color=Color.WHITE;c.drawText(sub,w/2,h/2+30,p);p.textAlign=Paint.Align.LEFT
    }
    override fun onTouchEvent(e:MotionEvent):Boolean{
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE->{pointerDown=true; if(gameOver){reset();return true}; if(paused){paused=false;return true}; targetX=e.x.coerceIn(35f,width-35f);return true}
            MotionEvent.ACTION_UP->{pointerDown=false;return true}
        };return true
    }
    private fun reset(){chickens.clear();shots.clear();eggs.clear();score=0;level=1;lives=3;gameOver=false;paused=false;spawn=0f;fire=0f;playerX=width/2f;targetX=playerX}
    override fun onDetachedFromWindow(){tone.release();super.onDetachedFromWindow()}
}
