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
import io.github.edgevolume.data.HapticMode
import io.github.edgevolume.data.PrefsRepository
import io.github.edgevolume.service.OverlayTriggerService

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsRepository

    private lateinit var tvStatus: TextView
    private lateinit var btnThemeToggle: MaterialButton
    private lateinit var btnOverlayPermission: MaterialButton
    private lateinit var btnStartStop: MaterialButton
    private lateinit var toggleDoubleTap: MaterialButtonToggleGroup
    private lateinit var switchKeepAboveKeyboard: MaterialSwitch
    private lateinit var toggleHapticMode: MaterialButtonToggleGroup
    private lateinit var btnHapticGear: MaterialButton
    private lateinit var tvThicknessLabel: TextView
    private lateinit var sliderThickness: Slider
    private lateinit var tvHeightLabel: TextView
    private lateinit var sliderHeight: Slider
    private lateinit var tvOpacityLabel: TextView
    private lateinit var sliderOpacity: Slider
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
        toggleDoubleTap = findViewById(R.id.toggleDoubleTap)
        switchKeepAboveKeyboard = findViewById(R.id.switchKeepAboveKeyboard)
        toggleHapticMode = findViewById(R.id.toggleHapticMode)
        btnHapticGear = findViewById(R.id.btnHapticGear)
        tvThicknessLabel = findViewById(R.id.tvThicknessLabel)
        sliderThickness = findViewById(R.id.sliderThickness)
        tvHeightLabel = findViewById(R.id.tvHeightLabel)
        sliderHeight = findViewById(R.id.sliderHeight)
        tvOpacityLabel = findViewById(R.id.tvOpacityLabel)
        sliderOpacity = findViewById(R.id.sliderOpacity)
        btnResetPosition = findViewById(R.id.btnResetPosition)
        btnBatterySettings = findViewById(R.id.btnBatterySettings)
    }

    private fun populateControls() {
        suppressListeners = true

        btnThemeToggle.text = getString(
            if (prefs.isDarkTheme) R.string.theme_to_light else R.string.theme_to_dark
        )

        val doubleTapBtnId = when (prefs.doubleTapMode) {
            DoubleTapMode.OFF -> R.id.btnDoubleTapOff
            DoubleTapMode.LANDSCAPE -> R.id.btnDoubleTapLandscape
            DoubleTapMode.ALWAYS -> R.id.btnDoubleTapAlways
        }
        toggleDoubleTap.check(doubleTapBtnId)

        switchKeepAboveKeyboard.isChecked = prefs.keepAboveKeyboard

        val hapticBtnId = when (prefs.hapticMode) {
            HapticMode.OFF -> R.id.btnHapticOff
            HapticMode.ON -> R.id.btnHapticOn
            HapticMode.CUSTOM -> R.id.btnHapticCustom
        }
        toggleHapticMode.check(hapticBtnId)
        btnHapticGear.isEnabled = prefs.hapticMode == HapticMode.CUSTOM

        sliderThickness.value = prefs.handleThicknessDp.toFloat()
        tvThicknessLabel.text = getString(R.string.label_thickness, prefs.handleThicknessDp)

        sliderHeight.value = prefs.handleHeightDp.toFloat()
        tvHeightLabel.text = getString(R.string.label_height, prefs.handleHeightDp)

        sliderOpacity.value = prefs.handleOpacityPercent.toFloat()
        tvOpacityLabel.text = getString(R.string.label_opacity, prefs.handleOpacityPercent)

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

        toggleHapticMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (suppressListeners || !isChecked) return@addOnButtonCheckedListener
            val mode = when (checkedId) {
                R.id.btnHapticOff -> HapticMode.OFF
                R.id.btnHapticOn -> HapticMode.ON
                else -> HapticMode.CUSTOM
            }
            prefs.hapticMode = mode
            btnHapticGear.isEnabled = mode == HapticMode.CUSTOM
            // Strict Gear Rule: Selecting Custom MUST NOT auto-open the 5 trigger toggles
        }

        btnHapticGear.setOnClickListener {
            showCustomHapticsDialog()
        }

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

        sliderOpacity.addOnChangeListener { _, value, fromUser ->
            val pct = value.toInt()
            tvOpacityLabel.text = getString(R.string.label_opacity, pct)
            if (fromUser) {
                prefs.handleOpacityPercent = pct
                notifyServiceConfigChanged()
            }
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
