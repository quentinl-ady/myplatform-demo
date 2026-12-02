package com.myplatform.terminal

import android.app.Application
import com.myplatform.terminal.data.AndroidDeviceInfo
import com.myplatform.terminal.data.AndroidNetworkMonitor
import com.myplatform.terminal.data.AppSettings
import com.myplatform.terminal.data.InvoiceRepository
import com.myplatform.terminal.data.PreferencesSettings
import com.myplatform.terminal.data.RemoteInvoiceRepository
import com.myplatform.terminal.data.TerminalApiFactory
import com.myplatform.terminal.data.TerminalSession

/** Holds the dependencies the screens share. */
class TerminalApplication : Application() {
    val settings: AppSettings by lazy { PreferencesSettings(this, BuildConfig.BACKEND_URL) }

    val session: TerminalSession by lazy { TerminalSession(settings, AndroidDeviceInfo(this)) }

    val repository: InvoiceRepository by lazy {
        RemoteInvoiceRepository(TerminalApiFactory(), settings, AndroidNetworkMonitor(this))
    }
}
