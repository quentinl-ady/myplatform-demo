package com.myplatform.terminal.web.data

import com.myplatform.terminal.web.testing.TERMINAL_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalIdentityTest {

    @Test
    fun recognizesTheIdsOfTerminals() {
        listOf(TERMINAL_ID, "V400m-346123456", "P400Plus-275008565", " AMS1-000168223606144 ").forEach {
            assertTrue(it, TerminalIdentity.looksLikeTerminalId(it))
        }
        listOf("sdk_gphone64_arm64", "Pixel 7", "S1F2-1234", "S1F2 000158213200001", "").forEach {
            assertFalse(it, TerminalIdentity.looksLikeTerminalId(it))
        }
    }

    @Test
    fun theIdSetInSettingsWins() {
        assertEquals("V400m-346123456", TerminalIdentity.resolve(" V400m-346123456 ", TERMINAL_ID))
        assertEquals(TERMINAL_ID, TerminalIdentity.resolve("", " $TERMINAL_ID "))
        assertNull(TerminalIdentity.resolve(null, "sdk_gphone64_arm64"))
        assertNull(TerminalIdentity.resolve("  ", null))
    }
}
