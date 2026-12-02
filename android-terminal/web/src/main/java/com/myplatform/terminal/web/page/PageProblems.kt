package com.myplatform.terminal.web.page

import android.webkit.WebViewClient

/** Why the page didn't open, for people. */
data class PageProblem(
    val title: String,
    val message: String,
    /** What the app tried to open, e.g. "Page https://…". */
    val details: String? = null,
    /** The WebView of the terminal is older than the page supports: the page may open anyway. */
    val oldWebView: Boolean = false,
)

object PageProblems {
    private const val TITLE = "Couldn't open the invoices"
    private const val CANT_SHOW = "This terminal can't show the invoices"

    /** @param code a WebViewClient.ERROR_* code */
    fun loadError(code: Int, description: String?, online: Boolean, url: String): PageProblem {
        val message = if (!online) {
            "The terminal is offline. Check its network connection."
        } else {
            when (code) {
                WebViewClient.ERROR_HOST_LOOKUP ->
                    "Can't find the server of the page. Check the web app URL in Settings."
                WebViewClient.ERROR_CONNECT, WebViewClient.ERROR_IO ->
                    "Can't reach the server of the page. Check the web app URL in Settings."
                WebViewClient.ERROR_TIMEOUT -> "The server of the page didn't answer in time. Try again."
                WebViewClient.ERROR_FAILED_SSL_HANDSHAKE -> SSL_MESSAGE
                WebViewClient.ERROR_BAD_URL, WebViewClient.ERROR_UNSUPPORTED_SCHEME ->
                    "The web app URL isn't valid. Check it in Settings."
                else -> description?.trim()?.takeIf { it.isNotEmpty() }
                    ?.let { "The page didn't load ($it). Try again." }
                    ?: "The page didn't load. Try again."
            }
        }
        return PageProblem(TITLE, message, details(url))
    }

    fun httpError(status: Int, url: String): PageProblem = PageProblem(
        TITLE,
        if (status >= 500) {
            "The server of the page has a problem (HTTP $status). Try again in a minute."
        } else {
            "The server of the page answered HTTP $status. Check the web app URL in Settings."
        },
        details(url),
    )

    fun sslError(url: String): PageProblem = PageProblem(TITLE, SSL_MESSAGE, details(url))

    /** The page loaded, but the terminal page didn't start in it. */
    fun notTerminalPage(url: String): PageProblem = PageProblem(
        TITLE,
        "The page didn't start, or it isn't the terminal page of the web app. Check the web app URL in Settings.",
        details(url),
    )

    fun crashed(url: String): PageProblem =
        PageProblem("The page stopped", "The page crashed or ran out of memory. Try again.", details(url))

    fun noWebView(): PageProblem =
        PageProblem(CANT_SHOW, "Its WebView is missing or doesn't start. Update the terminal software.")

    fun oldWebView(version: String, minimumMajor: Int): PageProblem = PageProblem(
        CANT_SHOW,
        "Its WebView is version $version, and the page needs version $minimumMajor or later. " +
            "Update the terminal software.",
        oldWebView = true,
    )

    private const val SSL_MESSAGE =
        "The certificate of the page's server isn't valid. Check the date and time of the terminal."

    private fun details(url: String) = "Page $url"
}
