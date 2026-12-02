package com.myplatform.terminal.model

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object Money {
    // The minor units of Adyen, which differ from ISO 4217 for a few currencies such as IDR and CVE.
    private val ZERO_DECIMALS = setOf(
        "CVE", "DJF", "GNF", "IDR", "JPY", "KMF", "KRW", "PYG", "RWF", "UGX", "VND", "VUV", "XAF", "XOF", "XPF",
    )
    private val THREE_DECIMALS = setOf("BHD", "IQD", "JOD", "KWD", "LYD", "OMR", "TND")

    fun exponent(currency: String?): Int {
        val code = currency?.trim()?.uppercase().orEmpty()
        return when (code) {
            in ZERO_DECIMALS -> 0
            in THREE_DECIMALS -> 3
            else -> 2
        }
    }

    /** "€1,234.56" for 123456 in EUR. */
    fun format(minorUnits: Long, currency: String?, locale: Locale = Locale.US): String {
        val code = currency?.trim()?.uppercase().orEmpty()
        val digits = exponent(code)
        val known = runCatching { Currency.getInstance(code) }.getOrNull()
        val format = if (known != null) {
            NumberFormat.getCurrencyInstance(locale).apply { this.currency = known }
        } else {
            NumberFormat.getNumberInstance(locale)
        }
        format.minimumFractionDigits = digits
        format.maximumFractionDigits = digits
        val text = format.format(BigDecimal.valueOf(minorUnits, digits))
        return if (known == null && code.isNotEmpty()) "$text $code" else text
    }
}
