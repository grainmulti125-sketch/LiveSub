package com.livesub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(
    hasOverlayPermission: () -> Boolean,
    onRequestOverlay: () -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onFinish: () -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Welcome to LiveSub", style = MaterialTheme.typography.headlineMedium)
            Text(
                "LiveSub captures app audio and floats live translated subtitles over YouTube, VLC, MX Player, and browsers.",
                style = MaterialTheme.typography.bodyMedium
            )

            PermissionCard(
                title = "1. Display Over Other Apps (Required)",
                description = "Allows subtitles to float above other apps while remaining click-through.",
                actionLabel = if (hasOverlayPermission()) "Granted" else "Grant Overlay Permission",
                onClick = onRequestOverlay
            )

            PermissionCard(
                title = "2. Notifications & Microphone Fallback",
                description = "Notifications keep the session alive with Pause/Stop controls. Microphone is only used if you enable mic fallback.",
                actionLabel = "Grant Notifications & Mic",
                onClick = onRequestRuntimePermissions
            )

            PermissionCard(
                title = "3. Internal Audio Capture (MediaProjection)",
                description = "Android prompts for screen/audio capture permission each time you tap Start. LiveSub only reads audio — zero video frames are recorded.",
                actionLabel = "Got it",
                onClick = {}
            )

            PermissionCard(
                title = "4. Unrestricted Battery (Recommended)",
                description = "Prevents Android or OEM battery killers from terminating subtitles mid-video.",
                actionLabel = "Disable Battery Optimization",
                onClick = onRequestBatteryOptimization
            )

            Spacer(Modifier.height(8.dp))
            Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text("Continue to LiveSub")
            }
        }
    }
}

@Composable
private fun PermissionCard(title: String, description: String, actionLabel: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onClick) { Text(actionLabel) }
        }
    }
}
