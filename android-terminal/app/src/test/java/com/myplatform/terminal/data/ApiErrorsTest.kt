package com.myplatform.terminal.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ApiErrorsTest {

    @Test
    fun aRefusedRequestGivesTheReasonOfTheBackend() {
        val error = ApiErrors.fromHttp(409, """{"error":"A refund of this invoice is waiting for confirmation."}""")
        assertEquals(ApiException.Kind.REJECTED, error.kind)
        assertEquals(409, error.status)
        assertEquals("A refund of this invoice is waiting for confirmation.", error.message)
        assertEquals("Invoice not found", ApiErrors.fromHttp(404, """{"message":"Invoice not found"}""").message)
    }

    @Test
    fun theReasonsOfTheServerItselfGiveAMessageForPeople() {
        val springError =
            """{"timestamp":"2026-11-16T10:00:00.000+00:00","status":400,"error":"Bad Request","path":"/api/x"}"""
        assertEquals("The server refused the request.", ApiErrors.fromHttp(400, springError).message)
        assertEquals("Not found.", ApiErrors.fromHttp(404, null).message)
        assertEquals("This can't be done right now. Refresh and try again.", ApiErrors.fromHttp(409, "").message)

        val failure = ApiErrors.fromHttp(500, """{"error":"Internal server error"}""")
        assertEquals(ApiException.Kind.SERVER, failure.kind)
        assertEquals("Something went wrong on the server.", failure.message)
        assertEquals(
            "The server isn't available right now. Try again in a minute.",
            ApiErrors.fromHttp(503, "<html><body>Service Unavailable</body></html>").message,
        )
    }

    @Test
    fun aRequestThatDidNotLeaveIsUnreachable() {
        val online = ApiErrors.fromIo(UnknownHostException("myplatform-demo.onrender.com"), online = true)
        assertEquals(ApiException.Kind.UNREACHABLE, online.kind)
        assertEquals("Can't reach the server. Check the backend URL in Settings.", online.message)
        assertEquals(
            "The terminal is offline. Check its network connection.",
            ApiErrors.fromIo(ConnectException("Failed to connect"), online = false).message,
        )
        val connectTimeout = SocketTimeoutException(
            "failed to connect to /10.0.2.2 (port 8080) from /10.0.2.16 (port 41234) after 20000ms",
        )
        assertEquals(ApiException.Kind.UNREACHABLE, ApiErrors.fromIo(connectTimeout, online = true).kind)
    }

    @Test
    fun aRequestThatLeftMayHaveBeenProcessed() {
        assertEquals(ApiException.Kind.TIMEOUT, ApiErrors.fromIo(SocketTimeoutException("timeout"), online = true).kind)
        assertEquals(ApiException.Kind.TIMEOUT, ApiErrors.fromIo(InterruptedIOException("timeout"), online = true).kind)
        val lost = ApiErrors.fromIo(IOException("unexpected end of stream"), online = true)
        assertEquals(ApiException.Kind.CONNECTION_LOST, lost.kind)
        assertEquals("The connection to the server was lost.", lost.message)
    }
}
