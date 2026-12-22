package io.github.edgevolume.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import io.github.edgevolume.service.OverlayTriggerService

class LocateTrampolineActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val serviceIntent = Intent(this, OverlayTriggerService::class.java).apply {
            action = OverlayTriggerService.ACTION_LOCATE_EXEC
        }
        startService(serviceIntent)
        finish()
    }
}
