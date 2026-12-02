package com.myplatform.terminal.testing

import com.myplatform.terminal.data.ApiException
import com.myplatform.terminal.data.AppSettings
import com.myplatform.terminal.data.Customer
import com.myplatform.terminal.data.Invoice
import com.myplatform.terminal.data.InvoiceRepository
import com.myplatform.terminal.data.TerminalContext
import com.myplatform.terminal.data.TerminalResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

const val TERMINAL_ID = "S1F2-000158213200001"

class FakeSettings(
    override val defaultBackendUrl: String = "https://backend.test",
    override var backendUrl: String = defaultBackendUrl,
    override var terminalIdOverride: String = "",
) : AppSettings

/** Answers like the backend. The payments and refunds wait until the test completes their answer. */
class FakeRepository : InvoiceRepository {
    var context = TerminalContext(
        terminalId = TERMINAL_ID, storeReference = "Paris 1", companyName = "Acme Bakery", currency = "EUR",
    )
    var invoices: List<Invoice> = emptyList()

    /** Thrown by the reads while it's set. */
    var failure: ApiException? = null
    var paymentAnswer = CompletableDeferred<TerminalResult>()
    var refundAnswer = CompletableDeferred<TerminalResult>()
    val calls = mutableListOf<String>()

    override suspend fun context(terminalId: String): TerminalContext {
        calls += "context $terminalId"
        failure?.let { throw it }
        return context
    }

    override suspend fun invoices(terminalId: String): List<Invoice> {
        calls += "invoices $terminalId"
        failure?.let { throw it }
        return invoices
    }

    override suspend fun invoice(terminalId: String, invoiceId: Long): Invoice {
        calls += "invoice $invoiceId"
        failure?.let { throw it }
        return invoices.first { it.id == invoiceId }
    }

    override suspend fun pay(terminalId: String, invoiceId: Long): TerminalResult {
        calls += "pay $invoiceId"
        return paymentAnswer.await()
    }

    override suspend fun refund(terminalId: String, invoiceId: Long): TerminalResult {
        calls += "refund $invoiceId"
        return refundAnswer.await()
    }
}

/** Sent, due on 30 Nov 2026, and payable at a terminal. */
fun openInvoice(id: Long = 1, total: Long = 12_000) = Invoice(
    id = id, number = "INV-$id", status = "SENT", customer = Customer(displayName = "Acme Ltd"),
    dueDate = "2026-11-30", currency = "EUR", total = total, amountDue = total, terminalPayable = true,
)

/** Paid with Visa at the terminal, and refundable. */
fun paidInvoice(id: Long = 2, total: Long = 12_000) = Invoice(
    id = id, number = "INV-$id", status = "PAID", customer = Customer(displayName = "Globex"), currency = "EUR",
    total = total, amountDue = 0, pspReference = "PSP-$id", paymentMethodName = "Visa", terminalId = TERMINAL_ID,
    refundable = true,
)

/** Runs the coroutines of the ViewModels at once, on the thread of the test. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)

    override fun finished(description: Description) = Dispatchers.resetMain()
}
