package com.myplatform.terminal.model

import com.myplatform.terminal.data.PaymentLink
import com.myplatform.terminal.data.Refund
import com.myplatform.terminal.testing.TERMINAL_ID
import com.myplatform.terminal.testing.openInvoice
import com.myplatform.terminal.testing.paidInvoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class InvoiceViewsTest {
    private val sent = openInvoice(1)
    private val overdue = openInvoice(3).copy(status = "OVERDUE", daysOverdue = 4)
    private val paid = paidInvoice(2)

    @Test
    fun filtersTheInvoices() {
        val invoices = listOf(sent, paid, overdue)
        assertEquals(listOf(sent, overdue), InvoiceViews.filter(invoices, InvoiceFilter.TO_COLLECT))
        assertEquals(listOf(paid), InvoiceViews.filter(invoices, InvoiceFilter.PAID))
        assertEquals(invoices, InvoiceViews.filter(invoices, InvoiceFilter.ALL))
    }

    @Test
    fun showsWhatIsDueOrWhatWasPaid() {
        assertEquals(5_000L, InvoiceViews.amount(sent.copy(amountDue = 5_000)))
        assertEquals(12_000L, InvoiceViews.amount(paid))
    }

    @Test
    fun badgesTheOpenInvoices() {
        assertEquals(Badge("Unpaid", Tone.INFO), InvoiceViews.badge(sent))
        assertEquals(Badge("Overdue", Tone.DANGER), InvoiceViews.badge(overdue))
        assertEquals(
            Badge("Payment pending", Tone.WARNING),
            InvoiceViews.badge(sent.copy(paymentLink = PaymentLink(status = "paymentPending"))),
        )
        assertEquals(Badge("Void", Tone.NEUTRAL), InvoiceViews.badge(sent.copy(status = "VOID")))
    }

    @Test
    fun badgesThePaidInvoicesByTheirRefunds() {
        assertEquals(Badge("Paid", Tone.SUCCESS), InvoiceViews.badge(paid))
        assertNull(InvoiceViews.refundBadge(paid))
        assertEquals(Badge("Refund pending", Tone.WARNING), InvoiceViews.badge(paid.copy(refund = refund("REQUESTED"))))
        assertEquals(Badge("Refund failed", Tone.DANGER), InvoiceViews.badge(paid.copy(refund = refund("FAILED"))))
        assertEquals(
            Badge("Refunded", Tone.NEUTRAL),
            InvoiceViews.badge(paid.copy(refundedAmount = 12_000, refund = refund("REFUNDED"))),
        )
        assertEquals(
            Badge("Partially refunded", Tone.INFO),
            InvoiceViews.badge(paid.copy(refundedAmount = 4_000, refund = refund("REFUNDED"))),
        )
    }

    @Test
    fun describesTheRefunds() {
        assertEquals(
            "€120.00 requested, awaiting confirmation",
            InvoiceViews.refundText(paid.copy(refund = refund("REQUESTED"))),
        )
        assertEquals(
            "€80.00 requested, awaiting confirmation",
            InvoiceViews.refundText(paid.copy(refundedAmount = 4_000, refund = refund("REQUESTED"))),
        )
        assertEquals("Nothing was refunded", InvoiceViews.refundText(paid.copy(refund = refund("FAILED"))))
        assertEquals(
            "€40.00 of €120.00 refunded",
            InvoiceViews.refundText(paid.copy(refundedAmount = 4_000, refund = refund("FAILED"))),
        )
        assertEquals(
            "€120.00 refunded",
            InvoiceViews.refundText(paid.copy(refundedAmount = 12_000, refund = refund("REFUNDED"))),
        )
        assertEquals(8_000L, InvoiceViews.refundableAmount(paid.copy(refundedAmount = 4_000)))
        assertEquals(0L, InvoiceViews.refundableAmount(paid.copy(refundedAmount = 15_000)))
    }

    @Test
    fun tellsWhenTheInvoiceIsDue() {
        val today = LocalDate.of(2026, 11, 20)
        assertEquals("Due today", InvoiceViews.dueText(sent.copy(dueDate = "2026-11-20"), today))
        assertEquals("Due tomorrow", InvoiceViews.dueText(sent.copy(dueDate = "2026-11-21"), today))
        assertEquals("Due in 10 days", InvoiceViews.dueText(sent.copy(dueDate = "2026-11-30"), today))
        assertEquals("", InvoiceViews.dueText(sent.copy(dueDate = null), today))
        assertEquals("Overdue by 4 days", InvoiceViews.dueText(overdue, today))
        assertEquals("Overdue by 1 day", InvoiceViews.dueText(overdue.copy(daysOverdue = 1), today))
        // Midday UTC is the same day in every zone the terminals use.
        assertEquals("Paid 12 Nov 2026", InvoiceViews.dueText(paid.copy(paidAt = "2026-11-12T12:00:00Z"), today))
        assertEquals("Paid", InvoiceViews.dueText(paid, today))
    }

    @Test
    fun describesThePayment() {
        assertNull(InvoiceViews.paymentText(sent))
        assertEquals("Paid with Visa at terminal $TERMINAL_ID", InvoiceViews.paymentText(paid))
        assertEquals("Paid", InvoiceViews.paymentText(paid.copy(paymentMethodName = null, terminalId = null)))
    }

    @Test
    fun explainsWhyTheInvoiceCanNotBeCollectedOrRefunded() {
        assertNull(InvoiceViews.blockedReason(sent))
        assertEquals(
            "The customer is paying with the payment link. Wait for that payment to finish.",
            InvoiceViews.blockedReason(
                sent.copy(terminalPayable = false, paymentLink = PaymentLink(status = "paymentPending")),
            ),
        )
        assertEquals(
            "A payment of this invoice is in progress. Refresh in a moment.",
            InvoiceViews.blockedReason(sent.copy(terminalPayable = false)),
        )

        assertNull(InvoiceViews.blockedReason(paid))
        val notRefundable = paid.copy(refundable = false)
        assertEquals(
            "A refund is waiting for confirmation.",
            InvoiceViews.blockedReason(notRefundable.copy(refund = refund("REQUESTED"))),
        )
        assertEquals(
            "The payment is fully refunded.",
            InvoiceViews.blockedReason(notRefundable.copy(refundedAmount = 12_000)),
        )
        assertEquals(
            "This payment can't be refunded at a terminal.",
            InvoiceViews.blockedReason(notRefundable.copy(pspReference = null)),
        )
        assertEquals(
            "A refund of this invoice is in progress. Refresh in a moment.",
            InvoiceViews.blockedReason(notRefundable),
        )
    }

    private fun refund(status: String) = Refund(status = status, terminalId = TERMINAL_ID)
}
