package com.myplatform.terminal.data

import kotlinx.serialization.json.Json
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

/** A failed call to the backend, with a message for people. */
class ApiException(
    val kind: Kind,
    override val message: String,
    val status: Int? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {

    enum class Kind {
        /** The request didn't leave the terminal: nothing happened. */
        UNREACHABLE,
        /** The connection broke after the request left: the server may have processed it. */
        CONNECTION_LOST,
        /** The server didn't answer in time: it may still process the request. */
        TIMEOUT,
        /** The server refused the request before doing anything, e.g. 404 or 409. */
        REJECTED,
        /** The server failed while processing the request. */
        SERVER,
    }
}

object ApiErrors {
    /** What a server sends when it has nothing more specific to say. */
    private val GENERIC_REASONS = setOf(
        "bad request", "not found", "conflict", "internal server error", "bad gateway", "service unavailable",
        "gateway timeout", "request failed",
    )

    fun fromHttp(status: Int, body: String?, json: Json = TerminalJson): ApiException {
        val detail = body
            ?.let { runCatching { json.decodeFromString(ApiErrorBody.serializer(), it) }.getOrNull() }
            ?.let { it.error ?: it.message }
            ?.trim()
            ?.takeIf { it.isNotEmpty() && it.lowercase() !in GENERIC_REASONS }
        return if (status in 400..499) {
            ApiException(ApiException.Kind.REJECTED, detail ?: rejectedMessage(status), status)
        } else {
            ApiException(ApiException.Kind.SERVER, detail ?: serverMessage(status), status)
        }
    }

    fun fromIo(error: IOException, online: Boolean): ApiException {
        val unreachable = error is UnknownHostException || error is ConnectException ||
            error is NoRouteToHostException || error is SSLHandshakeException ||
            // OkHttp's connect timeout: the request didn't leave.
            (error is SocketTimeoutException && error.message.orEmpty().startsWith("failed to connect"))
        return when {
            unreachable -> ApiException(
                ApiException.Kind.UNREACHABLE,
                if (online) "Can't reach the server. Check the backend URL in Settings."
                else "The terminal is offline. Check its network connection.",
                cause = error,
            )
            error is InterruptedIOException ->
                ApiException(ApiException.Kind.TIMEOUT, "The server didn't answer in time.", cause = error)
            else -> ApiException(ApiException.Kind.CONNECTION_LOST, "The connection to the server was lost.", cause = error)
        }
    }

    private fun rejectedMessage(status: Int) = when (status) {
        404 -> "Not found."
        409 -> "This can't be done right now. Refresh and try again."
        else -> "The server refused the request."
    }

    private fun serverMessage(status: Int) = when (status) {
        502, 503, 504 -> "The server isn't available right now. Try again in a minute."
        else -> "Something went wrong on the server."
    }
}
