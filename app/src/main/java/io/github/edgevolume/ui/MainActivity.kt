package io.github.edgevolume.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import io.github.edgevolume.R
import io.github.edgevolume.core.ServiceState
import io.github.edgevolume.core.ServiceStateHolder
import io.github.edgevolume.data.DoubleTapMode
import io.github.edgevolume.data.HandleColor
import io.github.edgevolume.data.HandleShape
import io.github.edgevolume.data.HapticMode
import io.github.edgevolume.data.PrefsRepository
import io.github.edgevolume.service.OverlayTriggerService

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsRepository

    private lateinit var tvStatus: TextView
    private lateinit var btnThemeToggle: MaterialButton
    private lateinit var btnOverlayPermission: MaterialButton
    private lateinit var btnStartStop: MaterialButton

    private lateinit var toggleShape: MaterialButtonToggleGroup
    private lateinit var layoutFreeFloating: View
    private lateinit var switchFreeFloating: MaterialSwitch
    private lateinit var btnColorLight: MaterialButton
    private lateinit var btnColorDark: MaterialButton
    private lateinit var btnColorCyan: MaterialButton
    private lateinit var btnColorAmber: MaterialButton

    private lateinit var layoutEdgeSliders: View
    private lateinit var layoutBallSlider: View
    private lateinit var tvThicknessLabel: TextView
    private lateinit var sliderThickness: Slider
    private lateinit var tvHeightLabel: TextView
    private lateinit var sliderHeight: Slider
    private lateinit var tvBallSizeLabel: TextView
    private lateinit var sliderBallSize: Slider
    private lateinit var tvOpacityLabel: TextView
    private lateinit var sliderOpacity: Slider

    private lateinit var toggleDoubleTap: MaterialButtonToggleGroup
    private lateinit var switchKeepAboveKeyboard: MaterialSwitch
    private lateinit var tvDragHoldLabel: TextView
    private lateinit var sliderDragHold: Slider
    private lateinit var toggleHapticMode: MaterialButtonToggleGroup
    private lateinit var btnHapticGear: MaterialButton

    private lateinit var btnEasyPreset: MaterialButton
    private lateinit var btnResetPosition: MaterialButton
    private lateinit var btnBatterySettings: MaterialButton

    private var suppressListeners = false

    private val requestNotifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchTapToDockAndClose()
        } else {
            Toast.makeText(this, R.string.toast_need_notif_perm, Toast.LENGTH_SHORT).show()
        }
    }

    private val stateListener: (ServiceState) -> Unit = { state ->
        runOnUiThread { renderServiceState(state) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = PrefsRepository(this)
        applyManualTheme()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        populateControls()
        setupListeners()
    }

    override fun onStart() {
        super.onStart()
        ServiceStateHolder.addListener(stateListener)
        updatePermissionBanner()
    }

    override fun onStop() {
        ServiceStateHolder.removeListener(stateListener)
        super.onStop()
    }

    private fun applyManualTheme() {
        val targetMode = if (prefs.isDarkTheme) {
            AppCompatDelegate.MODE_NIGHT_YES
        } else {
            AppCompatDelegate.MODE_NIGHT_NO
        }
        if (AppCompatDelegate.getDefaultNightMode() != targetMode) {
            AppCompatDelegate.setDefaultNightMode(targetMode)
        }
    }

    private fun bindViews() {
        tvStatus = findViewById(R.id.tvStatus)
        btnThemeToggle = findViewById(R.id.btnThemeToggle)
        btnOverlayPermission = findViewById(R.id.btnOverlayPermission)
        btnStartStop = findViewById(R.id.btnStartStop)

        toggleShape = findViewById(R.id.toggleShape)
        layoutFreeFloating = findViewById(R.id.layoutFreeFloating)
        switchFreeFloating = findViewById(R.id.switchFreeFloating)
        btnColorLight = findViewById(R.id.btnColorLight)
        btnColorDark = findViewById(R.id.btnColorDark)
        btnColorCyan = findViewById(R.id.btnColorCyan)
        btnColorAmber = findViewById(R.id.btnColorAmber)

        layoutEdgeSliders = findViewById(R.id.layoutEdgeSliders)
        layoutBallSlider = findViewById(R.id.layoutBallSlider)
        tvThicknessLabel = findViewById(R.id.tvThicknessLabel)
        sliderThickness = findViewById(R.id.sliderThickness)
        tvHeightLabel = findViewById(R.id.tvHeightLabel)
        sliderHeight = findViewById(R.id.sliderHeight)
        tvBallSizeLabel = findViewById(R.id.tvBallSizeLabel)
        sliderBallSize = findViewById(R.id.sliderBallSize)
        tvOpacityLabel = findViewById(R.id.tvOpacityLabel)
        sliderOpacity = findViewById(R.id.sliderOpacity)

        toggleDoubleTap = findViewById(R.id.toggleDoubleTap)
        switchKeepAboveKeyboard = findViewById(R.id.switchKeepAboveKeyboard)
        tvDragHoldLabel = findViewById(R.id.tvDragHoldLabel)
        sliderDragHold = findViewById(R.id.sliderDragHold)
        toggleHapticMode = findViewById(R.id.toggleHapticMode)
        btnHapticGear = findViewById(R.id.btnHapticGear)

        btnEasyPreset = findViewById(R.id.btnEasyPreset)
        btnResetPosition = findViewById(R.id.btnResetPosition)
        btnBatterySettings = findViewById(R.id.btnBatterySettings)
    }

    private fun populateControls() {
        suppressListeners = true

        btnThemeToggle.text = getString(
            if (prefs.isDarkTheme) R.string.theme_to_light else R.string.theme_to_dark
        )

        toggleShape.check(
            when (prefs.handleShape) {
                HandleShape.STRAIGHT -> R.id.btnShapeStraight
                HandleShape.CURVED -> R.id.btnShapeCurved
                HandleShape.BALL -> R.id.btnShapeBall
            }
        )
        switchFreeFloating.isChecked = prefs.ballFreeFloating
        updateShapeSpecificUi(prefs.handleShape)
        updateColorSwatchSelection(prefs.handleColor)

        sliderThickness.value = prefs.handleThicknessDp.toFloat()
        tvThicknessLabel.text = getString(R.string.label_thickness, prefs.handleThicknessDp)

        sliderHeight.value = prefs.handleHeightDp.toFloat()
        tvHeightLabel.text = getString(R.string.label_height, prefs.handleHeightDp)

        sliderBallSize.value = prefs.ballSizeDp.toFloat()
        tvBallSizeLabel.text = getString(R.string.label_ball_size, prefs.ballSizeDp)

        sliderOpacity.value = prefs.handleOpacityPercent.toFloat()
        tvOpacityLabel.text = getString(R.string.label_opacity, prefs.handleOpacityPercent)

        toggleDoubleTap.check(
            when (prefs.doubleTapMode) {
                DoubleTapMode.OFF -> R.id.btnDoubleTapOff
                DoubleTapMode.LANDSCAPE -> R.id.btnDoubleTapLandscape
                DoubleTapMode.ALWAYS -> R.id.btnDoubleTapAlways
            }
        )

        switchKeepAboveKeyboard.isChecked = prefs.keepAboveKeyboard

        sliderDragHold.value = prefs.dragHoldMs.toFloat()
        tvDragHoldLabel.text = getString(R.string.label_drag_hold, prefs.dragHoldMs)

        toggleHapticMode.check(
            when (prefs.hapticMode) {
                HapticMode.OFF -> R.id.btnHapticOff
                HapticMode.ON -> R.id.btnHapticOn
                HapticMode.CUSTOM -> R.id.btnHapticCustom
            }
        )
        btnHapticGear.isEnabled = prefs.hapticMode == HapticMode.CUSTOM

        suppressListeners = false
    }

    private fun setupListeners() {
        btnThemeToggle.setOnClickListener {
            prefs.isDarkTheme = !prefs.isDarkTheme
            applyManualTheme()
            recreate()
        }

        btnOverlayPermission.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        btnStartStop.setOnClickListener {
            if (ServiceStateHolder.current == ServiceState.STOPPED) {
                attemptStartEdgeVolume()
            } else {
                val stopIntent = Intent(this, OverlayTriggerService::class.java).apply {
                    action = OverlayTriggerService.ACTION_STOP
                }
                startService(stopIntent)
            }
        }

        toggleShape.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (suppressListeners || !isChecked) return@addOnButtonCheckedListener
            val shape = when (checkedId) {
                R.id.btnShapeStraight -> HandleShape.STRAIGHT
                R.id.btnShapeBall -> HandleShape.BALL
                else -> HandleShape.CURVED
            }
            prefs.handleShape = shape
            updateShapeSpecificUi(shape)
            notifyServiceConfigChanged()
        }

        switchFreeFloating.setOnCheckedChangeListener { _, isChecked ->
            if (suppressListeners) return@setOnCheckedChangeListener
            prefs.ballFreeFloating = isChecked
            notifyServiceConfigChanged()
        }

        btnColorLight.setOnClickListener { selectHandleColor(HandleColor.LIGHT) }
        btnColorDark.setOnClickListener { selectHandleColor(HandleColor.DARK) }
        btnColorCyan.setOnClickListener { selectHandleColor(HandleColor.CYAN) }
        btnColorAmber.setOnClickListener { selectHandleColor(HandleColor.AMBER) }

        sliderThickness.addOnChangeListener { _, value, fromUser ->
            val dp = value.toInt()
            tvThicknessLabel.text = getString(R.string.label_thickness, dp)
            if (fromUser) {
                prefs.handleThicknessDp = dp
                notifyServiceConfigChanged()
            }
        }

        sliderHeight.addOnChangeListener { _, value, fromUser ->
            val dp = value.toInt()
            tvHeightLabel.text = getString(R.string.label_height, dp)
            if (fromUser) {
                prefs.handleHeightDp = dp
                notifyServiceConfigChanged()
            }
        }

        sliderBallSize.addOnChangeListener { _, value, fromUser ->
            val dp = value.toInt()
            tvBallSizeLabel.text = getString(R.string.label_ball_size, dp)
            if (fromUser) {
                prefs.ballSizeDp = dp
                notifyServiceConfigChanged()
            }
        }

        sliderOpacity.addOnChangeListener { _, value, fromUser ->
            val pct = value.toInt()
            tvOpacityLabel.text = getString(R.string.label_opacity, pct)
            if (fromUser) {
                prefs.handleOpacityPercent = pct
                notifyServiceConfigChanged()
            }
        }

        toggleDoubleTap.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (suppressListeners || !isChecked) return@addOnButtonCheckedListener
            prefs.doubleTapMode = when (checkedId) {
                R.id.btnDoubleTapOff -> DoubleTapMode.OFF
                R.id.btnDoubleTapAlways -> DoubleTapMode.ALWAYS
                else -> DoubleTapMode.LANDSCAPE
            }
        }

        switchKeepAboveKeyboard.setOnCheckedChangeListener { _, isChecked ->
            if (suppressListeners) return@setOnCheckedChangeListener
            prefs.keepAboveKeyboard = isChecked
            if (isChecked) {
                prefs.enforcePortraitSafeZoneIfNeeded()
            }
            notifyServiceConfigChanged()
        }

        sliderDragHold.addOnChangeListener { _, value, fromUser ->
            val ms = value.toInt()
            tvDragHoldLabel.text = getString(R.string.label_drag_hold, ms)
            if (fromUser) {
                prefs.dragHoldMs = ms
            }
        }

        toggleHapticMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (suppressListeners || !isChecked) return@addOnButtonCheckedListener
            val mode = when (checkedId) {
                R.id.btnHapticOff -> HapticMode.OFF
                R.id.btnHapticOn -> HapticMode.ON
                else -> HapticMode.CUSTOM
            }
            prefs.hapticMode = mode
            btnHapticGear.isEnabled = mode == HapticMode.CUSTOM
        }

        btnHapticGear.setOnClickListener {
            showCustomHapticsDialog()
        }

        btnEasyPreset.setOnClickListener {
            showEasyPresetConfirmationDialog()
        }

        btnResetPosition.setOnClickListener {
            prefs.resetPositions()
            notifyServiceConfigChanged()
            Toast.makeText(this, R.string.toast_position_reset, Toast.LENGTH_SHORT).show()
        }

        btnBatterySettings.setOnClickListener {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }

    private fun updateShapeSpecificUi(shape: HandleShape) {
        val isBall = shape == HandleShape.BALL
        layoutFreeFloating.visibility = if (isBall) View.VISIBLE else View.GONE
        layoutBallSlider.visibility = if (isBall) View.VISIBLE else View.GONE
        layoutEdgeSliders.visibility = if (isBall) View.GONE else View.VISIBLE
    }

    private fun selectHandleColor(color: HandleColor) {
        prefs.handleColor = color
        updateColorSwatchSelection(color)
        notifyServiceConfigChanged()
    }

    private fun updateColorSwatchSelection(selected: HandleColor) {
        val strokePx = (3 * resources.displayMetrics.density).toInt()
        val accentStroke = ContextCompat.getColorStateList(this, R.color.accent_cyan)
        val buttons = mapOf(
            HandleColor.LIGHT to btnColorLight,
            HandleColor.DARK to btnColorDark,
            HandleColor.CYAN to btnColorCyan,
            HandleColor.AMBER to btnColorAmber
        )
        buttons.forEach { (color, btn) ->
            val isSelected = color == selected
            btn.text = if (isSelected) "✓" else ""
            btn.strokeWidth = if (isSelected) strokePx else 1
            btn.strokeColor = if (isSelected) accentStroke else null
        }
    }

    private fun showEasyPresetConfirmationDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.easy_preset_dialog_title)
            .setMessage(R.string.easy_preset_dialog_message)
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.btn_apply) { _, _ ->
                prefs.applyEasyHighContrastPreset()
                populateControls()
                notifyServiceConfigChanged()
                Toast.makeText(this, R.string.toast_easy_preset_applied, Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun showCustomHapticsDialog() {
        val pad = (20 * resources.displayMetrics.density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }

        fun addTriggerSwitch(labelRes: Int, initial: Boolean, onChanged: (Boolean) -> Unit) {
            val sw = MaterialSwitch(this).apply {
                text = getString(labelRes)
                isChecked = initial
                setOnCheckedChangeListener { _, checked -> onChanged(checked) }
            }
            container.addView(sw)
        }

        addTriggerSwitch(R.string.haptic_trigger_volume_tap, prefs.hapticVolumeTap) {
            prefs.hapticVolumeTap = it
        }
        addTriggerSwitch(R.string.haptic_trigger_drag_unlock, prefs.hapticDragUnlock) {
            prefs.hapticDragUnlock = it
        }
        addTriggerSwitch(R.string.haptic_trigger_edge_switch, prefs.hapticEdgeSwitch) {
            prefs.hapticEdgeSwitch = it
        }
        addTriggerSwitch(R.string.haptic_trigger_tap_to_dock, prefs.hapticTapToDock) {
            prefs.hapticTapToDock = it
        }
        addTriggerSwitch(R.string.haptic_trigger_locate, prefs.hapticLocate) {
            prefs.hapticLocate = it
        }

        val note = TextView(this).apply {
            text = getString(R.string.haptic_dialog_note)
            alpha = 0.7f
            setPadding(0, pad / 2, 0, 0)
        }
        container.addView(note)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.haptic_dialog_title)
            .setView(container)
            .setPositiveButton(R.string.btn_done, null)
            .show()
    }

    private fun updatePermissionBanner() {
        val hasOverlay = Settings.canDrawOverlays(this)
        btnOverlayPermission.visibility = if (hasOverlay) View.GONE else View.VISIBLE
    }

    private fun renderServiceState(state: ServiceState) {
        when (state) {
            ServiceState.STOPPED -> {
                tvStatus.text = getString(R.string.status_stopped)
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.status_stopped))
                btnStartStop.text = getString(R.string.btn_start)
            }
            ServiceState.ACTIVE -> {
                tvStatus.text = getString(R.string.status_active)
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.status_active))
                btnStartStop.text = getString(R.string.btn_stop)
            }
            ServiceState.PAUSED -> {
                tvStatus.text = getString(R.string.status_paused)
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.status_paused))
                btnStartStop.text = getString(R.string.btn_stop)
            }
        }
    }

    private fun attemptStartEdgeVolume() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, R.string.toast_need_overlay_perm, Toast.LENGTH_SHORT).show()
            btnOverlayPermission.performClick()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        launchTapToDockAndClose()
    }

    private fun launchTapToDockAndClose() {
        val intent = Intent(this, OverlayTriggerService::class.java).apply {
            action = OverlayTriggerService.ACTION_START_TAP_TO_DOCK
        }
        ContextCompat.startForegroundService(this, intent)
        finishAndRemoveTask()
    }

    private fun notifyServiceConfigChanged() {
        if (ServiceStateHolder.current != ServiceState.STOPPED) {
            val intent = Intent(this, OverlayTriggerService::class.java).apply {
                action = OverlayTriggerService.ACTION_REFRESH_CONFIG
            }
            startService(intent)
        }
    }
}
