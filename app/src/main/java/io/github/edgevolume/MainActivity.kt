package io.github.edgevolume

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: EdgePrefs

    private lateinit var tvStatus: TextView
    private lateinit var btnToggleService: MaterialButton
    private lateinit var btnOverlayPermission: MaterialButton
    private lateinit var btnNotifPermission: MaterialButton
    private lateinit var switchDoubleTapLandscape: MaterialSwitch
    private lateinit var switchAlwaysDoubleTap: MaterialSwitch
    private lateinit var sliderWidth: Slider
    private lateinit var sliderOpacity: Slider

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            refreshUiState()
        }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshUiState()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = EdgePrefs(this)

        tvStatus = findViewById(R.id.tvStatus)
        btnToggleService = findViewById(R.id.btnToggleService)
        btnOverlayPermission = findViewById(R.id.btnOverlayPermission)
        btnNotifPermission = findViewById(R.id.btnNotifPermission)
        switchDoubleTapLandscape = findViewById(R.id.switchDoubleTapLandscape)
        switchAlwaysDoubleTap = findViewById(R.id.switchAlwaysDoubleTap)
        sliderWidth = findViewById(R.id.sliderWidth)
        sliderOpacity = findViewById(R.id.sliderOpacity)

        setupControls()
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(EdgeVolumeService.ACTION_STATE_CHANGED)
        ContextCompat.registerReceiver(
            this,
            stateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        refreshUiState()
    }

    override fun onStop() {
        unregisterReceiver(stateReceiver)
        super.onStop()
    }

    private fun setupControls() {
        switchDoubleTapLandscape.isChecked = prefs.doubleTapInLandscape
        switchAlwaysDoubleTap.isChecked = prefs.alwaysDoubleTap
        sliderWidth.value = prefs.handleWidthDp
        sliderOpacity.value = prefs.handleOpacityPercent.toFloat()

        btnToggleService.setOnClickListener {
            if (EdgeVolumeService.isRunning) {
                val stopIntent = Intent(this, EdgeVolumeService::class.java).apply {
                    action = EdgeVolumeService.ACTION_STOP
                }
                startService(stopIntent)
            } else {
                if (!Settings.canDrawOverlays(this)) {
                    requestOverlayPermission()
                    return@setOnClickListener
                }
                val startIntent = Intent(this, EdgeVolumeService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(startIntent)
                } else {
                    startService(startIntent)
                }
            }
        }

        btnOverlayPermission.setOnClickListener { requestOverlayPermission() }

        btnNotifPermission.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        switchDoubleTapLandscape.setOnCheckedChangeListener { _, isChecked ->
            prefs.doubleTapInLandscape = isChecked
            notifyServiceSettingsChanged()
        }

        switchAlwaysDoubleTap.setOnCheckedChangeListener { _, isChecked ->
            prefs.alwaysDoubleTap = isChecked
            notifyServiceSettingsChanged()
        }

        sliderWidth.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                prefs.handleWidthDp = value
                notifyServiceSettingsChanged()
            }
        }

        sliderOpacity.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                prefs.handleOpacityPercent = value.toInt()
                notifyServiceSettingsChanged()
            }
        }
    }

    private fun refreshUiState() {
        val hasOverlay = Settings.canDrawOverlays(this)
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        btnOverlayPermission.visibility = if (hasOverlay) View.GONE else View.VISIBLE
        btnNotifPermission.visibility = if (hasNotif) View.GONE else View.VISIBLE

        when {
            EdgeVolumeService.isRunning && !EdgeVolumeService.isServicePaused -> {
                tvStatus.text = getString(R.string.status_active)
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.status_active))
                btnToggleService.text = getString(R.string.btn_stop)
            }
            EdgeVolumeService.isRunning && EdgeVolumeService.isServicePaused -> {
                tvStatus.text = getString(R.string.status_paused)
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.status_paused))
                btnToggleService.text = getString(R.string.btn_stop)
            }
            else -> {
                tvStatus.text = getString(R.string.status_stopped)
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.status_stopped))
                btnToggleService.text = getString(R.string.btn_start)
            }
        }

        btnToggleService.isEnabled = hasOverlay || EdgeVolumeService.isRunning
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun notifyServiceSettingsChanged() {
        if (EdgeVolumeService.isRunning) {
            val intent = Intent(this, EdgeVolumeService::class.java).apply {
                action = EdgeVolumeService.ACTION_REFRESH_SETTINGS
            }
            startService(intent)
        }
    }
}
