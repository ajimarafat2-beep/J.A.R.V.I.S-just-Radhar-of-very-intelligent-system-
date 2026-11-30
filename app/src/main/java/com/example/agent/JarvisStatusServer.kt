package com.example.agent

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets

/**
 * Slice C — tiny hand-rolled HTTP status server (M70/M60).
 *
 * Serves Jarvis's live status on the local network so the user can see what
 * Jarvis is doing from another device on the same Wi-Fi:
 * - GET /status -> application/json from [statusJsonProvider]
 * - GET /      -> small HTML page with the status + files in filesDir/"sites"
 * - anything else -> 404
 *
 * Pure java.net.ServerSocket on a background thread; no new dependencies.
 * Everything is wrapped in try/catch — the server must never crash the app.
 * A public URL needs a Cloudflare tunnel (next update); this is local-network
 * only by design.
 */
class JarvisStatusServer(context: Context) {

    private val appContext = context.applicationContext

    /** Called for every GET /status. Defaults to an empty object. */
    var statusJsonProvider: () -> String = { "{}" }

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var serverThread: Thread? = null

    @Volatile
    private var boundPort: Int = 8765

    /** Start listening. Returns true if the server is running afterwards. */
    fun start(port: Int = 8765): Boolean {
        if (isRunning()) return true
        return try {
            val socket = ServerSocket(port)
            serverSocket = socket
            boundPort = socket.localPort
            val thread = Thread({
                acceptLoop(socket)
            }, "jarvis-status-server")
            thread.isDaemon = true
            serverThread = thread
            thread.start()
            true
        } catch (e: Exception) {
            runCatching { serverSocket?.close() }
            serverSocket = null
            serverThread = null
            false
        }
    }

    /** Stop listening and release the port. Safe to call when not running. */
    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        serverThread = null
    }

    fun isRunning(): Boolean {
        val socket = serverSocket
        return socket != null && !socket.isClosed && serverThread?.isAlive == true
    }

    /** Local-network URL of the server, e.g. http://192.168.1.5:8765 */
    fun url(): String {
        return "http://${localIpAddress()}:$boundPort"
    }

    private fun localIpAddress(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "localhost"
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (address is Inet4Address && !address.isLoopbackAddress) {
                        return address.hostAddress ?: "localhost"
                    }
                }
            }
            "localhost"
        }.getOrDefault("localhost")
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (!socket.isClosed) {
            val client: Socket = try {
                socket.accept()
            } catch (e: Exception) {
                break
            }
            runCatching { handleClient(client) }
            runCatching { client.close() }
        }
    }

    private fun handleClient(client: Socket) {
        val reader = BufferedReader(InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8))
        val requestLine = runCatching { reader.readLine() }.getOrNull() ?: return
        // Consume the remaining request headers (until the blank line).
        runCatching {
            var line: String?
            do {
                line = reader.readLine()
            } while (line != null && line.isNotEmpty())
        }
        val path = requestLine.split(" ").getOrNull(1) ?: "/"
        when (path) {
            "/status" -> {
                val json = runCatching { statusJsonProvider() }.getOrDefault("{}")
                sendResponse(client, 200, "OK", "application/json", json)
            }
            "/" -> {
                sendResponse(client, 200, "OK", "text/html; charset=utf-8", homePageHtml())
            }
            else -> {
                sendResponse(client, 404, "Not Found", "text/plain", "404 Not Found")
            }
        }
    }

    private fun homePageHtml(): String {
        val statusJson = runCatching { statusJsonProvider() }.getOrDefault("{}")
        val sitesDir = java.io.File(appContext.filesDir, "sites")
        val files = runCatching { sitesDir.listFiles()?.sortedBy { it.name } }.getOrNull()
        val listing = if (files.isNullOrEmpty()) {
            "<p>No site published yet.</p>"
        } else {
            val items = files.joinToString("") { file ->
                "<li>${escapeHtml(file.name)}</li>"
            }
            "<ul>$items</ul>"
        }
        return "<!DOCTYPE html><html><head><meta charset=\"utf-8\">" +
            "<title>J.A.R.V.I.S. Status</title></head><body>" +
            "<h1>J.A.R.V.I.S. Status</h1>" +
            "<p>Jarvis is running on this phone. Status JSON:</p>" +
            "<pre>${escapeHtml(statusJson)}</pre>" +
            "<h2>Published sites</h2>" +
            listing +
            "</body></html>"
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    private fun sendResponse(
        client: Socket,
        code: Int,
        reason: String,
        contentType: String,
        body: String
    ) {
        runCatching {
            val bytes = body.toByteArray(StandardCharsets.UTF_8)
            val header = "HTTP/1.1 $code $reason\r\n" +
                "Content-Type: $contentType\r\n" +
                "Content-Length: ${bytes.size}\r\n" +
                "Connection: close\r\n\r\n"
            val out = client.getOutputStream()
            out.write(header.toByteArray(StandardCharsets.US_ASCII))
            out.write(bytes)
            out.flush()
        }
    }
}
