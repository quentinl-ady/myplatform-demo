package com.myplatform.terminal.web.settings

import androidx.lifecycle.ViewModel
import com.myplatform.terminal.web.data.AppSettings
import com.myplatform.terminal.web.data.DeviceInfo
import com.myplatform.terminal.web.data.TerminalIdentity
import com.myplatform.terminal.web.page.TerminalPage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsUiState(
    val webAppUrl: String = "",
    val defaultWebAppUrl: String = "",
    /** Empty for the backend of the web app. */
    val backendUrl: String = "",
    val defaultBackendUrl: String = "",
    /** Replaces the ID the device reports; empty to use it. */
    val terminalId: String = "",
    /** What the device reports as its name. */
    val deviceName: String? = null,
    val webAppUrlError: String? = null,
    val backendUrlError: String? = null,
    val terminalIdError: String? = null,
    /** Saved: the app opens the page again. */
    val saved: Boolean = false,
)

class SettingsViewModel(private val settings: AppSettings, device: DeviceInfo) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsUiState(
            webAppUrl = settings.webAppUrl,
            defaultWebAppUrl = settings.defaultWebAppUrl,
            backendUrl = settings.backendUrl,
            defaultBackendUrl = settings.defaultBackendUrl,
            terminalId = settings.terminalIdOverride,
            deviceName = device.deviceName()?.trim()?.takeIf { it.isNotEmpty() },
        )
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    fun onWebAppUrlChange(value: String) {
        _state.update { it.copy(webAppUrl = value, webAppUrlError = null) }
    }

    fun onBackendUrlChange(value: String) {
        _state.update { it.copy(backendUrl = value, backendUrlError = null) }
    }

    fun onTerminalIdChange(value: String) {
        _state.update { it.copy(terminalId = value, terminalIdError = null) }
    }

    fun useDefaultWebAppUrl() {
        _state.update { it.copy(webAppUrl = it.defaultWebAppUrl, webAppUrlError = null) }
    }

    fun useDefaultBackendUrl() {
        _state.update { it.copy(backendUrl = it.defaultBackendUrl, backendUrlError = null) }
    }

    fun save() {
        val current = _state.value
        val webAppUrl = TerminalPage.normalizeBaseUrl(current.webAppUrl)
        val backendText = current.backendUrl.trim()
        val backendUrl = if (backendText.isEmpty()) "" else TerminalPage.normalizeBaseUrl(backendText)
        val terminalId = current.terminalId.trim()
        val webAppUrlError = if (webAppUrl == null) {
            "Enter an http or https URL, e.g. ${current.defaultWebAppUrl}"
        } else null
        val backendUrlError = if (backendUrl == null) "Enter an http or https URL, or leave it empty." else null
        val terminalIdError = if (terminalId.isNotEmpty() && !TerminalIdentity.looksLikeTerminalId(terminalId)) {
            "Enter a terminal ID such as S1F2-000158213200001, or leave it empty."
        } else null
        if (webAppUrl == null || backendUrl == null || terminalIdError != null) {
            _state.update {
                it.copy(webAppUrlError = webAppUrlError, backendUrlError = backendUrlError, terminalIdError = terminalIdError)
            }
            return
        }
        settings.webAppUrl = webAppUrl
        settings.backendUrl = backendUrl
        settings.terminalIdOverride = terminalId
        _state.update { it.copy(webAppUrl = webAppUrl, backendUrl = backendUrl, terminalId = terminalId, saved = true) }
    }
}
