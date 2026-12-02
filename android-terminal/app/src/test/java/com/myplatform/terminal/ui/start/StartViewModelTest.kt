package com.myplatform.terminal.ui.start

import com.myplatform.terminal.data.ApiException
import com.myplatform.terminal.data.DeviceInfo
import com.myplatform.terminal.data.TerminalSession
import com.myplatform.terminal.testing.FakeRepository
import com.myplatform.terminal.testing.FakeSettings
import com.myplatform.terminal.testing.MainDispatcherRule
import com.myplatform.terminal.testing.TERMINAL_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StartViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeRepository()
    private val settings = FakeSettings()
    private var deviceName: String? = TERMINAL_ID
    private val session = TerminalSession(settings, DeviceInfo { deviceName })

    @Test
    fun findsTheStoreOfTheTerminal() {
        val viewModel = StartViewModel(repository, session, settings)
        val state = viewModel.state.value
        assertEquals(TERMINAL_ID, state.terminalId)
        assertFalse(state.loading)
        assertEquals(repository.context, state.context)
        assertEquals(repository.context, session.context.value)
        assertEquals(listOf("context $TERMINAL_ID"), repository.calls)
    }

    @Test
    fun asksForTheTerminalIdWhenTheDeviceHasNone() {
        deviceName = "sdk_gphone64_arm64"
        val viewModel = StartViewModel(repository, session, settings)
        assertTrue(viewModel.state.value.missingId)
        assertEquals(emptyList<String>(), repository.calls)

        settings.terminalIdOverride = "V400m-346123456"
        viewModel.identify()
        assertEquals(listOf("context V400m-346123456"), repository.calls)
        assertEquals(repository.context, viewModel.state.value.context)
    }

    @Test
    fun showsWhyTheTerminalCanNotBeUsedAndTriesAgain() {
        repository.failure = ApiException(
            ApiException.Kind.REJECTED, "This terminal isn't assigned to a store of the platform.", 404,
        )
        val viewModel = StartViewModel(repository, session, settings)
        assertEquals("This terminal isn't assigned to a store of the platform.", viewModel.state.value.error)
        assertEquals(settings.backendUrl, viewModel.state.value.backendUrl)
        assertNull(viewModel.state.value.context)

        repository.failure = null
        viewModel.identify()
        assertNull(viewModel.state.value.error)
        assertEquals(repository.context, viewModel.state.value.context)
    }
}
