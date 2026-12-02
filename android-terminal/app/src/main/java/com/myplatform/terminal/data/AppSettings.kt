package com.myplatform.terminal.data

import android.content.Context
import androidx.core.content.edit

interface AppSettings {
    val defaultBackendUrl: String

    /** The URL of the backend: the default one until it's changed. */
    var backendUrl: String

    /** Replaces the terminal ID the device reports, e.g. on an emulator. Empty when unset. */
    var terminalIdOverride: String
}

class PreferencesSettings(context: Context, override val defaultBackendUrl: String) : AppSettings {
    private val preferences = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    override var backendUrl: String
        get() = preferences.getString(KEY_BACKEND_URL, null)?.takeIf { it.isNotBlank() } ?: defaultBackendUrl
        set(value) {
            val url = value.trim()
            preferences.edit {
                if (url.isEmpty() || url == defaultBackendUrl) remove(KEY_BACKEND_URL) else putString(KEY_BACKEND_URL, url)
            }
        }

    override var terminalIdOverride: String
        get() = preferences.getString(KEY_TERMINAL_ID, null).orEmpty()
        set(value) {
            preferences.edit { putString(KEY_TERMINAL_ID, value.trim()) }
        }

    private companion object {
        const val KEY_BACKEND_URL = "backendUrl"
        const val KEY_TERMINAL_ID = "terminalId"
    }
}
