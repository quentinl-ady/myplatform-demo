package com.myplatform.terminal.model

import com.myplatform.terminal.data.ApiException
import com.myplatform.terminal.data.TerminalResult

enum class Operation { PAYMENT, REFUND }

enum class ResultKind { SUCCESS, FAILURE, CANCELLED, ERROR, UNKNOWN }

data class ResultView(
    val kind: ResultKind,
    val title: String,
    val message: String,
    /** Nothing was charged or refunded: the same operation can be sent again. */
    val retry: Boolean,
    /** Something to act on, e.g. a second payment of the invoice. */
    val warning: String? = null,
    /** "Visa •••• 1111" */
    val card: String? = null,
    val pspReference: String? = null,
)

object ResultViews {
    private val CARD_BRANDS = mapOf(
        "visa" to "Visa",
        "mc" to "Mastercard",
        "mastercard" to "Mastercard",
        "amex" to "American Express",
        "maestro" to "Maestro",
        "cartebancaire" to "Cartes Bancaires",
        "cup" to "UnionPay",
        "diners" to "Diners Club",
        "discover" to "Discover",
        "jcb" to "JCB",
        "girocard" to "girocard",
        "interac_card" to "Interac",
        "eftpos_australia" to "eftpos",
    )

    /**
     * How the terminal answered.
     *
     * @param amount the amount that was collected or refunded, formatted
     * @param number the number of the invoice
     */
    fun of(operation: Operation, result: TerminalResult, amount: String, number: String): ResultView {
        val message = result.message?.trim()?.takeIf { it.isNotEmpty() }?.let(::sentence)
        if (operation == Operation.REFUND) {
            return when (result.outcome) {
                "REQUESTED" -> ResultView(
                    ResultKind.SUCCESS, "Refund requested",
                    "$amount goes back to the card the customer paid with. The invoice shows Refunded once the refund " +
                        "is confirmed.",
                    retry = false, pspReference = result.pspReference,
                )
                "DECLINED", "CANCELLED" -> ResultView(
                    ResultKind.FAILURE, "Refund declined",
                    "${message ?: "The refund was refused."} Nothing was refunded.", retry = true,
                )
                "ERROR" -> ResultView(
                    ResultKind.ERROR, "The refund didn't start",
                    "${message ?: "The terminal didn't take the refund."} Nothing was refunded.", retry = true,
                )
                else -> ResultView(
                    ResultKind.UNKNOWN, "Status unknown",
                    "${message ?: "The answer of the terminal was lost."} The invoice shows the refund once it's " +
                        "confirmed.",
                    retry = false,
                )
            }
        }
        val card = cardText(result.cardBrand, result.maskedPan)
        return when (result.outcome) {
            "APPROVED" -> ResultView(
                ResultKind.SUCCESS, "Payment approved", "$number is paid: $amount.",
                retry = false, warning = message, card = card, pspReference = result.pspReference,
            )
            "DECLINED" -> ResultView(
                ResultKind.FAILURE, "Payment declined", "${message ?: "The card was declined."} No money was taken.",
                retry = true, card = card,
            )
            "CANCELLED" -> ResultView(ResultKind.CANCELLED, "Payment cancelled", "No money was taken.", retry = true)
            "ERROR" -> ResultView(
                ResultKind.ERROR, "The payment didn't start",
                "${message ?: "The terminal didn't take the payment."} Nothing was charged.", retry = true,
            )
            else -> ResultView(
                ResultKind.UNKNOWN, "Status unknown",
                "${message ?: "The answer of the terminal was lost."} If the customer paid, the invoice turns to Paid " +
                    "on its own.",
                retry = false,
            )
        }
    }

    /** The backend didn't answer: unless it refused the request, the terminal may have taken the payment or refund. */
    fun of(operation: Operation, error: ApiException): ResultView {
        val payment = operation == Operation.PAYMENT
        val settled = if (payment) {
            "Check the invoice before collecting it again: if the customer paid, it turns to Paid on its own."
        } else {
            "Check the invoice before refunding it again: it shows the refund once it's confirmed."
        }
        val message = sentence(error.message.trim())
        return when (error.kind) {
            ApiException.Kind.REJECTED -> ResultView(
                ResultKind.ERROR, if (payment) "Couldn't start the payment" else "Couldn't start the refund",
                message, retry = error.status != 404,
            )
            ApiException.Kind.UNREACHABLE -> ResultView(
                ResultKind.ERROR, "Couldn't reach the server",
                "$message ${if (payment) "Nothing was charged." else "Nothing was refunded."}", retry = true,
            )
            else -> ResultView(ResultKind.UNKNOWN, "Status unknown", "$message $settled", retry = false)
        }
    }

    /** The messages are followed by another sentence: they need their period, which a reason may lack. */
    private fun sentence(text: String): String = if (text.isEmpty() || text.last() in ".!?") text else "$text."

    /** "Visa •••• 1111", null when the terminal didn't read a card. */
    fun cardText(brand: String?, maskedPan: String?): String? {
        val lastFour = maskedPan?.let { Regex("(\\d{4})$").find(it.trim())?.groupValues?.get(1) }
        if (brand.isNullOrBlank() && lastFour == null) return null
        return brandLabel(brand) + (lastFour?.let { " •••• $it" } ?: "")
    }

    /** "Mastercard" for "mc". */
    fun brandLabel(brand: String?): String {
        val code = brand?.trim().orEmpty()
        if (code.isEmpty()) return "Card"
        return CARD_BRANDS[code.lowercase()] ?: code.replaceFirstChar { it.uppercase() }
    }
}
