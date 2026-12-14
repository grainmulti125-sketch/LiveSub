package com.livesub.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HelpScreen(onRequestBatteryOptimization: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Help & Known Limitations", style = MaterialTheme.typography.headlineSmall)

        HelpCard(
            title = "DRM-Protected Apps (Netflix, Prime Video, Disney+)",
            body = "Android's AudioPlaybackCapture API enforces each app's capture policy. Apps with DRM or ALLOW_CAPTURE_BY_NONE output silence to internal audio capture. Enable \"Use microphone fallback\" on the Home tab when watching DRM content on speaker."
        )
        HelpCard(
            title = "Android 14+ Single-Use Capture Prompt",
            body = "Starting on Android 14 (API 34), MediaProjection tokens cannot be reused across sessions. Android requires confirming the capture dialog each time you start a new LiveSub session."
        )
        HelpCard(
            title = "Malayalam Offline Translation",
            body = "Google ML Kit's on-device translation library does not ship a Malayalam language pack. Select Online mode with Google Cloud Translate for Malayalam; Whisper.cpp still transcribes Malayalam speech offline."
        )
        HelpCard(
            title = "Phone Calls & VoIP Audio",
            body = "Android blocks internal capture of cellular voice calls and certain VoIP streams for privacy."
        )
        HelpCard(
            title = "Subtitles Stopping in Background",
            body = "Manufacturers like Xiaomi, Samsung, OnePlus, and Oppo aggressively kill foreground services. Disable battery optimization for LiveSub and lock it in your Recents screen."
        )

        OutlinedButton(onClick = onRequestBatteryOptimization, modifier = Modifier.fillMaxWidth()) {
            Text("Open Battery Optimization Settings")
        }
    }
}

@Composable
private fun HelpCard(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodySmall)
        }
    }
}
