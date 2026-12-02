package com.myplatform.terminal.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Tolerates the fields the backend adds later, and the nulls it sends. */
val TerminalJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

/** The store a terminal is assigned to, and the business whose invoices it collects. */
@Serializable
data class TerminalContext(
    val terminalId: String,
    val model: String? = null,
    val storeId: String? = null,
    val storeReference: String? = null,
    val storeCity: String? = null,
    val userId: String? = null,
    val companyName: String? = null,
    val currency: String? = null,
)

@Serializable
data class Customer(
    val id: Long? = null,
    /** The company, else the name. */
    val displayName: String = "",
    val name: String? = null,
    val company: String? = null,
    val email: String? = null,
    val city: String? = null,
    val country: String? = null,
)

/** Amounts in minor units. */
@Serializable
data class InvoiceLine(
    val description: String = "",
    val quantity: Long = 0,
    val unitPrice: Long = 0,
    /** Percent, e.g. 20.0 */
    val vatRate: Double = 0.0,
    val netAmount: Long = 0,
    val taxAmount: Long = 0,
    val grossAmount: Long = 0,
)

@Serializable
data class PaymentLink(
    /** active, paymentPending, completed, paid or expired */
    val status: String? = null,
    val expiresAt: String? = null,
)

/** The last refund of the payment of an invoice. */
@Serializable
data class Refund(
    /** REQUESTED until it's confirmed, then REFUNDED, or FAILED. */
    val status: String = "",
    val requestedAt: String? = null,
    val refundedAt: String? = null,
    val failureReason: String? = null,
    /** The terminal it was requested at. */
    val terminalId: String? = null,
    val pspReference: String? = null,
)

/** An invoice of the business. Amounts in minor units; dates as ISO-8601 strings. */
@Serializable
data class Invoice(
    val id: Long,
    val number: String,
    /** SENT, OVERDUE (sent and past its due date) or PAID. */
    val status: String,
    val daysOverdue: Long? = null,
    val customer: Customer = Customer(),
    val issueDate: String? = null,
    val dueDate: String? = null,
    val currency: String = "",
    val subtotal: Long = 0,
    val taxTotal: Long = 0,
    val total: Long = 0,
    /** What the customer still has to pay. */
    val amountDue: Long = 0,
    val lines: List<InvoiceLine> = emptyList(),
    val notes: String? = null,
    val paymentLink: PaymentLink? = null,
    val pspReference: String? = null,
    /** e.g. "Mastercard" */
    val paymentMethodName: String? = null,
    val sentAt: String? = null,
    val paidAt: String? = null,
    /** The terminal the invoice was paid at. */
    val terminalId: String? = null,
    /** Can be paid at a terminal now. */
    val terminalPayable: Boolean = false,
    /** What the payment hasn't given back yet can be refunded at a terminal now. */
    val refundable: Boolean = false,
    /** What the confirmed refunds gave back. */
    val refundedAmount: Long = 0,
    val refund: Refund? = null,
)

/** How the terminal answered a payment or a refund, and the invoice once the backend applied the answer. */
@Serializable
data class TerminalResult(
    /** A payment: APPROVED, DECLINED, CANCELLED, ERROR or UNKNOWN. A refund: REQUESTED, DECLINED, ERROR or UNKNOWN. */
    val outcome: String = "UNKNOWN",
    /** Why it didn't succeed, or what to do next. */
    val message: String? = null,
    /** e.g. "visa" */
    val cardBrand: String? = null,
    /** e.g. "411111******1111" */
    val maskedPan: String? = null,
    val pspReference: String? = null,
    val invoice: Invoice? = null,
)

@Serializable
data class ApiErrorBody(val error: String? = null, val message: String? = null)
