package com.myplatform.terminal.model

import com.myplatform.terminal.data.ApiException
import com.myplatform.terminal.data.TerminalResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultViewsTest {

    @Test
    fun anApprovedPayment() {
        val view = payment(TerminalResult("APPROVED", cardBrand = "mc", maskedPan = "541333******9999", pspReference = "PSP-1"))
        assertEquals(ResultKind.SUCCESS, view.kind)
        assertEquals("Payment approved", view.title)
        assertEquals("INV-1 is paid: €120.00.", view.message)
        assertEquals("Mastercard •••• 9999", view.card)
        assertEquals("PSP-1", view.pspReference)
        assertFalse(view.retry)
        assertNull(view.warning)
    }

    @Test
    fun anApprovedPaymentOfAnInvoicePaidMeanwhileWarns() {
        val warning = "The invoice was paid otherwise in the meantime, so the customer paid twice. Refund this payment."
        assertEquals(warning, payment(TerminalResult("APPROVED", message = warning)).warning)
    }

    @Test
    fun aPaymentThatTookNoMoneyCanBeTriedAgain() {
        val declined = payment(TerminalResult("DECLINED", message = "Declined: Not enough balance", cardBrand = "visa"))
        assertEquals(ResultKind.FAILURE, declined.kind)
        assertEquals("Declined: Not enough balance. No money was taken.", declined.message)
        assertEquals("Visa", declined.card)
        assertTrue(declined.retry)

        val cancelled = payment(TerminalResult("CANCELLED"))
        assertEquals(ResultKind.CANCELLED, cancelled.kind)
        assertEquals("No money was taken.", cancelled.message)
        assertTrue(cancelled.retry)

        val error = payment(
            TerminalResult("ERROR", message = "The terminal is busy with another transaction. Try again once it's done."),
        )
        assertEquals(
            "The terminal is busy with another transaction. Try again once it's done. Nothing was charged.",
            error.message,
        )
        assertTrue(error.retry)
    }

    @Test
    fun anUnknownPaymentCanNotBeTriedAgain() {
        val view = payment(
            TerminalResult("UNKNOWN", message = "The terminal didn't answer in time. Check its screen before trying again."),
        )
        assertEquals(ResultKind.UNKNOWN, view.kind)
        assertEquals("Status unknown", view.title)
        assertFalse(view.retry)
        assertFalse(payment(TerminalResult("SOMETHING_NEW")).retry)
    }

    @Test
    fun refunds() {
        val requested = refund(TerminalResult("REQUESTED", pspReference = "REF-1"))
        assertEquals(ResultKind.SUCCESS, requested.kind)
        assertEquals("Refund requested", requested.title)
        assertTrue(requested.message.startsWith("€120.00 goes back to the card"))
        assertEquals("REF-1", requested.pspReference)

        val declined = refund(TerminalResult("DECLINED"))
        assertEquals(ResultKind.FAILURE, declined.kind)
        assertEquals("The refund was refused. Nothing was refunded.", declined.message)
        assertTrue(declined.retry)
        assertTrue(refund(TerminalResult("ERROR")).retry)
        assertFalse(refund(TerminalResult("UNKNOWN")).retry)
    }

    @Test
    fun whenTheBackendDidNotAnswer() {
        val conflict = ResultViews.of(
            Operation.PAYMENT,
            ApiException(ApiException.Kind.REJECTED, "A payment of this invoice is in progress", 409),
        )
        assertEquals(ResultKind.ERROR, conflict.kind)
        assertEquals("Couldn't start the payment", conflict.title)
        assertEquals("A payment of this invoice is in progress.", conflict.message)
        assertTrue(conflict.retry)
        assertFalse(
            ResultViews.of(Operation.REFUND, ApiException(ApiException.Kind.REJECTED, "Invoice not found", 404)).retry,
        )

        val unreachable = ResultViews.of(
            Operation.REFUND,
            ApiException(ApiException.Kind.UNREACHABLE, "The terminal is offline. Check its network connection."),
        )
        assertEquals(ResultKind.ERROR, unreachable.kind)
        assertEquals(
            "The terminal is offline. Check its network connection. Nothing was refunded.",
            unreachable.message,
        )
        assertTrue(unreachable.retry)

        val timeout = ResultViews.of(
            Operation.PAYMENT, ApiException(ApiException.Kind.TIMEOUT, "The server didn't answer in time."),
        )
        assertEquals(ResultKind.UNKNOWN, timeout.kind)
        assertTrue(timeout.message.endsWith("if the customer paid, it turns to Paid on its own."))
        assertFalse(timeout.retry)
    }

    @Test
    fun namesTheCard() {
        assertEquals("Visa •••• 1111", ResultViews.cardText("visa", "411111******1111"))
        assertEquals("Card •••• 1111", ResultViews.cardText(null, "411111******1111"))
        assertEquals("Cartes Bancaires", ResultViews.cardText("cartebancaire", null))
        assertNull(ResultViews.cardText(null, null))
        assertEquals("Somebrand", ResultViews.brandLabel("somebrand"))
        assertEquals("Card", ResultViews.brandLabel(" "))
    }

    private fun payment(result: TerminalResult) = ResultViews.of(Operation.PAYMENT, result, "€120.00", "INV-1")

    private fun refund(result: TerminalResult) = ResultViews.of(Operation.REFUND, result, "€120.00", "INV-1")
}
