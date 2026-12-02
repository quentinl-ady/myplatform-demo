package com.myplatform.terminal.web.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebViewVersionTest {

    @Test
    fun readsTheMajorVersion() {
        assertEquals(101, WebViewVersion.major("101.0.4951.61"))
        assertEquals(91, WebViewVersion.major(" 91.0.4472.88 "))
        assertEquals(130, WebViewVersion.major("130"))
        assertNull(WebViewVersion.major(null))
        assertNull(WebViewVersion.major("beta"))
    }

    @Test
    fun theWebViewsOfSupportedTerminalSoftwareRunThePage() {
        // Android 13 terminals, then Android 9 and 10 terminals from 1.114 on.
        assertTrue(WebViewVersion.isSupported("101.0.4951.61"))
        assertTrue(WebViewVersion.isSupported("130.0.6723.86"))
        // Android 9 and 10 terminals with terminal software 1.109 to 1.113.
        assertFalse(WebViewVersion.isSupported("91.0.4472.88"))
        assertFalse(WebViewVersion.isSupported("74.0.3729.186"))
        assertTrue(WebViewVersion.isSupported(null))
        assertTrue(WebViewVersion.isSupported("unknown"))
    }
}
