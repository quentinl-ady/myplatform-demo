package com.myplatform.terminal.web.page

import java.net.URI
import java.net.URLEncoder

/** The terminal page of the web app, and the links it opens. */
object TerminalPage {
    /** The page opens the settings of the app with this link. */
    const val SETTINGS_LINK = "myplatform-terminal://settings"

    /** "https://host/base" for an http or https URL, without its query, fragment and trailing slash; else null. */
    fun normalizeBaseUrl(value: String): String? {
        val uri = parse(value) ?: return null
        val scheme = uri.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") || uri.host.isNullOrEmpty()) return null
        return "$scheme://${uri.rawAuthority}${uri.rawPath.orEmpty().trimEnd('/')}"
    }

    /**
     * The terminal page of the web app at [webAppUrl]. Without [terminalId], the page asks for one. [backendUrl], when
     * set, replaces the backend of the web app. app=android tells the page that the settings of the app hold both.
     */
    fun url(webAppUrl: String, terminalId: String?, backendUrl: String?): String {
        val params = buildList {
            terminalId?.trim()?.takeIf { it.isNotEmpty() }?.let { add("terminalId" to it) }
            backendUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { add("api" to it) }
            add("app" to "android")
        }
        val query = params.joinToString("&") { (name, value) -> "$name=${URLEncoder.encode(value, "UTF-8")}" }
        return "${webAppUrl.trim().trimEnd('/')}/terminal?$query"
    }

    fun isSettingsLink(url: String): Boolean {
        val uri = parse(url) ?: return false
        return uri.scheme.equals("myplatform-terminal", ignoreCase = true) && uri.host.equals("settings", ignoreCase = true)
    }

    /** True for the pages of the web app at [webAppUrl]: the app shows no other site. */
    fun isInWebApp(webAppUrl: String, url: String): Boolean {
        val uri = parse(url) ?: return false
        val scheme = uri.scheme?.lowercase()
        val host = parse(webAppUrl)?.host ?: return false
        return (scheme == "http" || scheme == "https") && host.equals(uri.host, ignoreCase = true)
    }

    /** A page loaded over https may only call a backend over http when the WebView allows mixed content. */
    fun needsMixedContent(webAppUrl: String, backendUrl: String?): Boolean =
        webAppUrl.trim().startsWith("https:", ignoreCase = true) &&
            backendUrl?.trim()?.startsWith("http:", ignoreCase = true) == true

    private fun parse(value: String): URI? = runCatching { URI(value.trim()) }.getOrNull()
}
