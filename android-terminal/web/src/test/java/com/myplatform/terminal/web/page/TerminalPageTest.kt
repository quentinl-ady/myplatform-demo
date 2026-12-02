package com.myplatform.terminal.web.page

import com.myplatform.terminal.web.testing.TERMINAL_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalPageTest {

    @Test
    fun opensTheTerminalPageOfTheWebApp() {
        assertEquals(
            "https://myplatform-demo.vercel.app/terminal?terminalId=S1F2-000158213200001&app=android",
            TerminalPage.url("https://myplatform-demo.vercel.app/", TERMINAL_ID, ""),
        )
        assertEquals(
            "http://10.0.2.2:4200/base/terminal?terminalId=S1F2-000158213200001" +
                "&api=http%3A%2F%2F10.0.2.2%3A8080&app=android",
            TerminalPage.url("http://10.0.2.2:4200/base", " $TERMINAL_ID ", " http://10.0.2.2:8080 "),
        )
    }

    @Test
    fun withoutAnIdThePageAsksForOne() {
        assertEquals("https://web.test/terminal?app=android", TerminalPage.url("https://web.test", null, null))
        assertEquals("https://web.test/terminal?app=android", TerminalPage.url("https://web.test", " ", " "))
    }

    @Test
    fun keepsTheBaseOfHttpUrls() {
        assertEquals("https://web.test", TerminalPage.normalizeBaseUrl(" https://web.test/ "))
        assertEquals("https://web.test", TerminalPage.normalizeBaseUrl("HTTPS://web.test"))
        assertEquals(
            "http://192.168.1.20:4200/app",
            TerminalPage.normalizeBaseUrl("http://192.168.1.20:4200/app/?terminalId=x#top"),
        )
        listOf("", "web.test", "ftp://web.test", "https://", "https://web test", TerminalPage.SETTINGS_LINK).forEach {
            assertNull(it, TerminalPage.normalizeBaseUrl(it))
        }
    }

    @Test
    fun recognizesTheLinkToTheSettings() {
        assertTrue(TerminalPage.isSettingsLink(TerminalPage.SETTINGS_LINK))
        assertTrue(TerminalPage.isSettingsLink("MyPlatform-Terminal://Settings"))
        assertFalse(TerminalPage.isSettingsLink("myplatform-terminal://other"))
        assertFalse(TerminalPage.isSettingsLink("https://web.test/settings"))
        assertFalse(TerminalPage.isSettingsLink("not a link"))
    }

    @Test
    fun staysInTheWebApp() {
        val webApp = "https://myplatform-demo.vercel.app"
        assertTrue(TerminalPage.isInWebApp(webApp, "https://myplatform-demo.vercel.app/terminal/invoices/12?app=android"))
        assertTrue(TerminalPage.isInWebApp(webApp, "http://MyPlatform-Demo.vercel.app/terminal"))
        assertFalse(TerminalPage.isInWebApp(webApp, "https://example.com/"))
        assertFalse(TerminalPage.isInWebApp(webApp, "intent://scan/#Intent;end"))
        assertFalse(TerminalPage.isInWebApp(webApp, "tel:+33100000000"))
        assertFalse(TerminalPage.isInWebApp("not a url", "https://example.com/"))
    }

    @Test
    fun allowsAnHttpBackendUnderAnHttpsPage() {
        assertTrue(TerminalPage.needsMixedContent("https://web.test", "http://192.168.1.20:8080"))
        assertFalse(TerminalPage.needsMixedContent("https://web.test", "https://backend.test"))
        assertFalse(TerminalPage.needsMixedContent("https://web.test", ""))
        assertFalse(TerminalPage.needsMixedContent("http://10.0.2.2:4200", "http://10.0.2.2:8080"))
    }
}
