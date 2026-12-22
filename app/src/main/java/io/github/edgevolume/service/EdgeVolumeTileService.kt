package io.github.edgevolume.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import io.github.edgevolume.R
import io.github.edgevolume.core.ServiceState
import io.github.edgevolume.core.ServiceStateHolder
import io.github.edgevolume.ui.MainActivity

class EdgeVolumeTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileVisual()
    }

    override fun onClick() {
        super.onClick()
        val currentState = ServiceStateHolder.current
        if (currentState == ServiceState.STOPPED) {
            if (!hasRequiredPermissions()) {
                openSettingsAndCollapse()
                return
            }
            val startIntent = Intent(this, OverlayTriggerService::class.java).apply {
                action = OverlayTriggerService.ACTION_START_DIRECT
            }
            ContextCompat.startForegroundService(this, startIntent)
        } else {
            val stopIntent = Intent(this, OverlayTriggerService::class.java).apply {
                action = OverlayTriggerService.ACTION_STOP
            }
            startService(stopIntent)
        }
        syncTileVisual()
    }

    private fun hasRequiredPermissions(): Boolean {
        if (!Settings.canDrawOverlays(this)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return true
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openSettingsAndCollapse() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun syncTileVisual() {
        val tile = qsTile ?: return
        when (ServiceStateHolder.current) {
            ServiceState.STOPPED -> {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = getString(R.string.status_stopped)
                }
            }
            ServiceState.ACTIVE -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = getString(R.string.status_active)
                }
            }
            ServiceState.PAUSED -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = getString(R.string.status_paused)
                }
            }
        }
        tile.updateTile()
    }
}
