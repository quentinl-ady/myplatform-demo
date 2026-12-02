package com.myplatform.terminal.ui.settings

import com.myplatform.terminal.data.DeviceInfo
import com.myplatform.terminal.data.TerminalContext
import com.myplatform.terminal.data.TerminalSession
import com.myplatform.terminal.testing.FakeSettings
import com.myplatform.terminal.testing.TERMINAL_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsViewModelTest {
    private val settings = FakeSettings()
    private val session = TerminalSession(settings, DeviceInfo { TERMINAL_ID })

    @Test
    fun showsTheCurrentSettings() {
        settings.backendUrl = "http://10.0.2.2:8080"
        settings.terminalIdOverride = "V400m-346123456"
        val state = SettingsViewModel(settings, session).state.value
        assertEquals("http://10.0.2.2:8080", state.backendUrl)
        assertEquals("https://backend.test", state.defaultBackendUrl)
        assertEquals("V400m-346123456", state.terminalId)
        assertEquals(TERMINAL_ID, state.deviceName)
    }

    @Test
    fun refusesWhatIsNotAUrlOrATerminalId() {
        val viewModel = SettingsViewModel(settings, session)
        viewModel.onBackendUrlChange("backend.test")
        viewModel.onTerminalIdChange("front desk")
        viewModel.save()
        val state = viewModel.state.value
        assertNotNull(state.backendUrlError)
        assertNotNull(state.terminalIdError)
        assertFalse(state.saved)
        assertEquals("https://backend.test", settings.backendUrl)
        assertEquals("", settings.terminalIdOverride)

        viewModel.onBackendUrlChange("https://other.test")
        assertNull(viewModel.state.value.backendUrlError)
    }

    @Test
    fun savesAndForgetsTheStore() {
        session.start(TerminalContext(terminalId = TERMINAL_ID))
        val viewModel = SettingsViewModel(settings, session)
        viewModel.onBackendUrlChange(" http://192.168.1.20:8080/ ")
        viewModel.onTerminalIdChange(" V400m-346123456 ")
        viewModel.save()
        assertTrue(viewModel.state.value.saved)
        assertEquals("http://192.168.1.20:8080", settings.backendUrl)
        assertEquals("V400m-346123456", settings.terminalIdOverride)
        assertEquals("V400m-346123456", session.terminalId())
        assertNull(session.context.value)
    }

    @Test
    fun goesBackToTheDefaultUrl() {
        settings.backendUrl = "http://10.0.2.2:8080"
        val viewModel = SettingsViewModel(settings, session)
        viewModel.useDefaultBackendUrl()
        viewModel.save()
        assertEquals("https://backend.test", settings.backendUrl)
    }
}
