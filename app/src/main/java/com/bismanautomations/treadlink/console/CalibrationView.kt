package com.bismanautomations.treadlink.console

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/**
 * Shows a screenshot of the treadmill's screen, letterboxed to fit, and reports
 * where the user taps in the screenshot's own pixel coordinates — which are the
 * screen coordinates [Controller] will later tap. Also draws a marker at each
 * control already placed.
 */
class CalibrationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private var bitmap: Bitmap? = null
    private val dest = RectF()
    private var scale = 1f
    private val markers = ArrayList<Pair<Float, Float>>()

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2ECC71")
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val markerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#662ECC71")
        style = Paint.Style.FILL
    }

    /** Called with a tap in screenshot pixel coordinates. */
    var onTap: ((x: Int, y: Int) -> Unit)? = null

    fun setScreenshot(bmp: Bitmap) {
        bitmap = bmp
        markers.clear()
        requestLayout()
        invalidate()
    }

    fun addMarker(x: Int, y: Int) {
        markers.add(x.toFloat() to y.toFloat())
        invalidate()
    }

    fun clearMarkers() {
        markers.clear()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val bmp = bitmap ?: return
        val viewW = width.toFloat()
        val viewH = height.toFloat()
        scale = minOf(viewW / bmp.width, viewH / bmp.height)
        val drawnW = bmp.width * scale
        val drawnH = bmp.height * scale
        val left = (viewW - drawnW) / 2f
        val top = (viewH - drawnH) / 2f
        dest.set(left, top, left + drawnW, top + drawnH)
        canvas.drawBitmap(bmp, null, dest, bitmapPaint)
        for ((mx, my) in markers) {
            val cx = dest.left + mx * scale
            val cy = dest.top + my * scale
            canvas.drawCircle(cx, cy, 26f, markerFill)
            canvas.drawCircle(cx, cy, 26f, markerPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val bmp = bitmap ?: return false
        if (event.action != MotionEvent.ACTION_UP) return true
        if (!dest.contains(event.x, event.y) || scale <= 0f) return true
        val bx = ((event.x - dest.left) / scale).toInt().coerceIn(0, bmp.width - 1)
        val by = ((event.y - dest.top) / scale).toInt().coerceIn(0, bmp.height - 1)
        onTap?.invoke(bx, by)
        return true
    }

    // Letterbox marker rect helper kept for potential future use.
    @Suppress("unused")
    fun drawnBounds(): Rect = Rect(dest.left.toInt(), dest.top.toInt(), dest.right.toInt(), dest.bottom.toInt())
}
