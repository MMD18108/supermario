package com.i1pex.supermario

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        setContentView(CoinGameView(this))
    }
    @Deprecated("Deprecated in Android")
    override fun onBackPressed() { finish() }
}

private data class Coin(var x: Float, var y: Float, val radius: Float, var speed: Float)

private class CoinGameView(private val host: Activity) : View(host) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val coins = mutableListOf<Coin>()
    private val random = Random(System.currentTimeMillis())
    private var score = 0
    private var level = 1
    private var playerX = 0f
    private var targetX = 0f
    private var ready = false
    private var spawn = 0f
    private var lastTime = 0L
    private val exit = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = System.nanoTime()
        val dt = if (lastTime == 0L) 0.016f else ((now-lastTime)/1e9f).coerceIn(0f,0.04f)
        lastTime = now
        if (!ready) { playerX = width/2f; targetX = playerX; ready = true }
        drawBackground(canvas)
        update(dt)
        coins.forEach { drawCoin(canvas,it) }
        drawMario(canvas,playerX,height*0.82f)
        drawHud(canvas)
        postInvalidateDelayed(16)
    }

    private fun update(dt: Float) {
        val w=width.toFloat(); val h=height.toFloat()
        playerX += (targetX-playerX)*minOf(1f,dt*14f)
        playerX=playerX.coerceIn(42f,w-42f)
        spawn += dt
        val interval=(0.95f-(level-1)*0.055f).coerceAtLeast(0.23f)
        if(spawn>=interval) {
            spawn=0f
            val r=18f+random.nextFloat()*5f
            coins.add(Coin(40f+random.nextFloat()*(w-80f),-r*2,r,190f+level*34f+random.nextFloat()*80f))
        }
        val it=coins.iterator()
        while(it.hasNext()) {
            val coin=it.next(); coin.y+=coin.speed*dt
            if(abs(coin.x-playerX)<43f && abs(coin.y-h*0.82f)<48f) {
                score++; level=score/10+1; it.remove()
            } else if(coin.y>h+50f) it.remove()
        }
    }

    private fun drawBackground(c:Canvas) {
        val w=width.toFloat(); val h=height.toFloat()
        c.drawColor(Color.rgb(105,211,247))
        paint.color=Color.rgb(255,239,151); c.drawCircle(w*.78f,h*.17f,48f,paint)
        drawCloud(c,w*.16f,h*.18f,1f); drawCloud(c,w*.63f,h*.31f,.7f)
        paint.color=Color.rgb(116,204,120); c.drawOval(-w*.25f,h*.62f,w*.56f,h*.98f,paint)
        paint.color=Color.rgb(66,171,103); c.drawOval(w*.35f,h*.60f,w*1.2f,h*.98f,paint)
        paint.color=Color.rgb(45,143,80); c.drawRect(0f,h*.91f,w,h,paint)
        paint.color=Color.rgb(163,231,103); c.drawRect(0f,h*.90f,w,h*.925f,paint)
        for(i in 0..3) {
            val x=w*(.12f+i*.25f); val y=h*(.47f+(i%2)*.11f)
            paint.color=Color.rgb(191,103,54); c.drawRoundRect(x,y,x+48,y+36,5f,5f,paint)
            paint.color=Color.rgb(255,193,111); paint.style=Paint.Style.STROKE; paint.strokeWidth=3f
            c.drawRoundRect(x,y,x+48,y+36,5f,5f,paint); paint.style=Paint.Style.FILL
        }
    }

    private fun drawCloud(c:Canvas,x:Float,y:Float,s:Float) {
        paint.color=Color.WHITE
        c.drawCircle(x,y,20*s,paint); c.drawCircle(x+23*s,y-9*s,27*s,paint)
        c.drawCircle(x+48*s,y,20*s,paint); c.drawRoundRect(x-14*s,y,x+62*s,y+18*s,10f,10f,paint)
    }

    private fun drawCoin(c:Canvas,coin:Coin) {
        paint.color=Color.rgb(185,112,15)
        c.drawOval(coin.x-coin.radius,coin.y-coin.radius*1.25f,coin.x+coin.radius,coin.y+coin.radius*1.25f,paint)
        paint.color=Color.rgb(255,213,45)
        c.drawOval(coin.x-coin.radius*.72f,coin.y-coin.radius*1.08f,coin.x+coin.radius*.72f,coin.y+coin.radius*1.08f,paint)
        paint.color=Color.rgb(255,247,184); paint.textAlign=Paint.Align.CENTER; paint.textSize=coin.radius*1.2f
        c.drawText("$",coin.x,coin.y+coin.radius*.42f,paint)
    }

    private fun drawMario(c:Canvas,x:Float,y:Float) {
        c.save(); c.translate(x,y)
        paint.color=0x55305B43; c.drawOval(-35f,43f,35f,54f,paint)
        paint.color=Color.rgb(92,53,37)
        c.drawRoundRect(-30f,25f,-3f,47f,8f,8f,paint); c.drawRoundRect(5f,25f,32f,47f,8f,8f,paint)
        paint.color=Color.rgb(38,99,196); c.drawRoundRect(-27f,-7f,27f,35f,9f,9f,paint)
        paint.color=Color.rgb(242,192,60); c.drawCircle(-14f,1f,4f,paint); c.drawCircle(14f,1f,4f,paint)
        paint.color=Color.rgb(225,58,49)
        c.drawRoundRect(-35f,-20f,-21f,14f,7f,7f,paint); c.drawRoundRect(21f,-20f,35f,14f,7f,7f,paint)
        paint.color=Color.rgb(246,188,128); c.drawRoundRect(-23f,-53f,23f,-8f,13f,13f,paint)
        paint.color=Color.rgb(91,52,36); c.drawRoundRect(-25f,-43f,-18f,-15f,5f,5f,paint)
        c.drawRoundRect(18f,-43f,25f,-15f,5f,5f,paint); c.drawRoundRect(-15f,-20f,15f,-11f,6f,6f,paint)
        paint.color=Color.WHITE; c.drawCircle(-10f,-37f,5f,paint); c.drawCircle(10f,-37f,5f,paint)
        paint.color=Color.rgb(40,47,62); c.drawCircle(-9f,-37f,2.4f,paint); c.drawCircle(11f,-37f,2.4f,paint)
        paint.color=Color.rgb(220,48,43); c.drawRoundRect(-29f,-66f,29f,-43f,10f,10f,paint)
        c.drawRoundRect(-35f,-49f,35f,-42f,5f,5f,paint)
        c.restore()
    }

    private fun drawHud(c:Canvas) {
        val w=width.toFloat()
        paint.color=0xDD15365A.toInt(); c.drawRoundRect(18f,18f,w-18f,103f,22f,22f,paint)
        paint.color=Color.WHITE; paint.typeface=android.graphics.Typeface.DEFAULT_BOLD
        paint.textAlign=Paint.Align.LEFT; paint.textSize=24f
        c.drawText("COINS  $score",36f,53f,paint)
        paint.color=Color.rgb(255,224,119); paint.textSize=17f
        c.drawText("LEVEL  $level",38f,82f,paint)
        exit.set(w-112f,31f,w-30f,78f)
        paint.color=Color.rgb(224,64,54); c.drawRoundRect(exit,14f,14f,paint)
        paint.color=Color.WHITE; paint.textAlign=Paint.Align.CENTER; paint.textSize=15f
        c.drawText("EXIT",exit.centerX(),exit.centerY()+5f,paint)
        paint.color=0xAA15365A.toInt(); paint.textSize=13f
        c.drawText("TOUCH TO MOVE",w/2f,height*.72f,paint)
    }

    override fun onTouchEvent(event:MotionEvent):Boolean {
        when(event.action) {
            MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE -> {
                if(event.action==MotionEvent.ACTION_DOWN && exit.contains(event.x,event.y)) { host.finish(); return true }
                targetX=event.x.coerceIn(42f,width-42f); invalidate(); return true
            }
            MotionEvent.ACTION_UP -> return true
        }
        return true
    }
}
