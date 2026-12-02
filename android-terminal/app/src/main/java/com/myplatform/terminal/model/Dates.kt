package com.myplatform.terminal.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object Dates {
    private val DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK)
    private val DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.UK)

    /** A timestamp of the backend. Without a zone, it's UTC: the clock of the hosted backend. */
    fun instant(value: String?): Instant? {
        val text = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return runCatching { Instant.parse(text) }.getOrNull()
            ?: runCatching { LocalDateTime.parse(text).toInstant(ZoneOffset.UTC) }.getOrNull()
    }

    /** A date of the backend, e.g. "2026-11-30". */
    fun date(value: String?): LocalDate? {
        val text = value?.trim()?.takeIf { it.length >= 10 } ?: return null
        return runCatching { LocalDate.parse(text.substring(0, 10)) }.getOrNull()
    }

    /** "30 Nov 2026" */
    fun formatDate(date: LocalDate): String = DATE.format(date)

    /** "30 Nov 2026" for a date or a timestamp, empty when it's missing. */
    fun formatDate(value: String?, zone: ZoneId = ZoneId.systemDefault()): String {
        if (value != null && value.trim().length == 10) return date(value)?.let(::formatDate).orEmpty()
        return instant(value)?.let { DATE.format(it.atZone(zone)) } ?: date(value)?.let(::formatDate).orEmpty()
    }

    /** "30 Nov 2026, 14:05", empty when it's missing. */
    fun formatDateTime(value: String?, zone: ZoneId = ZoneId.systemDefault()): String =
        instant(value)?.let { DATE_TIME.format(it.atZone(zone)) }.orEmpty()
}
