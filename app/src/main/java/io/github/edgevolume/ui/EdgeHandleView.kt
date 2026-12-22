package io.github.edgevolume.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import io.github.edgevolume.data.EdgeSide
import io.github.edgevolume.data.HandleColor
import io.github.edgevolume.data.HandleShape
import io.github.edgevolume.data.PrefsRepository
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class EdgeHandleView(
    context: Context,
    private val prefs: PrefsRepository,
    private val onVolumeTrigger: () -> Unit,
    private val onDragUnlock: () -> Unit,
    private val onEdgeSwitchSnap: () -> Unit,
    private val onDragMove: (rawX: Float, rawY: Float) -> Unit,
    private val onDragEnd: () -> Unit
) : View(context) {

    private val density = resources.displayMetrics.density
    private val tapTouchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val dragHoldSlop = tapTouchSlop * 2.0f
    private val handler = Handler(Looper.getMainLooper())

    private var currentSide: EdgeSide = EdgeSide.RIGHT
    private var isLandscape: Boolean = false

    private var isDragMode = false
    private var isLocateMode = false
    private var isLandingFlash = false
    private var isTouchBrightened = false

    private var downRawX = 0f
    private var downRawY = 0f
    private var movedBeyondTapSlop = false
    private var movedBeyondDragSlop = false
    private var lastTapTimestamp = 0L

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val pillPath = Path()
    private val pillRect = RectF()

    private val longPressRunnable = Runnable {
        if (!movedBeyondDragSlop) {
            isDragMode = true
            isTouchBrightened = false
            onDragUnlock()
            applyAlphaAndInvalidate()
            requestLayout()
        }
    }

    private val locateTimeoutRunnable = Runnable {
        isLocateMode = false
        applyAlphaAndInvalidate()
        requestLayout()
    }

    private val landingFlashRunnable = Runnable {
        isLandingFlash = false
        applyAlphaAndInvalidate()
    }

    private val touchDimRunnable = Runnable {
        isTouchBrightened = false
        applyAlphaAndInvalidate()
    }

    init {
        visibility = VISIBLE
        isClickable = true
        isFocusable = false
        applyAlphaAndInvalidate()
    }

    fun updateState(side: EdgeSide, landscape: Boolean) {
        val sideChanged = currentSide != side
        currentSide = side
        isLandscape = landscape
        if (sideChanged && isDragMode) {
            onEdgeSwitchSnap()
        }
        applyAlphaAndInvalidate()
        requestLayout()
        invalidate()
    }

    fun refreshAppearance() {
        applyAlphaAndInvalidate()
        requestLayout()
        invalidate()
    }

    fun flashLanding() {
        handler.removeCallbacks(landingFlashRunnable)
        isLandingFlash = true
        applyAlphaAndInvalidate()
        invalidate()
        handler.postDelayed(landingFlashRunnable, LANDING_FLASH_MS)
    }

    fun triggerLocateBeacon() {
        handler.removeCallbacks(locateTimeoutRunnable)
        isLocateMode = true
        applyAlphaAndInvalidate()
        requestLayout()
        invalidate()
        handler.postDelayed(locateTimeoutRunnable, LOCATE_BEACON_MS)
    }

    fun cleanup() {
        handler.removeCallbacksAndMessages(null)
    }

    private fun hitboxWidthPx(): Int = (HITBOX_WIDTH_DP * density).toInt()

    private fun visualThicknessPx(): Float {
        val baseDp = prefs.handleThicknessDp.toFloat()
        val effectiveDp = if (isDragMode || isLocateMode) {
            max(12f, min(26f, baseDp + 4f))
        } else {
            baseDp
        }
        return effectiveDp * density
    }

    private fun visualHeightPx(): Int = (prefs.handleHeightDp * density).toInt()

    private fun verticalPaddingPx(): Int = (VERTICAL_HITBOX_PAD_DP * density).toInt()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = max(hitboxWidthPx(), (visualThicknessPx() + 6f * density).toInt())
        val h = visualHeightPx() + verticalPaddingPx() * 2
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val pillWidth = visualThicknessPx()
        val pillHeight = visualHeightPx().toFloat()
        val top = (height - pillHeight) / 2f
        val bottom = top + pillHeight
        val midY = (top + bottom) / 2f

        if (isDragMode || isLocateMode || isLandingFlash) {
            // High-contrast accent fill so Drag/Locate/Landing always pops
            fillPaint.color = if (prefs.handleColor == HandleColor.CYAN) {
                Color.parseColor("#F5F59E0B")
            } else {
                Color.parseColor("#F538BDF8")
            }
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 1.5f * density
        } else {
            when (prefs.handleColor) {
                HandleColor.LIGHT -> {
                    fillPaint.color = Color.parseColor("#DDE0E0E0")
                    strokePaint.color = Color.parseColor("#881E293B")
                }
                HandleColor.DARK -> {
                    fillPaint.color = Color.parseColor("#B30F172A")
                    strokePaint.color = Color.parseColor("#88F8FAFC")
                }
                HandleColor.CYAN -> {
                    fillPaint.color = Color.parseColor("#CC38BDF8")
                    strokePaint.color = Color.parseColor("#AAFFFFFF")
                }
                HandleColor.AMBER -> {
                    fillPaint.color = Color.parseColor("#CCF59E0B")
                    strokePaint.color = Color.parseColor("#AAFFFFFF")
                }
            }
            strokePaint.strokeWidth = 1.1f * density
        }

        pillPath.reset()
        when (prefs.handleShape) {
            HandleShape.STRAIGHT -> {
                val left: Float
                val right: Float
                val radii: FloatArray
                val corner = pillWidth / 2f
                if (currentSide == EdgeSide.LEFT) {
                    left = 0f
                    right = pillWidth
                    radii = floatArrayOf(0f, 0f, corner, corner, corner, corner, 0f, 0f)
                } else {
                    left = width - pillWidth
                    right = width.toFloat()
                    radii = floatArrayOf(corner, corner, 0f, 0f, 0f, 0f, corner, corner)
                }
                pillRect.set(left, top, right, bottom)
                pillPath.addRoundRect(pillRect, radii, Path.Direction.CW)
            }

            HandleShape.CURVED -> {
                if (currentSide == EdgeSide.LEFT) {
                    val edgeX = 0f
                    pillPath.moveTo(edgeX, top)
                    pillPath.cubicTo(
                        pillWidth * 0.15f, top + pillHeight * 0.15f,
                        pillWidth, midY - pillHeight * 0.22f,
                        pillWidth, midY
                    )
                    pillPath.cubicTo(
                        pillWidth, midY + pillHeight * 0.22f,
                        pillWidth * 0.15f, bottom - pillHeight * 0.15f,
                        edgeX, bottom
                    )
                    pillPath.close()
                } else {
                    val edgeX = width.toFloat()
                    val tipX = edgeX - pillWidth
                    pillPath.moveTo(edgeX, top)
                    pillPath.cubicTo(
                        edgeX - pillWidth * 0.15f, top + pillHeight * 0.15f,
                        tipX, midY - pillHeight * 0.22f,
                        tipX, midY
                    )
                    pillPath.cubicTo(
                        tipX, midY + pillHeight * 0.22f,
                        edgeX - pillWidth * 0.15f, bottom - pillHeight * 0.15f,
                        edgeX, bottom
                    )
                    pillPath.close()
                }
            }
        }

        canvas.drawPath(pillPath, fillPaint)
        canvas.drawPath(pillPath, strokePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                movedBeyondTapSlop = false
                movedBeyondDragSlop = false
                isDragMode = false

                // Briefly brighten on touch if idle opacity is low/0%
                handler.removeCallbacks(touchDimRunnable)
                isTouchBrightened = true
                applyAlphaAndInvalidate()

                handler.postDelayed(longPressRunnable, prefs.dragHoldMs.toLong())
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = abs(event.rawX - downRawX)
                val dy = abs(event.rawY - downRawY)
                if (!movedBeyondTapSlop && (dx > tapTouchSlop || dy > tapTouchSlop)) {
                    movedBeyondTapSlop = true
                }
                if (!movedBeyondDragSlop && (dx > dragHoldSlop || dy > dragHoldSlop)) {
                    movedBeyondDragSlop = true
                    if (!isDragMode) {
                        handler.removeCallbacks(longPressRunnable)
                    }
                }
                if (isDragMode) {
                    onDragMove(event.rawX, event.rawY)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                if (isDragMode) {
                    isDragMode = false
                    onDragEnd()
                    applyAlphaAndInvalidate()
                    requestLayout()
                    invalidate()
                } else if (!movedBeyondTapSlop) {
                    handleTap()
                }
                handler.postDelayed(touchDimRunnable, TOUCH_DIM_DELAY_MS)
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (isDragMode) {
                    isDragMode = false
                    onDragEnd()
                    requestLayout()
                }
                handler.postDelayed(touchDimRunnable, TOUCH_DIM_DELAY_MS)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handleTap() {
        val requireDoubleTap = prefs.isDoubleTapRequired(isLandscape)
        if (!requireDoubleTap) {
            onVolumeTrigger()
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastTapTimestamp <= DOUBLE_TAP_WINDOW_MS) {
            lastTapTimestamp = 0L
            onVolumeTrigger()
        } else {
            // Hardcoded Permanent Rule: 1st tap in Double-Tap mode NEVER vibrates.
            lastTapTimestamp = now
        }
    }

    private fun applyAlphaAndInvalidate() {
        // Opacity 0% Contract: remain View.VISIBLE with alpha = 0f when idle
        visibility = VISIBLE
        alpha = when {
            isLocateMode || isLandingFlash -> 1.0f
            isDragMode -> 0.98f
            isTouchBrightened -> max(0.75f, prefs.handleOpacityPercent / 100f)
            else -> prefs.handleOpacityPercent / 100f
        }
        invalidate()
    }

    companion object {
        private const val HITBOX_WIDTH_DP = 24f
        private const val VERTICAL_HITBOX_PAD_DP = 10f
        private const val DOUBLE_TAP_WINDOW_MS = 350L
        private const val LOCATE_BEACON_MS = 3000L
        private const val LANDING_FLASH_MS = 1200L
        private const val TOUCH_DIM_DELAY_MS = 400L
    }
}
