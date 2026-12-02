package com.myplatform.terminal.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {

    @Test
    fun formatsWithTheDecimalsOfTheCurrency() {
        assertEquals("€1,234.56", Money.format(123_456, "EUR"))
        assertEquals("€0.00", Money.format(0, "eur"))
        assertEquals("£12.00", Money.format(1_200, "GBP"))
        assertEquals("¥1,234", Money.format(1_234, "JPY"))
    }

    @Test
    fun usesTheMinorUnitsOfThePaymentPlatform() {
        assertEquals(2, Money.exponent("EUR"))
        assertEquals(0, Money.exponent("JPY"))
        // ISO 4217 gives it 2 decimals.
        assertEquals(0, Money.exponent("IDR"))
        assertEquals(3, Money.exponent("KWD"))
        assertEquals(2, Money.exponent(null))
    }

    @Test
    fun namesAnUnknownCurrencyAfterTheAmount() {
        assertEquals("1,234.56 ABC", Money.format(123_456, "ABC"))
        assertEquals("12.00", Money.format(1_200, null))
    }
}
