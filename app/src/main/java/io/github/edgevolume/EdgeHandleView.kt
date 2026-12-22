package io.github.edgevolume

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs

@SuppressLint("ViewConstructor")
class EdgeHandleView(
    context: Context,
    private val onTriggerVolume: () -> Unit,
    private val onDragStart: () -> Unit,
    private val onDragMove: (rawX: Float, rawY: Float) -> Unit,
    private val onDragEnd: (rawX: Float, rawY: Float) -> Unit
) : View(context) {

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val doubleTapTimeout = ViewConfiguration.getDoubleTapTimeout().toLong()
    private val longPressTimeoutMs = 450L

    private val handler = Handler(Looper.getMainLooper())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pillRect = RectF()

    private var isRightEdge = true
    private var pillWidthDp = 5f
    private var opacityPercent = 35
    private var requireDoubleTap = false
    private var isHighlighted = false

    private var downRawX = 0f
    private var downRawY = 0f
    private var isDragging = false
    private var movedBeyondSlop = false
    private var lastTapUpTime = 0L

    private val longPressRunnable = Runnable {
        if (!movedBeyondSlop) {
            isDragging = true
            onDragStart()
        }
    }

    fun configure(
        isRightEdge: Boolean,
        pillWidthDp: Float,
        opacityPercent: Int,
        requireDoubleTap: Boolean
    ) {
        this.isRightEdge = isRightEdge
        this.pillWidthDp = pillWidthDp
        this.opacityPercent = opacityPercent
        this.requireDoubleTap = requireDoubleTap
        invalidate()
    }

    fun setHighlighted(highlighted: Boolean) {
        this.isHighlighted = highlighted
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val effectiveWidthDp = if (isHighlighted) (pillWidthDp + 5f).coerceAtLeast(10f) else pillWidthDp
        val effectiveWidthPx = effectiveWidthDp * density
        val verticalPadPx = 6f * density
        val cornerRadius = effectiveWidthPx / 2f

        if (isHighlighted) {
            paint.color = Color.parseColor("#FF5722")
            paint.alpha = 255
        } else {
            paint.color = Color.parseColor("#E0E0E0")
            paint.alpha = ((opacityPercent / 100f) * 255f).toInt().coerceIn(30, 240)
        }

        val left = if (isRightEdge) width - effectiveWidthPx else 0f
        val right = if (isRightEdge) width.toFloat() else effectiveWidthPx
        pillRect.set(left, verticalPadPx, right, height - verticalPadPx)

        canvas.drawRoundRect(pillRect, cornerRadius, cornerRadius, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                isDragging = false
                movedBeyondSlop = false
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, longPressTimeoutMs)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isDragging) {
                    onDragMove(event.rawX, event.rawY)
                } else {
                    val dx = abs(event.rawX - downRawX)
                    val dy = abs(event.rawY - downRawY)
                    if (dx > touchSlop || dy > touchSlop) {
                        movedBeyondSlop = true
                        handler.removeCallbacks(longPressRunnable)
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                if (isDragging) {
                    isDragging = false
                    onDragEnd(event.rawX, event.rawY)
                } else if (!movedBeyondSlop) {
                    handleTap()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (isDragging) {
                    isDragging = false
                    onDragEnd(event.rawX, event.rawY)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handleTap() {
        if (!requireDoubleTap) {
            onTriggerVolume()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastTapUpTime <= doubleTapTimeout) {
            lastTapUpTime = 0L
            onTriggerVolume()
        } else {
            lastTapUpTime = now
        }
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }
}
