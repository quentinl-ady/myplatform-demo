package com.myplatform.terminal.data

import com.myplatform.terminal.testing.FakeServer
import com.myplatform.terminal.testing.FakeSettings
import com.myplatform.terminal.testing.TERMINAL_ID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** Calls a local HTTP server, through Retrofit and OkHttp. */
class RemoteInvoiceRepositoryTest {
    private val server = FakeServer()
    private val settings = FakeSettings(defaultBackendUrl = server.url)
    private var online = true
    private val repository = RemoteInvoiceRepository(TerminalApiFactory(), settings, NetworkMonitor { online })

    @After
    fun stop() = server.close()

    @Test
    fun postsThePaymentAndReadsTheAnswer() = runBlocking<Unit> {
        server.respond(
            "POST", "/api/terminals/$TERMINAL_ID/invoices/42/payment", 200,
            """{"outcome":"APPROVED","message":null,"cardBrand":"visa","maskedPan":"411111******1111",
               "pspReference":"PSP-42","invoice":{"id":42,"number":"INV-42","status":"PAID","currency":"EUR",
               "total":12000,"amountDue":0,"terminalId":"$TERMINAL_ID"}}""",
        )
        val result = repository.pay(TERMINAL_ID, 42)
        assertEquals("APPROVED", result.outcome)
        assertEquals("PSP-42", result.pspReference)
        assertEquals("PAID", result.invoice?.status)
        assertEquals(listOf("POST /api/terminals/$TERMINAL_ID/invoices/42/payment"), server.requests)
    }

    @Test
    fun readsTheInvoicesOfTheTerminal() = runBlocking<Unit> {
        server.respond(
            "GET", "/api/terminals/$TERMINAL_ID/invoices", 200,
            """[{"id":1,"number":"INV-1","status":"SENT"},{"id":2,"number":"INV-2","status":"PAID"}]""",
        )
        assertEquals(listOf(1L, 2L), repository.invoices(TERMINAL_ID).map { it.id })
    }

    @Test
    fun aRefusedRequestGivesTheReasonOfTheBackend() = runBlocking<Unit> {
        server.respond(
            "POST", "/api/terminals/$TERMINAL_ID/invoices/42/refund", 409,
            """{"error":"A refund of this invoice is waiting for confirmation."}""",
        )
        val error = failure { repository.refund(TERMINAL_ID, 42) }
        assertEquals(ApiException.Kind.REJECTED, error.kind)
        assertEquals(409, error.status)
        assertEquals("A refund of this invoice is waiting for confirmation.", error.message)
    }

    @Test
    fun anAnswerThatIsNotJsonIsAServerError() = runBlocking<Unit> {
        server.respond("GET", "/api/terminals/$TERMINAL_ID", 200, "<html>Waking up</html>")
        val error = failure { repository.context(TERMINAL_ID) }
        assertEquals(ApiException.Kind.SERVER, error.kind)
        assertEquals("The server sent an answer the app doesn't understand.", error.message)
    }

    @Test
    fun aStoppedServerIsUnreachable() = runBlocking<Unit> {
        server.close()
        val error = failure { repository.context(TERMINAL_ID) }
        assertEquals(ApiException.Kind.UNREACHABLE, error.kind)
        assertEquals("Can't reach the server. Check the backend URL in Settings.", error.message)

        online = false
        assertEquals(
            "The terminal is offline. Check its network connection.",
            failure { repository.context(TERMINAL_ID) }.message,
        )
    }

    @Test
    fun anInvalidUrlIsUnreachable() = runBlocking<Unit> {
        settings.backendUrl = "backend"
        val error = failure { repository.invoices(TERMINAL_ID) }
        assertEquals(ApiException.Kind.UNREACHABLE, error.kind)
        assertEquals("The backend URL in Settings isn't valid.", error.message)
    }

    private inline fun failure(call: () -> Unit): ApiException {
        try {
            call()
        } catch (e: ApiException) {
            return e
        }
        throw AssertionError("The call didn't fail")
    }
}
