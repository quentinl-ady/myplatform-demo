package com.myplatform.terminal.web.testing

import com.myplatform.terminal.web.data.AppSettings

const val TERMINAL_ID = "S1F2-000158213200001"

class FakeSettings(
    override val defaultWebAppUrl: String = "https://web.test",
    override val defaultBackendUrl: String = "",
) : AppSettings {
    override var webAppUrl: String = defaultWebAppUrl
    override var backendUrl: String = defaultBackendUrl
    override var terminalIdOverride: String = ""
}
