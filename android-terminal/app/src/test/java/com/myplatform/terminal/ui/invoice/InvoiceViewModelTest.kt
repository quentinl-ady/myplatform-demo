package com.myplatform.terminal.ui.invoice

import com.myplatform.terminal.data.ApiException
import com.myplatform.terminal.data.DeviceInfo
import com.myplatform.terminal.data.Invoice
import com.myplatform.terminal.data.Refund
import com.myplatform.terminal.data.TerminalResult
import com.myplatform.terminal.data.TerminalSession
import com.myplatform.terminal.model.Operation
import com.myplatform.terminal.model.ResultKind
import com.myplatform.terminal.testing.FakeRepository
import com.myplatform.terminal.testing.FakeSettings
import com.myplatform.terminal.testing.MainDispatcherRule
import com.myplatform.terminal.testing.TERMINAL_ID
import com.myplatform.terminal.testing.openInvoice
import com.myplatform.terminal.testing.paidInvoice
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class InvoiceViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeRepository()
    private var deviceName: String? = TERMINAL_ID
    private val session = TerminalSession(FakeSettings(), DeviceInfo { deviceName })

    @Test
    fun loadsTheInvoice() {
        val viewModel = open(openInvoice(1))
        assertEquals("INV-1", viewModel.state.value.invoice?.number)
        assertFalse(viewModel.state.value.loading)
        assertEquals(OperationState.Idle, viewModel.operation)
    }

    @Test
    fun loadsNothingWithoutATerminalId() {
        deviceName = null
        val viewModel = InvoiceViewModel(repository, session, 1, clock = { 1_000L })
        assertEquals("The terminal ID is missing. Set it in Settings.", viewModel.state.value.error)
        assertEquals(emptyList<String>(), repository.calls)
    }

    @Test
    fun collectsThePaymentAtTheTerminal() {
        val viewModel = open(openInvoice(1))
        viewModel.collect()
        assertEquals(OperationState.Waiting(Operation.PAYMENT, 12_000, 1_000L), viewModel.operation)
        // A second tap while the terminal waits for the card does nothing.
        viewModel.collect()
        assertEquals(listOf("invoice 1", "pay 1"), repository.calls)

        repository.paymentAnswer.complete(
            TerminalResult(
                "APPROVED", cardBrand = "visa", maskedPan = "411111******1111", pspReference = "PSP-1",
                invoice = paidInvoice(1),
            ),
        )
        val done = viewModel.operation as OperationState.Done
        assertEquals(ResultKind.SUCCESS, done.view.kind)
        assertEquals("INV-1 is paid: €120.00.", done.view.message)
        assertEquals("Visa •••• 1111", done.view.card)
        assertFalse(done.stale)
        assertEquals("PAID", viewModel.state.value.invoice?.status)

        viewModel.closeResult()
        assertEquals(OperationState.Idle, viewModel.operation)
        assertEquals(listOf("invoice 1", "pay 1"), repository.calls)
    }

    @Test
    fun aDeclinedPaymentCanBeTriedAgain() {
        val viewModel = open(openInvoice(1))
        viewModel.collect()
        repository.paymentAnswer.complete(
            TerminalResult("DECLINED", message = "Declined: Not enough balance.", invoice = openInvoice(1)),
        )
        val done = viewModel.operation as OperationState.Done
        assertEquals(ResultKind.FAILURE, done.view.kind)
        assertTrue(done.view.retry)

        repository.paymentAnswer = CompletableDeferred()
        viewModel.tryAgain()
        assertTrue(viewModel.operation is OperationState.Waiting)
        assertEquals(2, repository.calls.count { it == "pay 1" })
    }

    @Test
    fun aLostAnswerIsNotTriedAgainAndReloadsTheInvoice() {
        val viewModel = open(openInvoice(1))
        viewModel.collect()
        repository.paymentAnswer.completeExceptionally(
            ApiException(ApiException.Kind.TIMEOUT, "The server didn't answer in time."),
        )
        val done = viewModel.operation as OperationState.Done
        assertEquals(ResultKind.UNKNOWN, done.view.kind)
        assertTrue(done.stale)

        // The customer may have paid: only the invoice tells.
        viewModel.tryAgain()
        assertSame(done, viewModel.operation)
        assertEquals(1, repository.calls.count { it == "pay 1" })

        repository.invoices = listOf(paidInvoice(1))
        viewModel.closeResult()
        assertEquals(OperationState.Idle, viewModel.operation)
        assertEquals("PAID", viewModel.state.value.invoice?.status)
        assertEquals(2, repository.calls.count { it == "invoice 1" })
    }

    @Test
    fun ignoresAPaymentTheInvoiceDoesNotAllow() {
        val viewModel = open(openInvoice(1).copy(terminalPayable = false))
        viewModel.collect()
        assertEquals(OperationState.Idle, viewModel.operation)
        assertFalse("pay 1" in repository.calls)
    }

    @Test
    fun refundsWhatIsLeftOnceConfirmed() {
        val invoice = paidInvoice(2).copy(refundedAmount = 2_000)
        val viewModel = open(invoice)
        viewModel.askRefund()
        assertEquals(OperationState.ConfirmRefund, viewModel.operation)
        viewModel.dismissRefund()
        assertEquals(OperationState.Idle, viewModel.operation)
        assertFalse("refund 2" in repository.calls)

        viewModel.askRefund()
        viewModel.confirmRefund()
        assertEquals(OperationState.Waiting(Operation.REFUND, 10_000, 1_000L), viewModel.operation)

        val requested = invoice.copy(refundable = false, refund = Refund(status = "REQUESTED", terminalId = TERMINAL_ID))
        repository.refundAnswer.complete(TerminalResult("REQUESTED", pspReference = "REF-1", invoice = requested))
        val done = viewModel.operation as OperationState.Done
        assertEquals("Refund requested", done.view.title)
        assertEquals("REQUESTED", viewModel.state.value.invoice?.refund?.status)
    }

    @Test
    fun aDeclinedRefundAsksForConfirmationAgain() {
        val viewModel = open(paidInvoice(2))
        viewModel.askRefund()
        viewModel.confirmRefund()
        repository.refundAnswer.complete(
            TerminalResult("DECLINED", message = "The refund was refused: Card expired.", invoice = paidInvoice(2)),
        )
        viewModel.tryAgain()
        assertEquals(OperationState.ConfirmRefund, viewModel.operation)
        assertEquals(1, repository.calls.count { it == "refund 2" })
    }

    private fun open(invoice: Invoice): InvoiceViewModel {
        repository.invoices = listOf(invoice)
        return InvoiceViewModel(repository, session, invoice.id, clock = { 1_000L })
    }

    private val InvoiceViewModel.operation: OperationState get() = state.value.operation
}
