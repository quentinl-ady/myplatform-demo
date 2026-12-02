package com.myplatform.terminal.ui.invoices

import com.myplatform.terminal.data.ApiException
import com.myplatform.terminal.data.DeviceInfo
import com.myplatform.terminal.data.TerminalSession
import com.myplatform.terminal.model.InvoiceFilter
import com.myplatform.terminal.testing.FakeRepository
import com.myplatform.terminal.testing.FakeSettings
import com.myplatform.terminal.testing.MainDispatcherRule
import com.myplatform.terminal.testing.TERMINAL_ID
import com.myplatform.terminal.testing.openInvoice
import com.myplatform.terminal.testing.paidInvoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class InvoicesViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeRepository()
    private val session = TerminalSession(FakeSettings(), DeviceInfo { TERMINAL_ID })

    @Test
    fun loadsTheStoreAndItsInvoices() {
        repository.invoices = listOf(openInvoice(1), paidInvoice(2), openInvoice(3).copy(status = "OVERDUE"))
        val viewModel = InvoicesViewModel(repository, session)
        val state = viewModel.state.value
        assertTrue(state.loaded)
        assertFalse(state.loading)
        assertNull(state.error)
        assertEquals("Acme Bakery", state.context?.companyName)
        assertEquals(repository.context, session.context.value)
        assertEquals(listOf(1L, 3L), state.visible.map { it.id })
        assertEquals(2, state.count(InvoiceFilter.TO_COLLECT))

        viewModel.select(InvoiceFilter.PAID)
        assertEquals(listOf(2L), viewModel.state.value.visible.map { it.id })
        viewModel.select(InvoiceFilter.ALL)
        assertEquals(3, viewModel.state.value.visible.size)
    }

    @Test
    fun reusesTheStoreFoundAtStart() {
        session.start(repository.context)
        InvoicesViewModel(repository, session)
        assertEquals(listOf("invoices $TERMINAL_ID"), repository.calls)
    }

    @Test
    fun reloadsTheListWhenTheScreenComesBackButNotWhenItFirstShows() {
        session.start(repository.context)
        val viewModel = InvoicesViewModel(repository, session)
        viewModel.onResume()
        assertEquals(listOf("invoices $TERMINAL_ID"), repository.calls)

        viewModel.onResume()
        assertEquals(List(2) { "invoices $TERMINAL_ID" }, repository.calls)
    }

    @Test
    fun aFailedRefreshKeepsTheInvoices() {
        repository.invoices = listOf(openInvoice(1))
        val viewModel = InvoicesViewModel(repository, session)
        repository.failure = ApiException(
            ApiException.Kind.UNREACHABLE, "The terminal is offline. Check its network connection.",
        )
        viewModel.refresh()
        val state = viewModel.state.value
        assertEquals("The terminal is offline. Check its network connection.", state.error)
        assertTrue(state.loaded)
        assertEquals(listOf(1L), state.invoices.map { it.id })
    }

    @Test
    fun showsWhyTheInvoicesDidNotLoad() {
        repository.failure = ApiException(ApiException.Kind.SERVER, "Something went wrong on the server.")
        val viewModel = InvoicesViewModel(repository, session)
        assertFalse(viewModel.state.value.loaded)
        assertEquals("Something went wrong on the server.", viewModel.state.value.error)
    }
}
