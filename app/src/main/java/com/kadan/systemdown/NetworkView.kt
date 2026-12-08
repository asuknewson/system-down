package com.kadan.systemdown

import android.content.Context
import android.graphics.*
import android.view.View
import android.view.MotionEvent
import android.os.SystemClock
import kotlin.math.*

class NetworkView(context: Context, private val engine: GameEngine, private val select: (Int)->Unit): View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val nodes = listOf(.5f to .48f, .5f to .15f, .83f to .30f, .17f to .69f, .5f to .82f, .83f to .69f, .17f to .30f)
    var running = true
    private val blue = Color.rgb(74,217,255)
    private val red = Color.rgb(255,83,107)
    init { contentDescription = "Network diagram. Select a support ticket below to repair devices."; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
    private val diagramScale get() = min(width / 340f, height / 260f)
    private val diagramLeft get() = (width - 340f * diagramScale) / 2f
    private val diagramTop get() = (height - 260f * diagramScale) / 2f

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        if (width == 0 || height == 0) return
        c.save(); c.translate(diagramLeft, diagramTop); c.scale(diagramScale, diagramScale)
        p.style=Paint.Style.FILL; p.color=Color.rgb(8,23,38); c.drawRoundRect(0f,0f,340f,260f,14f,14f,p)
        p.color=Color.rgb(19,43,62); p.strokeWidth=.7f
        for (x in 0..340 step 20) c.drawLine(x.toFloat(),0f,x.toFloat(),260f,p)
        for (y in 0..260 step 20) c.drawLine(0f,y.toFloat(),340f,y.toFloat(),p)
        val phase = (SystemClock.uptimeMillis()%1600L)/1600f
        val center=nodes[0]; val cx=center.first*340; val cy=center.second*260
        for(i in 1 until nodes.size) {
            val x=nodes[i].first*340; val y=nodes[i].second*260
            val bad=engine.tickets.any { it.device==i } || engine.tickets.any { it.device==0 }
            p.color=if(bad) Color.rgb(122,45,64) else Color.rgb(27,100,135); p.strokeWidth=2f; c.drawLine(cx,cy,x,y,p)
            if(!bad){p.color=blue;c.drawCircle(cx+(x-cx)*phase,cy+(y-cy)*phase,3f,p)}
        }
        nodes.forEachIndexed { i, n ->
            val x=n.first*340; val y=n.second*260; val bad=engine.tickets.any { it.device==i }; val color=if(bad) red else blue
            p.style=Paint.Style.STROKE; p.strokeWidth=1.5f; p.color=color; p.alpha=if(bad) (95+150*abs(sin(phase*PI)).toFloat()).toInt() else 75
            c.drawCircle(x,y,if(bad) 27+phase*5 else 24f,p); p.alpha=255; p.style=Paint.Style.FILL
            p.color=Color.rgb(13,35,53); c.drawRoundRect(x-19,y-17,x+19,y+15,5f,5f,p)
            p.style=Paint.Style.STROKE; p.color=color; p.strokeWidth=1.6f; c.drawRoundRect(x-19,y-17,x+19,y+15,5f,5f,p); p.style=Paint.Style.FILL
            for(j in 0..2){p.color=color;c.drawRoundRect(x-13,y-12+j*9,x+12,y-7+j*9,2f,2f,p);p.color=Color.rgb(13,35,53);c.drawCircle(x+8,y-9.5f+j*9,1.6f,p)}
            p.color=if(bad) red else Color.rgb(200,228,244);p.textSize=10.5f;p.textAlign=Paint.Align.CENTER;p.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);c.drawText(engine.devices[i].name,x,y+31,p)
            if(bad){p.color=red;c.drawCircle(x+20,y-18,8f,p);p.color=Color.WHITE;p.textSize=12f;c.drawText("!",x+20,y-14,p)}
        }
        c.restore(); if(running) postInvalidateDelayed(33)
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if(e.action==MotionEvent.ACTION_UP){
            if (diagramScale <= 0f) return true
            val x = (e.x - diagramLeft) / (340f * diagramScale)
            val y = (e.y - diagramTop) / (260f * diagramScale)
            if (x !in 0f..1f || y !in 0f..1f) return true
             val nearest=nodes.indices.minByOrNull { (nodes[it].first-x).pow(2)+(nodes[it].second-y).pow(2) } ?: return true
            val n=nodes[nearest]; if(abs(n.first-x)<.12f && abs(n.second-y)<.14f){performClick();select(nearest)};return true}
        return e.action==MotionEvent.ACTION_DOWN || super.onTouchEvent(e)
    }
    override fun performClick(): Boolean { super.performClick();return true }
}
