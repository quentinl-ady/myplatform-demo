package com.myplatform.terminal.model

import com.myplatform.terminal.data.Invoice
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class Tone { SUCCESS, WARNING, DANGER, INFO, NEUTRAL }

data class Badge(val label: String, val tone: Tone)

enum class InvoiceFilter(val label: String) {
    TO_COLLECT("To collect"),
    PAID("Paid"),
    ALL("All"),
}

object InvoiceViews {

    /** Sent, overdue included: the customer still has to pay it. */
    fun isOpen(invoice: Invoice): Boolean = invoice.status == "SENT" || invoice.status == "OVERDUE"

    fun isPaid(invoice: Invoice): Boolean = invoice.status == "PAID"

    fun filter(invoices: List<Invoice>, filter: InvoiceFilter): List<Invoice> = when (filter) {
        InvoiceFilter.TO_COLLECT -> invoices.filter(::isOpen)
        InvoiceFilter.PAID -> invoices.filter(::isPaid)
        InvoiceFilter.ALL -> invoices
    }

    /** What the customer owes on an open invoice, else what it paid. */
    fun amount(invoice: Invoice): Long = if (isOpen(invoice)) invoice.amountDue else invoice.total

    /** What the refunds haven't given back yet. */
    fun refundableAmount(invoice: Invoice): Long = (invoice.total - invoice.refundedAmount).coerceAtLeast(0)

    fun badge(invoice: Invoice): Badge {
        if (isOpen(invoice)) {
            if (invoice.paymentLink?.status == "paymentPending") return Badge("Payment pending", Tone.WARNING)
            return if (invoice.status == "OVERDUE") Badge("Overdue", Tone.DANGER) else Badge("Unpaid", Tone.INFO)
        }
        if (isPaid(invoice)) return refundBadge(invoice) ?: Badge("Paid", Tone.SUCCESS)
        val label = invoice.status.lowercase().replaceFirstChar { it.uppercase() }
        return Badge(label, Tone.NEUTRAL)
    }

    /** The refunds of the payment, null while nothing was refunded or requested. */
    fun refundBadge(invoice: Invoice): Badge? {
        when (invoice.refund?.status) {
            "REQUESTED" -> return Badge("Refund pending", Tone.WARNING)
            "FAILED" -> return Badge("Refund failed", Tone.DANGER)
        }
        if (invoice.refundedAmount <= 0) return null
        return if (invoice.refundedAmount >= invoice.total) Badge("Refunded", Tone.NEUTRAL)
        else Badge("Partially refunded", Tone.INFO)
    }

    /** "€40.00 of €120.00 refunded", "€120.00 requested, awaiting confirmation". */
    fun refundText(invoice: Invoice): String {
        val refunded = invoice.refundedAmount
        when (invoice.refund?.status) {
            "REQUESTED" ->
                return "${Money.format(refundableAmount(invoice), invoice.currency)} requested, awaiting confirmation"
            "FAILED" -> if (refunded <= 0) return "Nothing was refunded"
        }
        return if (refunded >= invoice.total) "${Money.format(refunded, invoice.currency)} refunded"
        else "${Money.format(refunded, invoice.currency)} of ${Money.format(invoice.total, invoice.currency)} refunded"
    }

    /** "Due today", "Due in 3 days", "Overdue by 2 days", "Paid 12 Nov 2026". */
    fun dueText(invoice: Invoice, today: LocalDate = LocalDate.now()): String = when (invoice.status) {
        "PAID" -> Dates.formatDate(invoice.paidAt).let { if (it.isEmpty()) "Paid" else "Paid $it" }
        "OVERDUE" -> "Overdue by ${plural(invoice.daysOverdue ?: 0, "day")}"
        "SENT" -> {
            val due = Dates.date(invoice.dueDate)
            val days = due?.let { ChronoUnit.DAYS.between(today, it) }
            when {
                days == null -> ""
                days <= 0 -> "Due today"
                days == 1L -> "Due tomorrow"
                else -> "Due in $days days"
            }
        }
        else -> ""
    }

    /** "Paid 12 Nov 2026, 14:05 with Visa at terminal S1F2-000158213200001" */
    fun paymentText(invoice: Invoice): String? {
        if (!isPaid(invoice)) return null
        val parts = mutableListOf("Paid")
        Dates.formatDateTime(invoice.paidAt).takeIf { it.isNotEmpty() }?.let(parts::add)
        invoice.paymentMethodName?.takeIf { it.isNotBlank() }?.let { parts += "with $it" }
        invoice.terminalId?.takeIf { it.isNotBlank() }?.let { parts += "at terminal $it" }
        return parts.joinToString(" ")
    }

    /** Why the invoice can't be collected or refunded here now; null when it can, or when neither applies. */
    fun blockedReason(invoice: Invoice): String? = when {
        isOpen(invoice) && !invoice.terminalPayable ->
            if (invoice.paymentLink?.status == "paymentPending") {
                "The customer is paying with the payment link. Wait for that payment to finish."
            } else {
                "A payment of this invoice is in progress. Refresh in a moment."
            }
        isPaid(invoice) && !invoice.refundable -> when {
            invoice.refund?.status == "REQUESTED" -> "A refund is waiting for confirmation."
            refundableAmount(invoice) <= 0 -> "The payment is fully refunded."
            invoice.pspReference.isNullOrBlank() -> "This payment can't be refunded at a terminal."
            else -> "A refund of this invoice is in progress. Refresh in a moment."
        }
        else -> null
    }

    fun plural(count: Long, noun: String): String = "$count $noun${if (count == 1L) "" else "s"}"
}
