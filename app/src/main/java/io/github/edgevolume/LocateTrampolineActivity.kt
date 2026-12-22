package io.github.edgevolume

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle

/**
 * Transparent trampoline Activity used by the "Locate" notification action.
 * Starting an Activity from a notification automatically collapses the notification
 * shade across Android 8–15+ without using deprecated ACTION_CLOSE_SYSTEM_DIALOGS.
 */
class LocateTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val locateIntent = Intent(this, EdgeVolumeService::class.java).apply {
            action = EdgeVolumeService.ACTION_LOCATE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(locateIntent)
        } else {
            startService(locateIntent)
        }

        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
