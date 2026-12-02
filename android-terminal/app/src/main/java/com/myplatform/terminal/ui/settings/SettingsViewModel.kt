package com.myplatform.terminal.ui.settings

import androidx.lifecycle.ViewModel
import com.myplatform.terminal.data.AppSettings
import com.myplatform.terminal.data.BackendUrl
import com.myplatform.terminal.data.TerminalIdentity
import com.myplatform.terminal.data.TerminalSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsUiState(
    val backendUrl: String = "",
    val defaultBackendUrl: String = "",
    /** Replaces the ID the device reports; empty to use it. */
    val terminalId: String = "",
    /** What the device reports as its name. */
    val deviceName: String? = null,
    val backendUrlError: String? = null,
    val terminalIdError: String? = null,
    /** Saved: the app identifies the terminal again. */
    val saved: Boolean = false,
)

class SettingsViewModel(
    private val settings: AppSettings,
    private val session: TerminalSession,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsUiState(
            backendUrl = settings.backendUrl,
            defaultBackendUrl = settings.defaultBackendUrl,
            terminalId = settings.terminalIdOverride,
            deviceName = session.deviceName()?.trim()?.takeIf { it.isNotEmpty() },
        )
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    fun onBackendUrlChange(value: String) {
        _state.update { it.copy(backendUrl = value, backendUrlError = null) }
    }

    fun onTerminalIdChange(value: String) {
        _state.update { it.copy(terminalId = value, terminalIdError = null) }
    }

    fun useDefaultBackendUrl() {
        _state.update { it.copy(backendUrl = it.defaultBackendUrl, backendUrlError = null) }
    }

    fun save() {
        val current = _state.value
        val backendUrl = current.backendUrl.trim().trimEnd('/')
        val terminalId = current.terminalId.trim()
        val backendUrlError = if (BackendUrl.normalize(backendUrl) == null) {
            "Enter an http or https URL, e.g. ${current.defaultBackendUrl}"
        } else null
        val terminalIdError = if (terminalId.isNotEmpty() && !TerminalIdentity.looksLikeTerminalId(terminalId)) {
            "Enter a terminal ID such as S1F2-000158213200001, or leave it empty."
        } else null
        if (backendUrlError != null || terminalIdError != null) {
            _state.update { it.copy(backendUrlError = backendUrlError, terminalIdError = terminalIdError) }
            return
        }
        settings.backendUrl = backendUrl
        settings.terminalIdOverride = terminalId
        session.clear()
        _state.update { it.copy(backendUrl = backendUrl, terminalId = terminalId, saved = true) }
    }
}
