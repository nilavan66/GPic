package com.example.gpic.view.camera

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class GridOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 255, 255, 255)
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val thirdW = w / 3f
        val thirdH = h / 3f

        // Vertical rule-of-thirds lines
        canvas.drawLine(thirdW, 0f, thirdW, h, linePaint)
        canvas.drawLine(thirdW * 2f, 0f, thirdW * 2f, h, linePaint)

        // Horizontal rule-of-thirds lines
        canvas.drawLine(0f, thirdH, w, thirdH, linePaint)
        canvas.drawLine(0f, thirdH * 2f, w, thirdH * 2f, linePaint)
    }
}
