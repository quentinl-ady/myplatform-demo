package com.myplatform.terminal.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class DatesTest {
    private val paris = ZoneId.of("Europe/Paris")

    @Test
    fun formatsTheDatesOfTheBackend() {
        assertEquals("30 Nov 2026", Dates.formatDate("2026-11-30"))
        assertEquals(LocalDate.of(2026, 11, 30), Dates.date("2026-11-30"))
        assertEquals("", Dates.formatDate(null))
        assertEquals("", Dates.formatDate("soon"))
    }

    @Test
    fun formatsTheTimestampsInTheZoneOfTheTerminal() {
        assertEquals("12 Nov 2026", Dates.formatDate("2026-11-12T23:30:00Z", ZoneOffset.UTC))
        assertEquals("13 Nov 2026", Dates.formatDate("2026-11-12T23:30:00Z", paris))
        assertEquals("12 Nov 2026, 14:05", Dates.formatDateTime("2026-11-12T13:05:00.123456Z", paris))
        // Without a zone, a timestamp is UTC.
        assertEquals("12 Nov 2026, 14:05", Dates.formatDateTime("2026-11-12T13:05:00", paris))
        assertEquals("", Dates.formatDateTime(null))
        assertEquals("", Dates.formatDateTime("2026-11-12"))
    }
}
