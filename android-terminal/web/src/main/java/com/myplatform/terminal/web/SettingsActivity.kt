package com.myplatform.terminal.web

import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myplatform.terminal.web.data.AndroidDeviceInfo
import com.myplatform.terminal.web.data.PreferencesSettings
import com.myplatform.terminal.web.settings.SettingsScreen
import com.myplatform.terminal.web.settings.SettingsViewModel
import com.myplatform.terminal.web.ui.TerminalWebTheme

/** The URLs and the terminal ID. Saving them opens the page again. */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settings = PreferencesSettings(this, BuildConfig.WEB_APP_URL, BuildConfig.BACKEND_URL)
        val device = AndroidDeviceInfo(this)
        val webViewVersion = runCatching { WebView.getCurrentWebViewPackage()?.versionName }.getOrNull()
        setContent {
            TerminalWebTheme {
                SettingsScreen(
                    viewModel = viewModel { SettingsViewModel(settings, device) },
                    version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    webViewVersion = webViewVersion,
                    onBack = ::finish,
                    onSaved = {
                        setResult(RESULT_OK)
                        finish()
                    },
                )
            }
        }
    }
}
