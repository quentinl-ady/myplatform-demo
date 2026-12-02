package com.myplatform.terminal.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** The invoices of the business the terminal works for. Failures are [ApiException]s. */
interface InvoiceRepository {
    suspend fun context(terminalId: String): TerminalContext

    /** The invoices to collect and the paid ones, the latest first. */
    suspend fun invoices(terminalId: String): List<Invoice>

    suspend fun invoice(terminalId: String, invoiceId: Long): Invoice

    /** Collects the payment of the invoice on the terminal: answers once the customer has paid, within 3 minutes. */
    suspend fun pay(terminalId: String, invoiceId: Long): TerminalResult

    /** Refunds what the refunds of the payment haven't given back yet. The refund is confirmed later. */
    suspend fun refund(terminalId: String, invoiceId: Long): TerminalResult
}

class RemoteInvoiceRepository(
    private val factory: TerminalApiFactory,
    private val settings: AppSettings,
    private val network: NetworkMonitor,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : InvoiceRepository {

    override suspend fun context(terminalId: String): TerminalContext = call { standard.context(terminalId) }

    override suspend fun invoices(terminalId: String): List<Invoice> = call { standard.invoices(terminalId) }

    override suspend fun invoice(terminalId: String, invoiceId: Long): Invoice =
        call { standard.invoice(terminalId, invoiceId) }

    override suspend fun pay(terminalId: String, invoiceId: Long): TerminalResult =
        call { operations.pay(terminalId, invoiceId) }

    override suspend fun refund(terminalId: String, invoiceId: Long): TerminalResult =
        call { operations.refund(terminalId, invoiceId) }

    private suspend fun <T> call(request: suspend TerminalApiFactory.Apis.() -> T): T = withContext(io) {
        val apis = try {
            factory.apis(settings.backendUrl)
        } catch (e: IllegalArgumentException) {
            throw ApiException(ApiException.Kind.UNREACHABLE, "The backend URL in Settings isn't valid.", cause = e)
        }
        try {
            apis.request()
        } catch (e: HttpException) {
            // Reading the body can fail too: the status alone still gives a message.
            val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
            throw ApiErrors.fromHttp(e.code(), body)
        } catch (e: IOException) {
            throw ApiErrors.fromIo(e, network.isOnline())
        } catch (e: SerializationException) {
            throw ApiException(ApiException.Kind.SERVER, "The server sent an answer the app doesn't understand.", cause = e)
        }
    }
}
