package com.myplatform.terminal.web.data

import android.content.Context
import android.provider.Settings

/** What the device reports about itself. */
fun interface DeviceInfo {
    /** The name of the device: on a payment terminal, its ID, e.g. "S1F2-000158213200001". */
    fun deviceName(): String?
}

class AndroidDeviceInfo(context: Context) : DeviceInfo {
    private val resolver = context.applicationContext.contentResolver

    override fun deviceName(): String? =
        runCatching { Settings.Global.getString(resolver, Settings.Global.DEVICE_NAME) }.getOrNull()
}

object TerminalIdentity {
    // The model, then the serial number: "S1F2-000158213200001", "V400m-346123456".
    private val TERMINAL_ID = Regex("^[A-Za-z0-9]+-\\d{6,}$")

    fun looksLikeTerminalId(value: String): Boolean = TERMINAL_ID.matches(value.trim())

    /** The ID set in Settings, else the device name when it's a terminal ID; null when there is neither. */
    fun resolve(override: String?, deviceName: String?): String? {
        override?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        return deviceName?.trim()?.takeIf { looksLikeTerminalId(it) }
    }
}
