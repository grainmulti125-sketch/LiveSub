package com.livesub.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.livesub.MainActivity
import com.livesub.core.data.PreferencesRepository
import com.livesub.core.model.AppSettings
import com.livesub.core.model.ServiceStatus
import com.livesub.core.model.SubtitleStyle
import com.livesub.feature.overlay.SubtitleOverlayManager
import com.livesub.pipeline.SubtitlePipelineOrchestrator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class LiveSubForegroundService : Service() {

    @Inject lateinit var orchestrator: SubtitlePipelineOrchestrator
    @Inject lateinit var overlayManager: SubtitleOverlayManager
    @Inject lateinit var prefsRepository: PreferencesRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaProjection: MediaProjection? = null
    private var latestSettings = AppSettings()
    private var isPaused = false
    private var isOverlayUnlocked = false

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopLiveSub()
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> orchestrator.setPaused(true)
            AudioManager.AUDIOFOCUS_GAIN -> if (!isPaused) orchestrator.setPaused(false)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        serviceScope.launch {
            prefsRepository.settingsFlow.collect { latestSettings = it }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ServiceActions.ACTION_START -> handleStart(intent)
            ServiceActions.ACTION_PAUSE_RESUME -> {
                isPaused = !isPaused
                orchestrator.setPaused(isPaused)
                refreshNotification()
            }
            ServiceActions.ACTION_TOGGLE_LOCK -> {
                isOverlayUnlocked = !isOverlayUnlocked
                overlayManager.setUnlocked(isOverlayUnlocked)
            }
            ServiceActions.ACTION_STOP -> stopLiveSub()
        }
        return START_NOT_STICKY
    }

    private fun handleStart(intent: Intent) {
        val micOnly = intent.getBooleanExtra(ServiceActions.EXTRA_MIC_ONLY, false)
        val serviceType = if (micOnly) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        } else {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        }

        val notification = buildNotification(paused = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, serviceType)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (!micOnly) {
            val resultCode = intent.getIntExtra(ServiceActions.EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(ServiceActions.EXTRA_RESULT_DATA, Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(ServiceActions.EXTRA_RESULT_DATA)
            }
            if (resultCode != Activity.RESULT_OK || resultData == null) {
                stopLiveSub()
                return
            }
            val pm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = pm.getMediaProjection(resultCode, resultData)?.apply {
                registerCallback(projectionCallback, null)
            }
        }

        val styleState = prefsRepository.styleFlow.stateIn(
            serviceScope, SharingStarted.Eagerly, SubtitleStyle()
        )
        val dualLineState = prefsRepository.settingsFlow.map { it.showDualLine }.stateIn(
            serviceScope, SharingStarted.Eagerly, latestSettings.showDualLine
        )

        overlayManager.show(
            subtitleFlow = orchestrator.subtitle,
            styleFlow = styleState,
            dualLineFlow = dualLineState,
            showFloatingBubble = latestSettings.showFloatingBubble,
            onTogglePause = {
                isPaused = !isPaused
                orchestrator.setPaused(isPaused)
                refreshNotification()
            },
            onPositionChanged = { x, y, w ->
                serviceScope.launch {
                    prefsRepository.updateStyle {
                        it.copy(positionXFraction = x, positionYFraction = y, widthFraction = w)
                    }
                }
            }
        )

        orchestrator.start(
            scope = serviceScope,
            mediaProjection = mediaProjection,
            settingsProvider = { latestSettings }
        )
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlayManager.onConfigurationChanged()
    }

    private fun stopLiveSub() {
        orchestrator.stop()
        overlayManager.hide()
        mediaProjection?.unregisterCallback(projectionCallback)
        mediaProjection?.stop()
        mediaProjection = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopLiveSub()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun refreshNotification() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(isPaused))
    }

    private fun buildNotification(paused: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val pauseIntent = PendingIntent.getService(
            this, 1,
            Intent(this, LiveSubForegroundService::class.java).setAction(ServiceActions.ACTION_PAUSE_RESUME),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val unlockIntent = PendingIntent.getService(
            this, 2,
            Intent(this, LiveSubForegroundService::class.java).setAction(ServiceActions.ACTION_TOGGLE_LOCK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 3,
            Intent(this, LiveSubForegroundService::class.java).setAction(ServiceActions.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val statusLabel = if (paused) "Paused" else "Listening & Translating"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("LiveSub Active")
            .setContentText(statusLabel)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, if (paused) "Resume" else "Pause", pauseIntent)
            .addAction(0, "Move/Lock", unlockIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "LiveSub Active Session", NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Controls for real-time translated subtitles" }
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "livesub_session"
        private const val NOTIFICATION_ID = 4001
    }
}
