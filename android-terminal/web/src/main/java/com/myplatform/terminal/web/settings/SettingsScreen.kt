package com.myplatform.terminal.web.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myplatform.terminal.web.data.TerminalIdentity

private const val EXAMPLE_TERMINAL_ID = "S1F2-000158213200001"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    version: String,
    webViewVersion: String?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    val deviceTerminalId = state.deviceName?.takeIf(TerminalIdentity::looksLikeTerminalId)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        // Unlike the default insets, these include the keyboard: the fields stay above it.
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionTitle("Page")
            OutlinedTextField(
                value = state.webAppUrl,
                onValueChange = viewModel::onWebAppUrlChange,
                label = { Text("Web app URL") },
                supportingText = {
                    Text(state.webAppUrlError ?: "The app opens its terminal page. Default: ${state.defaultWebAppUrl}")
                },
                isError = state.webAppUrlError != null,
                singleLine = true,
                keyboardOptions = urlKeyboard,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!sameUrl(state.webAppUrl, state.defaultWebAppUrl)) {
                TextButton(onClick = viewModel::useDefaultWebAppUrl) { Text("Use the default URL") }
            }

            SectionTitle("Server", modifier = Modifier.padding(top = 16.dp))
            OutlinedTextField(
                value = state.backendUrl,
                onValueChange = viewModel::onBackendUrlChange,
                label = { Text("Backend URL") },
                placeholder = { Text("The backend of the web app") },
                supportingText = {
                    Text(
                        state.backendUrlError ?: buildString {
                            if (state.defaultBackendUrl.isNotEmpty()) append("Default: ${state.defaultBackendUrl}. ")
                            append("Leave empty to use the backend of the web app.")
                        }
                    )
                },
                isError = state.backendUrlError != null,
                singleLine = true,
                keyboardOptions = urlKeyboard,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.defaultBackendUrl.isNotEmpty() && !sameUrl(state.backendUrl, state.defaultBackendUrl)) {
                TextButton(onClick = viewModel::useDefaultBackendUrl) { Text("Use the default URL") }
            }

            SectionTitle("Terminal", modifier = Modifier.padding(top = 16.dp))
            OutlinedTextField(
                value = state.terminalId,
                onValueChange = viewModel::onTerminalIdChange,
                label = { Text("Terminal ID") },
                placeholder = { Text(deviceTerminalId ?: EXAMPLE_TERMINAL_ID) },
                supportingText = {
                    Text(
                        state.terminalIdError
                            ?: if (deviceTerminalId != null) {
                                "Leave empty to use the ID of this terminal, $deviceTerminalId."
                            } else {
                                "This device doesn't report a terminal ID. Enter the ID of the terminal whose " +
                                    "store you want to see, e.g. on an emulator."
                            }
                    )
                },
                isError = state.terminalIdError != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.save() }),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = viewModel::save,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .heightIn(min = 52.dp),
            ) { Text("Save") }
            Text(
                listOfNotNull("Version $version", webViewVersion?.let { "WebView $it" }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

private val urlKeyboard = KeyboardOptions(
    autoCorrectEnabled = false,
    keyboardType = KeyboardType.Uri,
    imeAction = ImeAction.Next,
)

private fun sameUrl(a: String, b: String) = a.trim().trimEnd('/') == b.trim().trimEnd('/')

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { heading() },
    )
}
