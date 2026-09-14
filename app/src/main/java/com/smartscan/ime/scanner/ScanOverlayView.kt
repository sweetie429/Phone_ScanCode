package com.smartscan.ime.scanner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.smartscan.ime.R

class ScanOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(110, 0, 0, 0)
    }
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.scanner_frame)
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density * 3f
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.scanner_line)
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density * 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val rect = scanFrame(width.toFloat(), height.toFloat())

        canvas.drawRect(0f, 0f, width.toFloat(), rect.top, scrimPaint)
        canvas.drawRect(0f, rect.bottom, width.toFloat(), height.toFloat(), scrimPaint)
        canvas.drawRect(0f, rect.top, rect.left, rect.bottom, scrimPaint)
        canvas.drawRect(rect.right, rect.top, width.toFloat(), rect.bottom, scrimPaint)
        canvas.drawRoundRect(rect, 18f, 18f, framePaint)
        canvas.drawLine(rect.left + 18f, rect.centerY(), rect.right - 18f, rect.centerY(), linePaint)
    }

    companion object {
        const val FRAME_WIDTH_RATIO = 0.74f
        const val FRAME_HEIGHT_TO_WIDTH_RATIO = 0.62f

        fun scanFrame(width: Float, height: Float): RectF {
            val boxWidth = width * FRAME_WIDTH_RATIO
            val boxHeight = boxWidth * FRAME_HEIGHT_TO_WIDTH_RATIO
            val left = (width - boxWidth) / 2f
            val top = (height - boxHeight) / 2f
            return RectF(left, top, left + boxWidth, top + boxHeight)
        }
    }
}
