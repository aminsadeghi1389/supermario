package com.amin.supermario

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        setContentView(MarioGameView(this) { finish() })
    }
}

private data class Coin(var x: Float, var y: Float, val radius: Float)

private class MarioGameView(context: Context, private val exitGame: () -> Unit) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val coins = mutableListOf<Coin>()
    private var score = 0
    private var lives = 3
    private var paused = false
    private var gameOver = false
    private var playerX = 0f
    private var playerY = 0f
    private var velocityY = 0f
    private var direction = 0
    private var fast = false
    private var lastFrame = 0L
    private var spawnTimer = 0f
    private var time = 0f
    private var w = 0f
    private var h = 0f
    private val ground get() = h * .79f
    private val level get() = score / 10 + 1
    private val world get() = ((level - 1) / 10) % 6
    private val tick = object : Runnable {
        override fun run() { invalidate(); postDelayed(this, 16L) }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); post(tick) }
    override fun onDetachedFromWindow() { removeCallbacks(tick); super.onDetachedFromWindow() }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        w = width.toFloat(); h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (playerX == 0f) { playerX = w / 2f; playerY = ground - h * .075f }
        val now = System.nanoTime()
        val dt = if (lastFrame == 0L) .016f else min((now-lastFrame)/1e9f, .04f)
        lastFrame = now
        if (!paused && !gameOver) update(dt)
        drawWorld(c); drawCoins(c); drawHero(c); drawHud(c)
        if (paused) overlay(c, "PAUSED", "Tap PLAY to continue")
        if (gameOver) overlay(c, "GAME OVER", "Tap RESTART to try again")
    }

    private fun update(dt: Float) {
        time += dt
        val speed = if (fast) 650f else 390f
        playerX = (playerX + direction * speed * dt).coerceIn(30f, w-30f)
        velocityY += 1450f * dt
        playerY += velocityY * dt
        val floor = ground - h*.075f
        if (playerY >= floor) { playerY = floor; velocityY = 0f }
        spawnTimer += dt
        if (spawnTimer >= max(.32f, 1.05f-(level-1)*.035f)) {
            spawnTimer = 0f
            val r = w*.027f
            coins.add(Coin(Random.nextFloat()*(w-r*4)+r*2, -r, r))
        }
        val iterator = coins.iterator()
        while (iterator.hasNext()) {
            val coin = iterator.next()
            coin.y += (220f+(level-1)*23f)*dt
            val dx = coin.x-playerX
            val dy = coin.y-(playerY-h*.015f)
            val hit = coin.radius+w*.055f
            if (dx*dx+dy*dy < hit*hit) { score++; iterator.remove() }
            else if (coin.y > ground) { lives--; iterator.remove(); if (lives<=0) gameOver=true }
        }
    }

    private fun drawWorld(c: Canvas) {
        val skies = intArrayOf(Color.rgb(104,196,255),Color.rgb(255,190,105),Color.rgb(137,206,242),Color.rgb(67,111,102),Color.rgb(72,43,52),Color.rgb(24,31,82))
        val lands = intArrayOf(Color.rgb(67,177,82),Color.rgb(218,164,75),Color.rgb(225,243,250),Color.rgb(35,91,67),Color.rgb(119,53,43),Color.rgb(55,62,126))
        c.drawColor(skies[world])
        paint.color = Color.argb(55,255,255,255)
        for (i in 0..5) c.drawCircle((i*173f+time*(8+i))%(w+100)-50,h*(.13f+(i%3)*.07f),32f,paint)
        paint.color = lands[world]
        c.drawRect(0f,ground,w,h,paint)
        for (i in 0..4) c.drawCircle(i*w/3.5f-35f,ground-12f,w*.12f,paint)
        when(world) {
            0 -> for(i in 0..2) mushroom(c,w*(.18f+i*.31f),ground-25f,1f+(i%2)*.3f)
            1 -> for(i in 0..4) { val x=i*w/4f+20; paint.color=Color.rgb(49,143,80); c.drawRect(x,ground-65,x+14,ground,paint); c.drawCircle(x+7,ground-69,28f,paint) }
            2 -> { paint.color=Color.WHITE; for(i in 0..12)c.drawCircle((i*91f)%w,(i*67f)%(ground-30),3f,paint) }
            3 -> for(i in 0..5) { val x=i*w/5; paint.color=Color.rgb(31,75,55); c.drawRect(x,ground-105,x+13,ground,paint); c.drawCircle(x+6,ground-110,38f,paint) }
            4 -> { paint.color=Color.rgb(255,107,40); c.drawOval(RectF(w*.15f,ground-24,w*.34f,ground+15),paint); c.drawOval(RectF(w*.7f,ground-32,w*.9f,ground+12),paint) }
            else -> { paint.color=Color.rgb(245,245,180); for(i in 0..16)c.drawCircle((i*79f)%w,(i*113f)%(ground-30),2.5f,paint); c.drawCircle(w*.82f,h*.16f,30f,paint) }
        }
    }

    private fun mushroom(c:Canvas,x:Float,y:Float,s:Float) {
        paint.color=Color.rgb(255,245,218); c.drawRoundRect(x-12*s,y-25*s,x+12*s,y+4*s,7f,7f,paint)
        paint.color=Color.rgb(220,65,65); c.drawOval(RectF(x-25*s,y-40*s,x+25*s,y-12*s),paint)
        paint.color=Color.WHITE; c.drawCircle(x-9*s,y-27*s,4*s,paint); c.drawCircle(x+9*s,y-27*s,4*s,paint)
    }

    private fun drawCoins(c:Canvas) {
        coins.forEach { coin ->
            paint.color=Color.rgb(255,190,25); c.drawCircle(coin.x,coin.y,coin.radius,paint)
            paint.color=Color.rgb(255,235,105); c.drawCircle(coin.x,coin.y,coin.radius*.69f,paint)
            paint.color=Color.rgb(205,132,15); paint.textSize=coin.radius*1.25f; paint.textAlign=Paint.Align.CENTER
            c.drawText("$",coin.x,coin.y+coin.radius*.42f,paint)
        }
    }

    private fun drawHero(c:Canvas) {
        val x=playerX; val y=playerY; val s=w/360f
        paint.color=Color.argb(65,0,0,0); c.drawOval(RectF(x-26*s,ground-8*s,x+26*s,ground+4*s),paint)
        paint.color=Color.rgb(91,45,28); c.drawRoundRect(x-25*s,y+28*s,x-2*s,y+39*s,4*s,4*s,paint); c.drawRoundRect(x+2*s,y+28*s,x+25*s,y+39*s,4*s,4*s,paint)
        paint.color=Color.rgb(40,92,205); c.drawRoundRect(x-19*s,y+3*s,x+19*s,y+32*s,6*s,6*s,paint)
        paint.color=Color.rgb(245,190,135); c.drawRoundRect(x-17*s,y-25*s,x+17*s,y+9*s,7*s,7*s,paint)
        paint.color=Color.rgb(205,48,48); c.drawRect(x-19*s,y-35*s,x+19*s,y-25*s,paint); c.drawRoundRect(x-14*s,y-46*s,x+18*s,y-30*s,5*s,5*s,paint)
        paint.color=Color.WHITE; c.drawCircle(x+7*s,y-14*s,4*s,paint); paint.color=Color.BLACK; c.drawCircle(x+8*s,y-14*s,1.8f*s,paint)
        paint.color=Color.rgb(255,220,65); c.drawCircle(x-10*s,y+8*s,4*s,paint); c.drawCircle(x+10*s,y+8*s,4*s,paint)
    }

    private fun button(c:Canvas,x:Float,y:Float,width:Float,height:Float,label:String,color:Int) {
        paint.color=color; c.drawRoundRect(RectF(x,y,x+width,y+height),13f,13f,paint)
        paint.color=Color.WHITE; paint.textAlign=Paint.Align.CENTER; paint.textSize=if(label.length>4)12f else 14f; paint.isFakeBoldText=true
        c.drawText(label,x+width/2,y+height/2+5,paint); paint.isFakeBoldText=false
    }

    private fun drawHud(c:Canvas) {
        paint.color=Color.argb(190,15,23,42); c.drawRoundRect(RectF(14f,18f,w-14f,83f),18f,18f,paint)
        paint.color=Color.WHITE; paint.textAlign=Paint.Align.LEFT; paint.textSize=19f; paint.isFakeBoldText=true
        c.drawText("COINS  $score",29f,45f,paint); paint.textSize=14f; paint.isFakeBoldText=false
        c.drawText("LEVEL  $level",29f,68f,paint); paint.textAlign=Paint.Align.CENTER; c.drawText("WORLD ${world+1}",w*.57f,58f,paint)
        paint.textAlign=Paint.Align.RIGHT; c.drawText("♥ ".repeat(lives).trim(),w-106f,58f,paint)
        button(c,w-91f,101f,72f,37f,if(paused)"PLAY" else "PAUSE",Color.rgb(38,63,105))
        button(c,w-91f,145f,72f,37f,"EXIT",Color.rgb(165,48,48))
        val y=h*.87f
        button(c,w*.08f,y,w*.2f,54f,"LEFT",Color.rgb(38,63,105))
        button(c,w*.31f,y,w*.2f,54f,"JUMP",Color.rgb(34,128,83))
        button(c,w*.54f,y,w*.2f,54f,"FAST",Color.rgb(183,104,24))
        button(c,w*.77f,y,w*.17f,54f,"RIGHT",Color.rgb(38,63,105))
        paint.color=Color.WHITE; paint.textAlign=Paint.Align.CENTER; paint.textSize=11f
        c.drawText("Touch LEFT / RIGHT to move  •  FAST to dash",w/2,h*.87f+75f,paint)
    }

    private fun overlay(c:Canvas,title:String,subtitle:String) {
        paint.color=Color.argb(190,4,10,25); c.drawRect(0f,0f,w,h,paint)
        paint.color=Color.WHITE; paint.textAlign=Paint.Align.CENTER; paint.textSize=34f; paint.isFakeBoldText=true
        c.drawText(title,w/2,h*.43f,paint); paint.textSize=16f; paint.isFakeBoldText=false
        c.drawText(subtitle,w/2,h*.49f,paint)
        button(c,w*.27f,h*.55f,w*.46f,55f,if(gameOver)"RESTART" else "PLAY",Color.rgb(34,128,83))
    }

    override fun onTouchEvent(event:MotionEvent):Boolean {
        val x=event.x; val y=event.y
        if(event.action==MotionEvent.ACTION_UP || event.action==MotionEvent.ACTION_CANCEL) { direction=0; fast=false; return true }
        if(event.action==MotionEvent.ACTION_DOWN) {
            if(x>w-105f && y in 90f..140f) { if(!gameOver)paused=!paused; return true }
            if(x>w-105f && y in 140f..195f) { exitGame(); return true }
            if((paused||gameOver) && y in h*.52f..h*.68f) { if(gameOver)reset() else paused=false; return true }
            if(paused||gameOver)return true
            if(y>=h*.83f) when {
                x<w*.29f -> direction=-1
                x<w*.52f -> jump()
                x<w*.76f -> fast=true
                else -> direction=1
            } else direction=if(x<w/2)-1 else 1
        } else if(event.action==MotionEvent.ACTION_MOVE && y>=h*.83f && !paused && !gameOver) {
            direction=when { x<w*.29f -> -1; x>=w*.76f -> 1; else -> 0 }
            fast=x in w*.52f..w*.76f
        }
        return true
    }

    private fun jump() { if(playerY>=ground-h*.08f-2f) velocityY=-h*1.25f }
    private fun reset() {
        score=0; lives=3; coins.clear(); gameOver=false; paused=false
        playerX=w/2; playerY=ground-h*.075f; velocityY=0f; spawnTimer=0f
    }
}
