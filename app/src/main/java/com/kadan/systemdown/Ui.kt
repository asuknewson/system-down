package com.kadan.systemdown

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.*

internal val BG=Color.rgb(7,18,31)
internal val PANEL=Color.rgb(15,33,51)
internal val CYAN=Color.rgb(74,217,255)
internal val MUTED=Color.rgb(153,179,197)
internal val RED=Color.rgb(255,83,107)
internal val WHITE=Color.rgb(234,246,255)
internal fun Activity.dp(n:Int)= (n*resources.displayMetrics.density+.5f).toInt()
internal fun Activity.shape(color:Int, stroke:Int=0, radius:Int=12)=GradientDrawable().apply { setColor(color); cornerRadius=dp(radius).toFloat(); if(stroke!=0)setStroke(dp(1),stroke) }
internal fun Activity.text(s:String, size:Float=16f, color:Int=WHITE, bold:Boolean=false)=TextView(this).apply { text=s;textSize=size;setTextColor(color);if(bold)setTypeface(Typeface.DEFAULT,Typeface.BOLD) }
internal fun Activity.column()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
internal fun Activity.row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
internal fun Activity.button(s:String, action:()->Unit)=Button(this).apply { text=s;isAllCaps=false;setTextColor(CYAN);textSize=15f; background=shape(Color.rgb(16,46,65),Color.rgb(40,106,133),9);minHeight=dp(48);setPadding(dp(12),dp(8),dp(12),dp(8));setOnClickListener{action()} }
internal fun Activity.space(parent:LinearLayout,n:Int){parent.addView(View(this),LinearLayout.LayoutParams(1,dp(n)))}
internal fun Activity.scrollScreen(body:LinearLayout): ScrollView {
    val scroll=ScrollView(this).apply { isFillViewport=true;setBackgroundColor(BG);addView(body,FrameLayout.LayoutParams(-1,-2));isVerticalScrollBarEnabled=false }
    body.setPadding(dp(16),dp(16),dp(16),dp(20))
    scroll.setOnApplyWindowInsetsListener { v,insets ->
        @Suppress("DEPRECATION")
        v.setPadding(insets.systemWindowInsetLeft,insets.systemWindowInsetTop,insets.systemWindowInsetRight,insets.systemWindowInsetBottom)
        insets
    };return scroll
}

internal fun Activity.mount(body:LinearLayout) {
    val scroll = scrollScreen(body)
    setContentView(scroll)
    scroll.requestApplyInsets()
}

// Landscape keeps the app bar pinned; each panel can scroll on its own.
internal fun Activity.mountDashboard(body:LinearLayout) {
    val root=FrameLayout(this).apply {
        setBackgroundColor(BG)
        addView(body,FrameLayout.LayoutParams(-1,-1))
    }
    body.setPadding(dp(16),dp(8),dp(16),dp(8))
    root.setOnApplyWindowInsetsListener { view, insets ->
        @Suppress("DEPRECATION")
        view.setPadding(insets.systemWindowInsetLeft,insets.systemWindowInsetTop,
            insets.systemWindowInsetRight,insets.systemWindowInsetBottom)
        insets
    }
    setContentView(root)
    root.requestApplyInsets()
}
