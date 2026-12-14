package com.livesub

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.livesub.service.LiveSubForegroundService
import com.livesub.service.ServiceActions
import com.livesub.ui.MainViewModel
import com.livesub.ui.navigation.LiveSubNavHost
import com.livesub.ui.theme.LiveSubTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val intent = Intent(this, LiveSubForegroundService::class.java).apply {
                action = ServiceActions.ACTION_START
                putExtra(ServiceActions.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ServiceActions.EXTRA_RESULT_DATA, result.data)
                putExtra(ServiceActions.EXTRA_MIC_ONLY, false)
            }
            ContextCompat.startForegroundService(this, intent)
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions refreshed reactively by UI */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.getBooleanExtra("auto_start_capture", false) == true) {
            startCaptureSession()
        }

        setContent {
            val settings by viewModel.settings.collectAsState()
            LiveSubTheme(themeMode = settings.themeMode) {
                LiveSubNavHost(
                    viewModel = viewModel,
                    onStartCapture = { startCaptureSession() },
                    onStopCapture = { stopCaptureSession() },
                    onRequestOverlayPermission = { openOverlaySettings() },
                    onRequestRuntimePermissions = { requestAudioAndNotificationPermissions() },
                    onRequestBatteryOptimization = { requestIgnoreBatteryOptimization() },
                    hasOverlayPermission = { Settings.canDrawOverlays(this) },
                    isIgnoringBatteryOptimizations = {
                        val pm = getSystemService(POWER_SERVICE) as PowerManager
                        pm.isIgnoringBatteryOptimizations(packageName)
                    }
                )
            }
        }
    }

    private fun startCaptureSession() {
        if (!Settings.canDrawOverlays(this)) {
            openOverlaySettings()
            return
        }
        val cfg = viewModel.settings.value
        if (cfg.useMicrophoneFallback) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestAudioAndNotificationPermissions()
                return
            }
            val intent = Intent(this, LiveSubForegroundService::class.java).apply {
                action = ServiceActions.ACTION_START
                putExtra(ServiceActions.EXTRA_MIC_ONLY, true)
            }
            ContextCompat.startForegroundService(this, intent)
        } else {
            val pm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projectionLauncher.launch(pm.createScreenCaptureIntent())
        }
    }

    private fun stopCaptureSession() {
        startService(Intent(this, LiveSubForegroundService::class.java).setAction(ServiceActions.ACTION_STOP))
    }

    private fun openOverlaySettings() {
        startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
        )
    }

    private fun requestAudioAndNotificationPermissions() {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    private fun requestIgnoreBatteryOptimization() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }
    }
}
