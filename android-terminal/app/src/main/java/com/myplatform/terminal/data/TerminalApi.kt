package com.myplatform.terminal.data

import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

/** The endpoints of the backend for the app on a terminal: the ID of the terminal identifies its store. */
interface TerminalApi {
    @GET("api/terminals/{terminalId}")
    suspend fun context(@Path("terminalId") terminalId: String): TerminalContext

    @GET("api/terminals/{terminalId}/invoices")
    suspend fun invoices(@Path("terminalId") terminalId: String): List<Invoice>

    @GET("api/terminals/{terminalId}/invoices/{invoiceId}")
    suspend fun invoice(@Path("terminalId") terminalId: String, @Path("invoiceId") invoiceId: Long): Invoice

    @POST("api/terminals/{terminalId}/invoices/{invoiceId}/payment")
    suspend fun pay(@Path("terminalId") terminalId: String, @Path("invoiceId") invoiceId: Long): TerminalResult

    @POST("api/terminals/{terminalId}/invoices/{invoiceId}/refund")
    suspend fun refund(@Path("terminalId") terminalId: String, @Path("invoiceId") invoiceId: Long): TerminalResult
}

object BackendUrl {
    /** "https://host/" for "https://host" or "https://host/"; null when it isn't an http or https URL. */
    fun normalize(value: String): String? {
        val url = value.trim().toHttpUrlOrNull() ?: return null
        val text = url.toString()
        return if (text.endsWith("/")) text else "$text/"
    }
}

/** The API of a backend URL, kept until the URL changes. */
class TerminalApiFactory(private val json: Json = TerminalJson) {

    /** Payments and refunds wait for the terminal, up to 3 minutes: they get their own timeouts. */
    class Apis(val standard: TerminalApi, val operations: TerminalApi)

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .build()

    // A hosted backend that was asleep takes up to a minute to answer.
    private val standardClient = client.newBuilder()
        .readTimeout(75, TimeUnit.SECONDS)
        .callTimeout(75, TimeUnit.SECONDS)
        .build()

    // The backend waits up to 180 s for the terminal. Sending the request again would ask the terminal again.
    private val operationsClient = client.newBuilder()
        .readTimeout(200, TimeUnit.SECONDS)
        .callTimeout(200, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    private var cached: Pair<String, Apis>? = null

    /** @throws IllegalArgumentException when the URL isn't an http or https URL */
    @Synchronized
    fun apis(baseUrl: String): Apis {
        val url = requireNotNull(BackendUrl.normalize(baseUrl)) { "Invalid backend URL" }
        cached?.let { (cachedUrl, apis) -> if (cachedUrl == url) return apis }
        val converter = json.asConverterFactory("application/json".toMediaType())
        fun create(client: OkHttpClient): TerminalApi = Retrofit.Builder()
            .baseUrl(url)
            .client(client)
            .addConverterFactory(converter)
            .build()
            .create(TerminalApi::class.java)
        return Apis(create(standardClient), create(operationsClient)).also { cached = url to it }
    }
}
