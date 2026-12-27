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
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop * 2f
    private val handler = Handler(Looper.getMainLooper())

    private var currentSide: EdgeSide = EdgeSide.RIGHT
    private var isLandscape: Boolean = false

    private var isDragMode = false
    private var isLocateMode = false
    private var isLandingFlash = false
    private var isTouchBrightened = false

    private var downRawX = 0f
    private var downRawY = 0f
    private var touchMovedBeyondSlop = false
    private var lastTapTimestamp = 0L

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val pillPath = Path()
    private val pillRect = RectF()
    private val speakerPath = Path()
    private val waveRect1 = RectF()
    private val waveRect2 = RectF()

    private val longPressRunnable = Runnable {
        if (!touchMovedBeyondSlop) {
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
        if (sideChanged && isDragMode && !prefs.isFreeFloatingActive()) {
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
        val effectiveDp = if (isDragMode || isLocateMode) max(12f, baseDp * 1.6f) else baseDp
        return effectiveDp * density
    }

    private fun ballDiameterPx(): Float {
        val baseDp = prefs.ballSizeDp.toFloat()
        val effectiveDp = if (isDragMode || isLocateMode) baseDp * 1.12f else baseDp
        return effectiveDp * density
    }

    private fun visualHeightPx(): Int = (prefs.handleHeightDp * density).toInt()

    private fun verticalPaddingPx(): Int = (VERTICAL_HITBOX_PAD_DP * density).toInt()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (prefs.handleShape == HandleShape.BALL) {
            val d = ballDiameterPx().toInt()
            val pad = (BALL_STROKE_PAD_DP * density).toInt()
            val w = max(hitboxWidthPx(), d + pad * 2)
            val h = d + pad * 2
            setMeasuredDimension(w, h)
        } else {
            val w = max(hitboxWidthPx(), (visualThicknessPx() + 4f * density).toInt())
            val h = visualHeightPx() + verticalPaddingPx() * 2
            setMeasuredDimension(w, h)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (prefs.handleShape == HandleShape.BALL) {
            drawBallHandle(canvas)
            return
        }

        val pillWidth = visualThicknessPx()
        val pillHeight = visualHeightPx().toFloat()
        val top = (height - pillHeight) / 2f
        val bottom = top + pillHeight
        val midY = (top + bottom) / 2f

        applyEdgeHandleColors()

        pillPath.reset()
        if (prefs.handleShape == HandleShape.CURVED) {
            val baseTip = max(2f * density, pillWidth * 0.22f)
            if (currentSide == EdgeSide.LEFT) {
                pillPath.moveTo(0f, top)
                pillPath.lineTo(baseTip, top)
                pillPath.cubicTo(
                    pillWidth * 1.35f, top + pillHeight * 0.20f,
                    pillWidth * 1.35f, bottom - pillHeight * 0.20f,
                    baseTip, bottom
                )
                pillPath.lineTo(0f, bottom)
                pillPath.close()
            } else {
                val w = width.toFloat()
                pillPath.moveTo(w, top)
                pillPath.lineTo(w - baseTip, top)
                pillPath.cubicTo(
                    w - pillWidth * 1.35f, top + pillHeight * 0.20f,
                    w - pillWidth * 1.35f, bottom - pillHeight * 0.20f,
                    w - baseTip, bottom
                )
                pillPath.lineTo(w, bottom)
                pillPath.close()
            }
        } else {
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

        canvas.drawPath(pillPath, fillPaint)
        canvas.drawPath(pillPath, strokePaint)
    }

    private fun drawBallHandle(canvas: Canvas) {
        val diameter = ballDiameterPx()
        val radius = diameter / 2f
        val cx = width / 2f
        val cy = height / 2f

        val iconColor: Int
        if (isDragMode || isLocateMode || isLandingFlash) {
            fillPaint.color = if (prefs.handleColor == HandleColor.CYAN) {
                Color.parseColor("#F59E0B")
            } else {
                Color.parseColor("#0284C7")
            }
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 3.0f * density
            iconColor = Color.WHITE
        } else {
            when (prefs.handleColor) {
                HandleColor.LIGHT -> {
                    fillPaint.color = Color.parseColor("#F8FAFC")
                    strokePaint.color = Color.parseColor("#0F172A")
                    iconColor = Color.parseColor("#0F172A")
                }
                HandleColor.DARK -> {
                    fillPaint.color = Color.parseColor("#0F172A")
                    strokePaint.color = Color.parseColor("#F8FAFC")
                    iconColor = Color.parseColor("#F8FAFC")
                }
                HandleColor.CYAN -> {
                    fillPaint.color = Color.parseColor("#0284C7")
                    strokePaint.color = Color.WHITE
                    iconColor = Color.WHITE
                }
                HandleColor.AMBER -> {
                    fillPaint.color = Color.parseColor("#D97706")
                    strokePaint.color = Color.WHITE
                    iconColor = Color.WHITE
                }
            }
            strokePaint.strokeWidth = 2.5f * density
        }

        canvas.drawCircle(cx, cy, radius, fillPaint)
        canvas.drawCircle(cx, cy, radius, strokePaint)

        // Draw crisp speaker glyph + 2 curved sound waves inside the ball
        iconFillPaint.color = iconColor
        iconStrokePaint.color = iconColor
        iconStrokePaint.strokeWidth = max(1.8f * density, radius * 0.11f)

        val s = radius * 0.48f
        speakerPath.reset()
        speakerPath.moveTo(cx - s * 0.85f, cy - s * 0.34f)
        speakerPath.lineTo(cx - s * 0.40f, cy - s * 0.34f)
        speakerPath.lineTo(cx + s * 0.05f, cy - s * 0.72f)
        speakerPath.lineTo(cx + s * 0.05f, cy + s * 0.72f)
        speakerPath.lineTo(cx - s * 0.40f, cy + s * 0.34f)
        speakerPath.lineTo(cx - s * 0.85f, cy + s * 0.34f)
        speakerPath.close()
        canvas.drawPath(speakerPath, iconFillPaint)

        val waveOriginX = cx + s * 0.12f
        val r1 = s * 0.42f
        waveRect1.set(waveOriginX - r1, cy - r1, waveOriginX + r1, cy + r1)
        canvas.drawArc(waveRect1, -48f, 96f, false, iconStrokePaint)

        val r2 = s * 0.78f
        waveRect2.set(waveOriginX - r2, cy - r2, waveOriginX + r2, cy + r2)
        canvas.drawArc(waveRect2, -52f, 104f, false, iconStrokePaint)
    }

    private fun applyEdgeHandleColors() {
        if (isDragMode || isLocateMode || isLandingFlash) {
            fillPaint.color = if (prefs.handleColor == HandleColor.CYAN) {
                Color.parseColor("#F59E0B")
            } else {
                Color.parseColor("#F538BDF8")
            }
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = 1.5f * density
        } else {
            when (prefs.handleColor) {
                HandleColor.LIGHT -> {
                    fillPaint.color = Color.parseColor("#EDE0E0E0")
                    strokePaint.color = Color.parseColor("#880F172A")
                }
                HandleColor.DARK -> {
                    fillPaint.color = Color.parseColor("#CC0F172A")
                    strokePaint.color = Color.parseColor("#88F8FAFC")
                }
                HandleColor.CYAN -> {
                    fillPaint.color = Color.parseColor("#DD38BDF8")
                    strokePaint.color = Color.parseColor("#CCFFFFFF")
                }
                HandleColor.AMBER -> {
                    fillPaint.color = Color.parseColor("#DDF59E0B")
                    strokePaint.color = Color.parseColor("#CCFFFFFF")
                }
            }
            strokePaint.strokeWidth = 1.0f * density
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                touchMovedBeyondSlop = false
                isDragMode = false

                handler.removeCallbacks(touchDimRunnable)
                isTouchBrightened = true
                applyAlphaAndInvalidate()

                handler.postDelayed(longPressRunnable, prefs.dragHoldMs.toLong())
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = abs(event.rawX - downRawX)
                val dy = abs(event.rawY - downRawY)
                if (!touchMovedBeyondSlop && (dx > touchSlop || dy > touchSlop)) {
                    touchMovedBeyondSlop = true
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
                } else if (!touchMovedBeyondSlop) {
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
            isTouchBrightened -> max(0.80f, prefs.handleOpacityPercent / 100f)
            else -> prefs.handleOpacityPercent / 100f
        }
        invalidate()
    }

    companion object {
        private const val HITBOX_WIDTH_DP = 24f
        private const val VERTICAL_HITBOX_PAD_DP = 10f
        private const val BALL_STROKE_PAD_DP = 6f
        private const val DOUBLE_TAP_WINDOW_MS = 350L
        private const val LOCATE_BEACON_MS = 3000L
        private const val LANDING_FLASH_MS = 1200L
        private const val TOUCH_DIM_DELAY_MS = 400L
    }
}
