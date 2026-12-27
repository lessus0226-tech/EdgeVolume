package io.github.edgevolume.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import io.github.edgevolume.R
import io.github.edgevolume.data.EdgeSide
import io.github.edgevolume.data.PrefsRepository

class TapToDockOverlayView(
    context: Context,
    private val prefs: PrefsRepository,
    private val onTapToDock: (edge: EdgeSide, xRatio: Float, yRatio: Float) -> Unit,
    private val onUseLastPosition: () -> Unit,
    private val onCancel: () -> Unit
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density

    private val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8838BDF8")
        style = Paint.Style.FILL
    }

    private val keyboardZoneFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#33F59E0B")
        style = Paint.Style.FILL
    }

    private val keyboardZoneLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#BBF59E0B")
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        pathEffect = DashPathEffect(floatArrayOf(12f * density, 8f * density), 0f)
    }

    private val keyboardZoneTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FDE68A")
        textSize = 13f * density
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    init {
        setBackgroundColor(Color.parseColor("#B8020617"))
        setWillNotDraw(false)
        isFocusable = true
        isFocusableInTouchMode = true

        val instructionView = TextView(context).apply {
            text = context.getString(
                if (prefs.isFreeFloatingActive()) {
                    R.string.tap_to_dock_instruction_free
                } else {
                    R.string.tap_to_dock_instruction
                }
            )
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(
                (28 * density).toInt(),
                (64 * density).toInt(),
                (28 * density).toInt(),
                (16 * density).toInt()
            )
        }
        addView(
            instructionView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP)
        )

        val buttonRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(
                (16 * density).toInt(),
                (16 * density).toInt(),
                (16 * density).toInt(),
                (44 * density).toInt()
            )
        }

        if (prefs.hasSavedPosition) {
            val useLastBtn = MaterialButton(
                android.view.ContextThemeWrapper(context, R.style.Theme_EdgeVolume)
            ).apply {
                text = context.getString(R.string.btn_use_last_position)
                setOnClickListener { onUseLastPosition() }
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = (12 * density).toInt()
            }
            buttonRow.addView(useLastBtn, lp)
        }

        val cancelBtn = MaterialButton(
            android.view.ContextThemeWrapper(context, R.style.Theme_EdgeVolume),
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            text = context.getString(R.string.btn_cancel)
            setTextColor(Color.WHITE)
            setOnClickListener { onCancel() }
        }
        buttonRow.addView(cancelBtn)

        addView(
            buttonRow,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestFocus()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            onCancel()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        if (!prefs.isFreeFloatingActive()) {
            val railWidth = 4f * density
            canvas.drawRect(0f, h * 0.10f, railWidth, h * 0.88f, railPaint)
            canvas.drawRect(w - railWidth, h * 0.10f, w, h * 0.88f, railPaint)
        }

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (!isLandscape) {
            val top60 = h * 0.60f
            canvas.drawRect(0f, top60, w, h, keyboardZoneFillPaint)
            canvas.drawLine(0f, top60, w, top60, keyboardZoneLinePaint)
            canvas.drawText(
                context.getString(R.string.tap_to_dock_keyboard_zone),
                w / 2f,
                top60 + 26f * density,
                keyboardZoneTextPaint
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            val w = width.toFloat().coerceAtLeast(1f)
            val h = height.toFloat().coerceAtLeast(1f)
            val xRatio = (event.x / w).coerceIn(0f, 1f)
            val yRatio = (event.y / h).coerceIn(0f, 1f)
            val edge = if (event.x < w / 2f) EdgeSide.LEFT else EdgeSide.RIGHT
            onTapToDock(edge, xRatio, yRatio)
            return true
        }
        return event.actionMasked == MotionEvent.ACTION_DOWN
    }
}
