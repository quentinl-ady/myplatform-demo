package com.myplatform.terminal.testing

import java.io.Closeable
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/** A minimal HTTP server: answers each request with the response set for its method and path, else with a 404. */
class FakeServer : Closeable {
    private val socket = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
    private val responses = ConcurrentHashMap<String, Pair<Int, String>>()

    /** "POST /api/terminals/…/payment", in the order they came. */
    val requests: MutableList<String> = Collections.synchronizedList(mutableListOf())
    val url = "http://127.0.0.1:${socket.localPort}"

    init {
        thread(isDaemon = true, name = "fake-server") {
            while (!socket.isClosed) {
                val client = try {
                    socket.accept()
                } catch (e: IOException) {
                    break
                }
                client.use(::answer)
            }
        }
    }

    fun respond(method: String, path: String, status: Int, body: String) {
        responses["$method $path"] = status to body
    }

    private fun answer(client: Socket) {
        val reader = client.getInputStream().bufferedReader(Charsets.ISO_8859_1)
        val requestLine = reader.readLine() ?: return
        var length = 0
        while (true) {
            val header = reader.readLine() ?: return
            if (header.isEmpty()) break
            if (header.startsWith("Content-Length:", ignoreCase = true)) {
                length = header.substringAfter(':').trim().toInt()
            }
        }
        repeat(length) { reader.read() }
        val (method, path) = requestLine.split(' ')
        requests += "$method $path"
        val (status, body) = responses["$method $path"] ?: (404 to """{"error":"Not found"}""")
        val bytes = body.toByteArray(Charsets.UTF_8)
        val head = "HTTP/1.1 $status Status\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\n" +
            "Connection: close\r\n\r\n"
        client.getOutputStream().apply {
            write(head.toByteArray(Charsets.ISO_8859_1))
            write(bytes)
            flush()
        }
    }

    override fun close() = socket.close()
}
