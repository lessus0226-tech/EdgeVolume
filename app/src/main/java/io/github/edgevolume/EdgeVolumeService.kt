package io.github.edgevolume

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.service.quicksettings.TileService
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat

class EdgeVolumeService : Service() {

    private lateinit var prefs: EdgePrefs
    private lateinit var windowManager: WindowManager
    private lateinit var audioManager: AudioManager
    private lateinit var notificationManager: NotificationManager

    private val mainHandler = Handler(Looper.getMainLooper())
    private var handleView: EdgeHandleView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var isPaused = false
    private val clearLocateRunnable = Runnable {
        handleView?.setHighlighted(false)
    }

    override fun onCreate() {
        super.onCreate()
        prefs = EdgePrefs(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        createNotificationChannel()
        isRunning = true
        isServicePaused = false
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopCompletely()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP -> {
                stopCompletely()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_PAUSE -> {
                ensureForeground()
                if (isPaused) {
                    isPaused = false
                    isServicePaused = false
                    attachOverlay()
                } else {
                    isPaused = true
                    isServicePaused = true
                    detachOverlay()
                }
                updateNotification()
                notifyStateChanged()
                return START_NOT_STICKY
            }

            ACTION_LOCATE -> {
                ensureForeground()
                if (isPaused) {
                    isPaused = false
                    isServicePaused = false
                    attachOverlay()
                    updateNotification()
                    notifyStateChanged()
                }
                locateHandle()
                return START_NOT_STICKY
            }

            ACTION_REFRESH_SETTINGS -> {
                ensureForeground()
                if (!isPaused) {
                    applyHandleConfiguration()
                }
                return START_NOT_STICKY
            }

            else -> {
                ensureForeground()
                if (!isPaused && handleView == null) {
                    attachOverlay()
                }
                notifyStateChanged()
                return START_NOT_STICKY
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!isPaused && handleView != null) {
            applyHandleConfiguration()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        detachOverlay()
        isRunning = false
        isServicePaused = false
        notifyStateChanged()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumeIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, EdgeVolumeService::class.java).apply { action = ACTION_TOGGLE_PAUSE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val locateIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, LocateTrampolineActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, EdgeVolumeService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isPaused) getString(R.string.notif_title_paused) else getString(R.string.notif_title_active)
        val text = if (isPaused) getString(R.string.notif_text_paused) else getString(R.string.notif_text_active)
        val pauseLabel = if (isPaused) getString(R.string.action_resume) else getString(R.string.action_pause)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_edge_volume)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, pauseLabel, pauseResumeIntent)
            .addAction(0, getString(R.string.action_locate), locateIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .build()
    }

    private fun updateNotification() {
        notificationManager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun attachOverlay() {
        if (handleView != null) return

        val density = resources.displayMetrics.density
        val touchWidthPx = (24f * density).toInt()
        val handleHeightPx = (72f * density).toInt()

        val view = EdgeHandleView(
            context = this,
            onTriggerVolume = { triggerVolumePanel() },
            onDragStart = { vibrateLight() },
            onDragMove = { rawX, rawY -> updateDragPosition(rawX, rawY) },
            onDragEnd = { rawX, rawY -> finishDragPosition(rawX, rawY) }
        )

        val params = WindowManager.LayoutParams(
            touchWidthPx,
            handleHeightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        handleView = view
        layoutParams = params
        applyHandleConfiguration(addView = true)
    }

    private fun detachOverlay() {
        handleView?.let { view ->
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: IllegalArgumentException) {
            }
        }
        handleView = null
        layoutParams = null
    }

    private fun applyHandleConfiguration(addView: Boolean = false) {
        val view = handleView ?: return
        val params = layoutParams ?: return

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val isRight = prefs.isRightEdge(isLandscape)
        val yFraction = prefs.getYFraction(isLandscape)
        val requireDoubleTap = prefs.alwaysDoubleTap || (isLandscape && prefs.doubleTapInLandscape)

        val (_, screenHeight) = getScreenSize()
        val safeTop = (screenHeight * SAFE_TOP_FRACTION).toInt()
        val safeBottom = (screenHeight * SAFE_BOTTOM_FRACTION).toInt() - params.height
        val targetY = (screenHeight * yFraction - params.height / 2f).toInt()
            .coerceIn(safeTop, safeBottom.coerceAtLeast(safeTop))

        params.gravity = Gravity.TOP or (if (isRight) Gravity.END else Gravity.START)
        params.x = 0
        params.y = targetY

        view.configure(
            isRightEdge = isRight,
            pillWidthDp = prefs.handleWidthDp,
            opacityPercent = prefs.handleOpacityPercent,
            requireDoubleTap = requireDoubleTap
        )

        if (addView) {
            windowManager.addView(view, params)
        } else {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun updateDragPosition(rawX: Float, rawY: Float) {
        val view = handleView ?: return
        val params = layoutParams ?: return

        val (screenWidth, screenHeight) = getScreenSize()
        val isRight = rawX > screenWidth / 2f
        val safeTop = (screenHeight * SAFE_TOP_FRACTION).toInt()
        val safeBottom = (screenHeight * SAFE_BOTTOM_FRACTION).toInt() - params.height
        val clampedY = (rawY - params.height / 2f).toInt()
            .coerceIn(safeTop, safeBottom.coerceAtLeast(safeTop))

        params.gravity = Gravity.TOP or (if (isRight) Gravity.END else Gravity.START)
        params.y = clampedY

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val requireDoubleTap = prefs.alwaysDoubleTap || (isLandscape && prefs.doubleTapInLandscape)
        view.configure(
            isRightEdge = isRight,
            pillWidthDp = prefs.handleWidthDp,
            opacityPercent = prefs.handleOpacityPercent,
            requireDoubleTap = requireDoubleTap
        )
        windowManager.updateViewLayout(view, params)
    }

    private fun finishDragPosition(rawX: Float, rawY: Float) {
        val (screenWidth, screenHeight) = getScreenSize()
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val isRight = rawX > screenWidth / 2f
        val yFraction = (rawY / screenHeight.toFloat()).coerceIn(SAFE_TOP_FRACTION, SAFE_BOTTOM_FRACTION)

        prefs.savePosition(isLandscape, isRight, yFraction)
        applyHandleConfiguration()
        vibrateLight()
    }

    private fun triggerVolumePanel() {
        vibrateLight()
        audioManager.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
    }

    private fun locateHandle() {
        mainHandler.removeCallbacks(clearLocateRunnable)
        handleView?.setHighlighted(true)
        vibrateLocatePattern()
        mainHandler.postDelayed(clearLocateRunnable, LOCATE_HIGHLIGHT_MS)
    }

    private fun getScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels to metrics.heightPixels
        }
    }

    private fun getVibrator(): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun vibrateLight() {
        val vibrator = getVibrator()
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createOneShot(25L, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun vibrateLocatePattern() {
        val vibrator = getVibrator()
        if (!vibrator.hasVibrator()) return
        val timings = longArrayOf(0L, 120L, 140L, 120L)
        vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
    }

    private fun stopCompletely() {
        detachOverlay()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notifyStateChanged() {
        sendBroadcast(Intent(ACTION_STATE_CHANGED).setPackage(packageName))
        TileService.requestListeningState(this, ComponentName(this, EdgeVolumeTileService::class.java))
    }

    companion object {
        private const val CHANNEL_ID = "edge_volume_channel"
        private const val NOTIFICATION_ID = 1001
        private const val LOCATE_HIGHLIGHT_MS = 3000L
        private const val SAFE_TOP_FRACTION = 0.12f
        private const val SAFE_BOTTOM_FRACTION = 0.88f

        const val ACTION_TOGGLE_PAUSE = "io.github.edgevolume.ACTION_TOGGLE_PAUSE"
        const val ACTION_LOCATE = "io.github.edgevolume.ACTION_LOCATE"
        const val ACTION_STOP = "io.github.edgevolume.ACTION_STOP"
        const val ACTION_REFRESH_SETTINGS = "io.github.edgevolume.ACTION_REFRESH_SETTINGS"
        const val ACTION_STATE_CHANGED = "io.github.edgevolume.ACTION_STATE_CHANGED"

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var isServicePaused: Boolean = false
            private set
    }
}
