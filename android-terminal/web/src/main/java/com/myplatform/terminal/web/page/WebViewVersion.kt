package com.myplatform.terminal.web.page

/** The WebView shows the page with the Chrome it's based on: its version is Chrome's, e.g. "101.0.4951.61". */
object WebViewVersion {
    /**
     * The oldest Chrome the web app is built for, in its .browserslistrc: the WebView of Android 13 terminals. Older
     * WebViews may not run the page at all.
     */
    const val MINIMUM_MAJOR = 101

    /** 101 for "101.0.4951.61"; null when it can't be read. */
    fun major(versionName: String?): Int? = versionName?.trim()?.substringBefore('.')?.toIntOrNull()

    /** A version that can't be read gets the benefit of the doubt. */
    fun isSupported(versionName: String?): Boolean = (major(versionName) ?: MINIMUM_MAJOR) >= MINIMUM_MAJOR
}
