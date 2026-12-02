package com.myplatform.terminal.web.data

import android.content.Context
import androidx.core.content.edit

interface AppSettings {
    val defaultWebAppUrl: String

    /** The web app whose terminal page the app shows: the default one until it's changed. */
    var webAppUrl: String

    /** Empty when the page calls the backend of the web app. */
    val defaultBackendUrl: String

    /** The backend the page calls instead of the one of the web app. Empty for the one of the web app. */
    var backendUrl: String

    /** Replaces the terminal ID the device reports, e.g. on an emulator. Empty when unset. */
    var terminalIdOverride: String
}

class PreferencesSettings(
    context: Context,
    override val defaultWebAppUrl: String,
    override val defaultBackendUrl: String,
) : AppSettings {
    private val preferences = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    override var webAppUrl: String
        get() = preferences.getString(KEY_WEB_APP_URL, null)?.takeIf { it.isNotBlank() } ?: defaultWebAppUrl
        set(value) {
            val url = value.trim()
            preferences.edit {
                if (url.isEmpty() || url == defaultWebAppUrl) remove(KEY_WEB_APP_URL) else putString(KEY_WEB_APP_URL, url)
            }
        }

    // Kept even when empty: an empty URL then replaces a default one.
    override var backendUrl: String
        get() = preferences.getString(KEY_BACKEND_URL, null) ?: defaultBackendUrl
        set(value) {
            val url = value.trim()
            preferences.edit {
                if (url == defaultBackendUrl) remove(KEY_BACKEND_URL) else putString(KEY_BACKEND_URL, url)
            }
        }

    override var terminalIdOverride: String
        get() = preferences.getString(KEY_TERMINAL_ID, null).orEmpty()
        set(value) {
            preferences.edit { putString(KEY_TERMINAL_ID, value.trim()) }
        }

    private companion object {
        const val KEY_WEB_APP_URL = "webAppUrl"
        const val KEY_BACKEND_URL = "backendUrl"
        const val KEY_TERMINAL_ID = "terminalId"
    }
}
