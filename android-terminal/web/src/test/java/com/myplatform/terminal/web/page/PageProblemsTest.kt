package com.myplatform.terminal.web.page

import android.webkit.WebViewClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageProblemsTest {
    private val url = "https://web.test/terminal?app=android"

    @Test
    fun anOfflineTerminalIsToldSo() {
        val problem = PageProblems.loadError(WebViewClient.ERROR_HOST_LOOKUP, "net::ERR_NAME_NOT_RESOLVED", false, url)
        assertEquals("Couldn't open the invoices", problem.title)
        assertEquals("The terminal is offline. Check its network connection.", problem.message)
        assertEquals("Page $url", problem.details)
        assertFalse(problem.oldWebView)
    }

    @Test
    fun saysWhatToCheck() {
        fun message(code: Int, description: String? = null) =
            PageProblems.loadError(code, description, online = true, url = url).message

        assertTrue(message(WebViewClient.ERROR_HOST_LOOKUP).contains("Check the web app URL in Settings"))
        assertTrue(message(WebViewClient.ERROR_CONNECT).contains("Can't reach the server of the page"))
        assertTrue(message(WebViewClient.ERROR_TIMEOUT).contains("didn't answer in time"))
        assertTrue(message(WebViewClient.ERROR_FAILED_SSL_HANDSHAKE).contains("date and time"))
        assertTrue(PageProblems.sslError(url).message.contains("date and time"))
        assertEquals(
            "The page didn't load (net::ERR_CONNECTION_RESET). Try again.",
            message(WebViewClient.ERROR_UNKNOWN, " net::ERR_CONNECTION_RESET "),
        )
        assertEquals("The page didn't load. Try again.", message(WebViewClient.ERROR_UNKNOWN))
    }

    @Test
    fun httpErrorsSayWhoseFaultItIs() {
        assertEquals(
            "The server of the page answered HTTP 404. Check the web app URL in Settings.",
            PageProblems.httpError(404, url).message,
        )
        assertEquals(
            "The server of the page has a problem (HTTP 503). Try again in a minute.",
            PageProblems.httpError(503, url).message,
        )
    }

    @Test
    fun anotherPageLeadsToTheSettings() {
        val problem = PageProblems.notTerminalPage(url)
        assertEquals("Couldn't open the invoices", problem.title)
        assertEquals(
            "The page didn't start, or it isn't the terminal page of the web app. Check the web app URL in Settings.",
            problem.message,
        )
        assertEquals("Page $url", problem.details)
        assertFalse(problem.oldWebView)
    }

    @Test
    fun anOldWebViewCanBeOpenedAnyway() {
        val problem = PageProblems.oldWebView("91.0.4472.88", 101)
        assertTrue(problem.oldWebView)
        assertEquals(
            "Its WebView is version 91.0.4472.88, and the page needs version 101 or later. Update the terminal software.",
            problem.message,
        )
    }
}
