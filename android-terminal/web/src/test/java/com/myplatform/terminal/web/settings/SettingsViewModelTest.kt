package com.myplatform.terminal.web.settings

import com.myplatform.terminal.web.data.DeviceInfo
import com.myplatform.terminal.web.testing.FakeSettings
import com.myplatform.terminal.web.testing.TERMINAL_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsViewModelTest {
    private val settings = FakeSettings()
    private val device = DeviceInfo { TERMINAL_ID }

    @Test
    fun showsTheCurrentSettings() {
        settings.webAppUrl = "http://10.0.2.2:4200"
        settings.backendUrl = "http://10.0.2.2:8080"
        settings.terminalIdOverride = "V400m-346123456"
        val state = SettingsViewModel(settings, device).state.value
        assertEquals("http://10.0.2.2:4200", state.webAppUrl)
        assertEquals("https://web.test", state.defaultWebAppUrl)
        assertEquals("http://10.0.2.2:8080", state.backendUrl)
        assertEquals("", state.defaultBackendUrl)
        assertEquals("V400m-346123456", state.terminalId)
        assertEquals(TERMINAL_ID, state.deviceName)
    }

    @Test
    fun refusesWhatIsNotAUrlOrATerminalId() {
        val viewModel = SettingsViewModel(settings, device)
        viewModel.onWebAppUrlChange("web.test")
        viewModel.onBackendUrlChange("ftp://backend.test")
        viewModel.onTerminalIdChange("front desk")
        viewModel.save()
        val state = viewModel.state.value
        assertNotNull(state.webAppUrlError)
        assertNotNull(state.backendUrlError)
        assertNotNull(state.terminalIdError)
        assertFalse(state.saved)
        assertEquals("https://web.test", settings.webAppUrl)
        assertEquals("", settings.backendUrl)
        assertEquals("", settings.terminalIdOverride)

        viewModel.onWebAppUrlChange("https://other.test")
        assertNull(viewModel.state.value.webAppUrlError)
    }

    @Test
    fun savesTheUrlsWithoutTheirTrailingSlash() {
        val viewModel = SettingsViewModel(settings, device)
        viewModel.onWebAppUrlChange(" http://192.168.1.20:4200/ ")
        viewModel.onBackendUrlChange(" http://192.168.1.20:8080/ ")
        viewModel.onTerminalIdChange(" V400m-346123456 ")
        viewModel.save()
        assertTrue(viewModel.state.value.saved)
        assertEquals("http://192.168.1.20:4200", settings.webAppUrl)
        assertEquals("http://192.168.1.20:8080", settings.backendUrl)
        assertEquals("V400m-346123456", settings.terminalIdOverride)
    }

    @Test
    fun anEmptyBackendUrlIsTheOneOfTheWebApp() {
        settings.backendUrl = "http://10.0.2.2:8080"
        val viewModel = SettingsViewModel(settings, device)
        viewModel.onBackendUrlChange("  ")
        viewModel.save()
        assertTrue(viewModel.state.value.saved)
        assertEquals("", settings.backendUrl)
    }

    @Test
    fun goesBackToTheDefaultUrls() {
        val custom = FakeSettings(defaultBackendUrl = "https://backend.test")
        custom.webAppUrl = "http://10.0.2.2:4200"
        custom.backendUrl = ""
        val viewModel = SettingsViewModel(custom, device)
        viewModel.useDefaultWebAppUrl()
        viewModel.useDefaultBackendUrl()
        viewModel.save()
        assertEquals("https://web.test", custom.webAppUrl)
        assertEquals("https://backend.test", custom.backendUrl)
    }
}
