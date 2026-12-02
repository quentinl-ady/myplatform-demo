package com.myplatform.terminal.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myplatform.terminal.model.Tone
import com.myplatform.terminal.ui.components.LoadingPanel
import com.myplatform.terminal.ui.components.MessagePanel
import kotlinx.coroutines.delay

/** After this, the backend is probably waking up. */
private const val SLOW_START_MS = 8_000L

@Composable
fun StartScreen(viewModel: StartViewModel, onReady: () -> Unit, onSettings: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.context) {
        if (state.context != null) onReady()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            when {
                state.loading || state.context != null -> {
                    var slow by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(SLOW_START_MS)
                        slow = true
                    }
                    LoadingPanel(
                        text = "Connecting terminal ${state.terminalId.orEmpty()}…",
                        hint = if (slow) "The server can take up to a minute to wake up." else null,
                    )
                }
                state.missingId -> StartMessage(
                    title = "Terminal ID missing",
                    message = "This device doesn't report a terminal ID. Enter it in Settings, " +
                        "e.g. S1F2-000158213200001.",
                    details = null,
                    onRetry = viewModel::identify,
                    onSettings = onSettings,
                )
                else -> StartMessage(
                    title = "Couldn't open the invoices",
                    message = state.error,
                    details = "Terminal ${state.terminalId.orEmpty()}\nServer ${state.backendUrl}",
                    onRetry = viewModel::identify,
                    onSettings = onSettings,
                )
            }
        }
    }
}

@Composable
private fun StartMessage(
    title: String,
    message: String?,
    details: String?,
    onRetry: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MessagePanel(icon = Icons.Filled.Warning, title = title, message = message, tone = Tone.WARNING) {
            if (details != null) {
                Text(
                    details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Try again") }
                OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Settings")
                }
            }
        }
    }
}
