package com.myplatform.terminal.data

import com.myplatform.terminal.testing.TERMINAL_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    @Test
    fun readsAnInvoiceOfTheBackend() {
        val invoice = TerminalJson.decodeFromString(Invoice.serializer(), INVOICE)
        assertEquals(42L, invoice.id)
        assertEquals("INV-2026-0042", invoice.number)
        assertEquals("PAID", invoice.status)
        assertEquals("Acme Ltd", invoice.customer.displayName)
        assertEquals("jane@acme.test", invoice.customer.email)
        assertEquals("2026-11-30", invoice.dueDate)
        assertEquals(12_000L, invoice.total)
        assertEquals(0L, invoice.amountDue)
        assertEquals(20.0, invoice.lines.single().vatRate, 0.0)
        assertEquals("completed", invoice.paymentLink?.status)
        assertEquals("2026-11-12T13:05:00.123456Z", invoice.paidAt)
        assertEquals(TERMINAL_ID, invoice.terminalId)
        assertFalse(invoice.terminalPayable)
        assertTrue(invoice.refundable)
        assertEquals("FAILED", invoice.refund?.status)
        assertEquals("Card expired", invoice.refund?.failureReason)
        assertNull(invoice.refund?.refundedAt)
    }

    @Test
    fun toleratesNullsAndMissingFields() {
        val invoice = TerminalJson.decodeFromString(
            Invoice.serializer(),
            """{"id":7,"number":"INV-7","status":"SENT","lines":null,"refundedAmount":null,"customer":{"displayName":null}}""",
        )
        assertEquals(emptyList<InvoiceLine>(), invoice.lines)
        assertEquals(0L, invoice.refundedAmount)
        assertEquals("", invoice.customer.displayName)
        assertFalse(invoice.terminalPayable)
        assertNull(invoice.refund)
    }

    @Test
    fun readsTheAnswerOfATerminal() {
        val result = TerminalJson.decodeFromString(
            TerminalResult.serializer(),
            """{"outcome":"DECLINED","message":"Declined: Not enough balance.","cardBrand":"mc",
               "maskedPan":"541333******9999","pspReference":null,"invoice":null}""",
        )
        assertEquals("DECLINED", result.outcome)
        assertEquals("Declined: Not enough balance.", result.message)
        assertEquals("541333******9999", result.maskedPan)
        assertNull(result.pspReference)
        assertNull(result.invoice)
    }

    @Test
    fun readsTheContextOfATerminal() {
        val context = TerminalJson.decodeFromString(
            TerminalContext.serializer(),
            """{"terminalId":"$TERMINAL_ID","model":"S1F2","storeId":"ST3224Z223225K5H6T4N2MJ8Q","storeReference":"Paris 1",
               "storeCity":"Paris","userId":"42","companyName":"Acme Bakery","currency":"EUR"}""",
        )
        assertEquals(TERMINAL_ID, context.terminalId)
        assertEquals("Acme Bakery", context.companyName)
        assertEquals("EUR", context.currency)
    }

    private companion object {
        // As the backend sends it, with fields the app doesn't use.
        val INVOICE = """
            {
              "id": 42, "number": "INV-2026-0042", "status": "PAID", "daysOverdue": null,
              "customer": {"id": 7, "displayName": "Acme Ltd", "name": "Jane Doe", "company": "Acme Ltd",
                           "email": "jane@acme.test", "country": "FR", "vatNumber": "FR123", "city": "Paris"},
              "issueDate": "2026-11-01", "dueDate": "2026-11-30", "currency": "EUR",
              "subtotal": 10000, "taxTotal": 2000, "total": 12000, "amountDue": 0,
              "lines": [{"description": "Consulting", "quantity": 2, "unitPrice": 5000, "vatRate": 20.00,
                         "netAmount": 10000, "taxAmount": 2000, "grossAmount": 12000}],
              "vat": [{"rate": 20.00, "base": 10000, "tax": 2000}],
              "notes": null,
              "paymentLink": {"id": "PL123", "url": "https://pay.test/PL123", "status": "completed",
                              "expiresAt": "2026-12-01T10:00:00Z", "checkedAt": null},
              "pspReference": "PSP0001", "paymentMethod": "visa", "paymentMethodName": "Visa",
              "paidAt": "2026-11-12T13:05:00.123456Z", "events": [], "editable": false,
              "terminalId": "$TERMINAL_ID", "terminalPayable": false, "refundable": true, "refundedAmount": 0,
              "refund": {"status": "FAILED", "requestedAt": "2026-11-13T09:00:00Z", "refundedAt": null,
                         "failureReason": "Card expired", "terminalId": "$TERMINAL_ID", "pspReference": null}
            }
        """.trimIndent()
    }
}
