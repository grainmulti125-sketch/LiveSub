package com.livesub.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.livesub.MainActivity
import com.livesub.core.model.ServiceStatus
import com.livesub.pipeline.SubtitlePipelineOrchestrator
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class LiveSubTileService : TileService() {

    @Inject lateinit var orchestrator: SubtitlePipelineOrchestrator

    override fun onStartListening() {
        super.onStartListening()
        val running = orchestrator.state.value.status == ServiceStatus.RUNNING
        qsTile?.apply {
            state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            subtitle = if (running) "Running" else "Tap to start"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val status = orchestrator.state.value.status
        if (status == ServiceStatus.RUNNING || status == ServiceStatus.PAUSED) {
            startService(Intent(this, LiveSubForegroundService::class.java).setAction(ServiceActions.ACTION_STOP))
            qsTile?.apply { state = Tile.STATE_INACTIVE; updateTile() }
        } else {
            // MediaProjection requires an Activity result prompt; launch MainActivity with auto-start flag
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("auto_start_capture", true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = PendingIntent.getActivity(this, 10, intent, PendingIntent.FLAG_IMMUTABLE)
                startActivityAndCollapse(pi)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
    }
}
