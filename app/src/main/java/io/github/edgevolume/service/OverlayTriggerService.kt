package io.github.edgevolume.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import io.github.edgevolume.R
import io.github.edgevolume.core.ServiceState
import io.github.edgevolume.core.ServiceStateHolder
import io.github.edgevolume.core.VolumeController
import io.github.edgevolume.data.EdgeSide
import io.github.edgevolume.data.HandleShape
import io.github.edgevolume.data.HapticTrigger
import io.github.edgevolume.data.PrefsRepository
import io.github.edgevolume.ui.EdgeHandleView
import io.github.edgevolume.ui.LocateTrampolineActivity
import io.github.edgevolume.ui.MainActivity
import io.github.edgevolume.ui.TapToDockOverlayView

class OverlayTriggerService : Service() {

    private lateinit var prefs: PrefsRepository
    private lateinit var volumeController: VolumeController
    private lateinit var windowManager: WindowManager
    private lateinit var notificationManager: NotificationManager

    private var handleView: EdgeHandleView? = null
    private var handleParams: WindowManager.LayoutParams? = null
    private var tapToDockView: TapToDockOverlayView? = null

    private var currentSide: EdgeSide = EdgeSide.RIGHT
    private var currentXRatio: Float = PrefsRepository.DEFAULT_FREE_X_RATIO
    private var currentYRatio: Float = PrefsRepository.DEFAULT_Y_RATIO

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsRepository(this)
        volumeController = VolumeController(this, prefs)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            if (!prefs.serviceShouldRun) {
                stopSelf()
                return START_NOT_STICKY
            }
            if (prefs.servicePaused) {
                enterPausedState()
            } else {
                enterActiveState(flashLanding = false)
            }
            return START_STICKY
        }

        when (intent.action) {
            ACTION_START_TAP_TO_DOCK -> {
                prefs.serviceShouldRun = true
                prefs.servicePaused = false
                startForeground(NOTIFICATION_ID, buildNotification(isPaused = false))
                showTapToDockOverlay()
            }

            ACTION_START_DIRECT -> {
                prefs.serviceShouldRun = true
                prefs.servicePaused = false
                enterActiveState(flashLanding = true)
            }

            ACTION_PAUSE_TOGGLE -> {
                if (ServiceStateHolder.current == ServiceState.PAUSED) {
                    enterActiveState(flashLanding = false)
                } else {
                    enterPausedState()
                }
            }

            ACTION_LOCATE_EXEC -> {
                if (ServiceStateHolder.current == ServiceState.PAUSED || handleView == null) {
                    enterActiveState(flashLanding = false)
                }
                handleView?.triggerLocateBeacon()
                volumeController.vibrateIfAllowed(HapticTrigger.LOCATE)
            }

            ACTION_REFRESH_CONFIG -> {
                if (ServiceStateHolder.current == ServiceState.ACTIVE) {
                    applyEffectivePosition()
                    handleView?.refreshAppearance()
                }
            }

            ACTION_STOP -> {
                stopServiceCompletely()
                return START_NOT_STICKY
            }
        }

        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        removeTapToDockOverlay()
        if (ServiceStateHolder.current == ServiceState.ACTIVE && handleView != null) {
            applyEffectivePosition()
        }
    }

    override fun onDestroy() {
        removeTapToDockOverlay()
        removeHandleOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun isLandscape(): Boolean =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun screenWidthPx(): Int = resources.displayMetrics.widthPixels.coerceAtLeast(1)
    private fun screenHeightPx(): Int = resources.displayMetrics.heightPixels.coerceAtLeast(1)

    private fun enterActiveState(flashLanding: Boolean) {
        removeTapToDockOverlay()
        prefs.serviceShouldRun = true
        prefs.servicePaused = false
        ServiceStateHolder.update(ServiceState.ACTIVE)
        startForeground(NOTIFICATION_ID, buildNotification(isPaused = false))
        attachOrUpdateHandle()
        if (flashLanding) {
            handleView?.flashLanding()
        }
        requestTileSync()
    }

    private fun enterPausedState() {
        removeTapToDockOverlay()
        removeHandleOverlay()
        prefs.serviceShouldRun = true
        prefs.servicePaused = true
        ServiceStateHolder.update(ServiceState.PAUSED)
        startForeground(NOTIFICATION_ID, buildNotification(isPaused = true))
        requestTileSync()
    }

    private fun stopServiceCompletely() {
        prefs.serviceShouldRun = false
        prefs.servicePaused = false
        removeTapToDockOverlay()
        removeHandleOverlay()
        ServiceStateHolder.update(ServiceState.STOPPED)
        requestTileSync()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun showTapToDockOverlay() {
        removeHandleOverlay()
        removeTapToDockOverlay()

        val overlay = TapToDockOverlayView(
            context = this,
            prefs = prefs,
            onTapToDock = { edge, rawXRatio, rawYRatio ->
                val landscape = isLandscape()
                val clampedYRatio = prefs.clampYRatio(landscape, rawYRatio)
                if (prefs.isFreeFloatingActive()) {
                    prefs.saveFreePosition(
                        isLandscape = landscape,
                        xRatio = prefs.clampFreeXRatio(rawXRatio),
                        yRatio = clampedYRatio,
                        fromTapToDock = !landscape
                    )
                } else {
                    prefs.saveDockedPosition(
                        isLandscape = landscape,
                        edge = edge,
                        yRatio = clampedYRatio,
                        fromTapToDock = !landscape
                    )
                }
                volumeController.vibrateIfAllowed(HapticTrigger.TAP_TO_DOCK)
                enterActiveState(flashLanding = true)
            },
            onUseLastPosition = {
                volumeController.vibrateIfAllowed(HapticTrigger.TAP_TO_DOCK)
                enterActiveState(flashLanding = true)
            },
            onCancel = {
                stopServiceCompletely()
            }
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        tapToDockView = overlay
        windowManager.addView(overlay, params)
    }

    private fun removeTapToDockOverlay() {
        tapToDockView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
            tapToDockView = null
        }
    }

    private fun attachOrUpdateHandle() {
        val landscape = isLandscape()
        val (edge, ratio) = prefs.getEffectivePosition(landscape)
        val (freeX, freeY) = prefs.getEffectiveFreePosition(landscape)
        currentSide = edge
        currentXRatio = freeX
        currentYRatio = if (prefs.isFreeFloatingActive()) freeY else ratio

        if (handleView == null) {
            val view = EdgeHandleView(
                context = this,
                prefs = prefs,
                onVolumeTrigger = {
                    volumeController.vibrateIfAllowed(HapticTrigger.VOLUME_TAP)
                    volumeController.showSystemVolumePanel()
                },
                onDragUnlock = {
                    volumeController.vibrateIfAllowed(HapticTrigger.DRAG_UNLOCK)
                },
                onEdgeSwitchSnap = {
                    volumeController.vibrateIfAllowed(HapticTrigger.EDGE_SWITCH)
                },
                onDragMove = { rawX, rawY ->
                    handleDragMove(rawX, rawY)
                },
                onDragEnd = {
                    if (prefs.isFreeFloatingActive()) {
                        prefs.saveFreePosition(
                            isLandscape = isLandscape(),
                            xRatio = currentXRatio,
                            yRatio = currentYRatio,
                            fromTapToDock = false
                        )
                    } else {
                        prefs.saveDockedPosition(
                            isLandscape = isLandscape(),
                            edge = currentSide,
                            yRatio = currentYRatio,
                            fromTapToDock = false
                        )
                    }
                }
            )

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            handleView = view
            handleParams = params
            applyLayoutParams(view, params, landscape)
            windowManager.addView(view, params)
        } else {
            applyEffectivePosition()
        }
    }

    private fun applyEffectivePosition() {
        val view = handleView ?: return
        val params = handleParams ?: return
        val landscape = isLandscape()
        if (prefs.isFreeFloatingActive()) {
            val (freeX, freeY) = prefs.getEffectiveFreePosition(landscape)
            currentXRatio = freeX
            currentYRatio = freeY
        } else {
            val (edge, ratio) = prefs.getEffectivePosition(landscape)
            currentSide = edge
            currentYRatio = ratio
        }
        applyLayoutParams(view, params, landscape)
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun handleDragMove(rawX: Float, rawY: Float) {
        val view = handleView ?: return
        val params = handleParams ?: return
        val landscape = isLandscape()

        val rawYRatio = (rawY / screenHeightPx().toFloat()).coerceIn(0f, 1f)
        val clampedYRatio = prefs.clampYRatio(landscape, rawYRatio)

        if (prefs.isFreeFloatingActive()) {
            val rawXRatio = (rawX / screenWidthPx().toFloat()).coerceIn(0f, 1f)
            currentXRatio = prefs.clampFreeXRatio(rawXRatio)
            currentYRatio = clampedYRatio
        } else {
            currentSide = if (rawX < screenWidthPx() / 2f) EdgeSide.LEFT else EdgeSide.RIGHT
            currentYRatio = clampedYRatio
        }

        applyLayoutParams(view, params, landscape)
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    @SuppressLint("RtlHardcoded")
    private fun applyLayoutParams(
        view: EdgeHandleView,
        params: WindowManager.LayoutParams,
        landscape: Boolean
    ) {
        val screenW = screenWidthPx()
        val screenH = screenHeightPx()
        val density = resources.displayMetrics.density

        if (prefs.isFreeFloatingActive()) {
            val halfBallPx = (((prefs.ballSizeDp + 12f) / 2f) * density).toInt()
            // Absolute Gravity.LEFT ensures Arabic RTL never mirrors physical screen coordinates
            params.gravity = Gravity.TOP or Gravity.LEFT
            params.x = ((screenW * currentXRatio).toInt() - halfBallPx).coerceIn(0, (screenW - halfBallPx * 2).coerceAtLeast(0))
            params.y = ((screenH * currentYRatio).toInt() - halfBallPx).coerceAtLeast(0)
        } else {
            val halfHeightDp = if (prefs.handleShape == HandleShape.BALL) {
                (prefs.ballSizeDp + 12f) / 2f
            } else {
                prefs.handleHeightDp / 2f
            }
            val approxHalfHandle = (halfHeightDp * density).toInt()
            // Absolute Gravity.LEFT / Gravity.RIGHT to prevent RTL inversion
            params.gravity = Gravity.TOP or if (currentSide == EdgeSide.LEFT) Gravity.LEFT else Gravity.RIGHT
            params.x = if (prefs.handleShape == HandleShape.BALL) (4 * density).toInt() else 0
            params.y = ((screenH * currentYRatio).toInt() - approxHalfHandle).coerceAtLeast(0)
        }

        view.updateState(currentSide, landscape)
    }

    private fun removeHandleOverlay() {
        handleView?.let { view ->
            view.cleanup()
            runCatching { windowManager.removeViewImmediate(view) }
            handleView = null
            handleParams = null
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = getString(R.string.notif_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(isPaused: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayTriggerService::class.java).apply { action = ACTION_PAUSE_TOGGLE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val locateIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, LocateTrampolineActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, OverlayTriggerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = getString(if (isPaused) R.string.notif_title_paused else R.string.notif_title_active)
        val text = getString(if (isPaused) R.string.notif_text_paused else R.string.notif_text_active)
        val pauseLabel = getString(if (isPaused) R.string.action_resume else R.string.action_pause)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_edge_volume_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .addAction(0, pauseLabel, pauseIntent)
            .addAction(0, getString(R.string.action_locate), locateIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .build()
    }

    private fun requestTileSync() {
        runCatching {
            TileService.requestListeningState(
                this,
                ComponentName(this, EdgeVolumeTileService::class.java)
            )
        }
    }

    companion object {
        private const val CHANNEL_ID = "edge_volume_controls_v2"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_START_TAP_TO_DOCK = "io.github.edgevolume.action.START_TAP_TO_DOCK"
        const val ACTION_START_DIRECT = "io.github.edgevolume.action.START_DIRECT"
        const val ACTION_PAUSE_TOGGLE = "io.github.edgevolume.action.PAUSE_TOGGLE"
        const val ACTION_LOCATE_EXEC = "io.github.edgevolume.action.LOCATE_EXEC"
        const val ACTION_REFRESH_CONFIG = "io.github.edgevolume.action.REFRESH_CONFIG"
        const val ACTION_STOP = "io.github.edgevolume.action.STOP"
    }
}
