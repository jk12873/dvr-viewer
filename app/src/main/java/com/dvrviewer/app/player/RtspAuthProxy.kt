package com.dvrviewer.app.player

import android.net.Uri
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Local loopback RTSP proxy used when credentials contain '@' (%40), working around
 * Media3 1.4.1 RtspMessageUtil.removeUserInfo splitting on the first '@' in authority.
 */
class RtspAuthProxy(
    private val targetHost: String,
    private val targetPort: Int,
    private val username: String,
    private val password: String,
    private val pathAndQuery: String
) {
    private val running = AtomicBoolean(true)
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null

    val localPort: Int
        get() = serverSocket?.localPort ?: -1

    fun start(): String {
        val ipv4Loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        val ss = ServerSocket(0, 8, ipv4Loopback)
        serverSocket = ss
        acceptThread = thread(isDaemon = true, name = "RtspAuthProxy-Accept") {
            while (running.get() && !ss.isClosed) {
                try {
                    val client = ss.accept()
                    thread(isDaemon = true, name = "RtspAuthProxy-Conn") {
                        handleClient(client)
                    }
                } catch (_: Exception) {
                    if (!running.get()) break
                }
            }
        }
        return "rtsp://127.0.0.1:${ss.localPort}$pathAndQuery"
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(client: Socket) {
        var upstream: Socket? = null
        try {
            upstream = Socket(targetHost, targetPort)
            val cIn = client.getInputStream()
            val cOut = client.getOutputStream()
            val uIn = upstream.getInputStream()
            val uOut = upstream.getOutputStream()

            var authRealm: String? = null
            var authNonce: String? = null
            var useBasic = false

            while (running.get()) {
                val req = readHttpLikeMessage(cIn) ?: break
                val method = req.startLine.substringBefore(' ')
                val reqUri = req.startLine.substringAfter(' ').substringBefore(' ')
                val rewrittenHeaders = rewriteRequestHeaders(req.headers)
                val rewrittenUri = reqUri.replace("127.0.0.1:$localPort", "$targetHost:$targetPort")
                val rewrittenStartLine = req.startLine.replace("127.0.0.1:$localPort", "$targetHost:$targetPort")

                val authHeader = buildAuthHeader(
                    method = method,
                    uri = rewrittenUri,
                    realm = authRealm,
                    nonce = authNonce,
                    useBasic = useBasic
                )

                sendMessage(uOut, rewrittenStartLine, rewrittenHeaders, authHeader, req.body)
                var resp = readHttpLikeMessage(uIn) ?: break

                if (resp.startLine.contains(" 401 ")) {
                    val wwwAuth = resp.headers.firstOrNull {
                        it.startsWith("WWW-Authenticate:", ignoreCase = true)
                    }?.substringAfter(':')?.trim().orEmpty()

                    if (wwwAuth.contains("Digest", ignoreCase = true)) {
                        authRealm = extractParam(wwwAuth, "realm")
                        authNonce = extractParam(wwwAuth, "nonce")
                        useBasic = false
                    } else if (wwwAuth.contains("Basic", ignoreCase = true)) {
                        useBasic = true
                    }

                    val retryAuth = buildAuthHeader(
                        method = method,
                        uri = rewrittenUri,
                        realm = authRealm,
                        nonce = authNonce,
                        useBasic = useBasic
                    )
                    if (retryAuth != null) {
                        sendMessage(uOut, rewrittenStartLine, rewrittenHeaders, retryAuth, req.body)
                        resp = readHttpLikeMessage(uIn) ?: break
                    }
                }

                sendMessage(cOut, resp.startLine, resp.headers, null, resp.body)

                // Once PLAY succeeds, switch to raw bidirectional byte streaming for interleaved RTP
                if (method.equals("PLAY", ignoreCase = true) && resp.startLine.contains(" 200 ")) {
                    val upstreamToClient = thread(isDaemon = true, name = "RtspProxy-U2C") {
                        pipeRaw(uIn, cOut)
                    }
                    pipeRaw(cIn, uOut)
                    upstreamToClient.join(500)
                    break
                }
            }
        } catch (e: Exception) {
            if (running.get()) {
                Log.w(TAG, "Proxy connection closed: ${e.message}")
            }
        } finally {
            runCatching { upstream?.close() }
            runCatching { client.close() }
        }
    }

    private fun pipeRaw(input: InputStream, output: OutputStream) {
        val buf = ByteArray(16 * 1024)
        try {
            while (running.get()) {
                val n = input.read(buf)
                if (n <= 0) break
                output.write(buf, 0, n)
                output.flush()
            }
        } catch (_: Exception) {
        }
    }

    private fun rewriteRequestHeaders(headers: List<String>): List<String> =
        headers.filterNot { it.startsWith("Authorization:", ignoreCase = true) }
            .map { it.replace("127.0.0.1:$localPort", "$targetHost:$targetPort") }

    private fun buildAuthHeader(
        method: String,
        uri: String,
        realm: String?,
        nonce: String?,
        useBasic: Boolean
    ): String? {
        if (useBasic) {
            val raw = "$username:$password".toByteArray(StandardCharsets.UTF_8)
            val encoded = Base64.encodeToString(raw, Base64.NO_WRAP)
            return "Authorization: Basic $encoded"
        }
        if (realm != null && nonce != null) {
            val ha1 = md5("$username:$realm:$password")
            val ha2 = md5("$method:$uri")
            val response = md5("$ha1:$nonce:$ha2")
            return "Authorization: Digest username=\"$username\", realm=\"$realm\", nonce=\"$nonce\", uri=\"$uri\", response=\"$response\""
        }
        return null
    }

    private fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun extractParam(header: String, key: String): String? {
        val regex = Regex("""$key="([^"]*)"""")
        return regex.find(header)?.groupValues?.getOrNull(1)
    }

    private data class RtspMessage(
        val startLine: String,
        val headers: List<String>,
        val body: ByteArray
    )

    private fun readHttpLikeMessage(input: InputStream): RtspMessage? {
        val headerBuf = ByteArrayOutputStream()
        var matched = 0
        while (true) {
            val b = input.read()
            if (b == -1) return null
            headerBuf.write(b)
            matched = when {
                (matched == 0 || matched == 2) && b == '\r'.code -> matched + 1
                matched == 1 && b == '\n'.code -> 2
                matched == 3 && b == '\n'.code -> 4
                b == '\r'.code -> 1
                else -> 0
            }
            if (matched == 4) break
        }

        val rawText = headerBuf.toString(StandardCharsets.UTF_8.name())
        val lines = rawText.split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        val startLine = lines.first()
        val headers = lines.drop(1)
        val contentLength = headers.firstOrNull {
            it.startsWith("Content-Length:", ignoreCase = true)
        }?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0

        val body = if (contentLength > 0) {
            val arr = ByteArray(contentLength)
            var off = 0
            while (off < contentLength) {
                val n = input.read(arr, off, contentLength - off)
                if (n <= 0) break
                off += n
            }
            arr
        } else {
            ByteArray(0)
        }

        return RtspMessage(startLine, headers, body)
    }

    private fun sendMessage(
        output: OutputStream,
        startLine: String,
        headers: List<String>,
        extraHeader: String?,
        body: ByteArray
    ) {
        val sb = StringBuilder()
        sb.append(startLine).append("\r\n")
        headers.forEach { sb.append(it).append("\r\n") }
        if (extraHeader != null) sb.append(extraHeader).append("\r\n")
        sb.append("\r\n")
        output.write(sb.toString().toByteArray(StandardCharsets.UTF_8))
        if (body.isNotEmpty()) output.write(body)
        output.flush()
    }

    companion object {
        private const val TAG = "RtspAuthProxy"

        fun createIfNeeded(url: String): RtspAuthProxy? {
            val uri = Uri.parse(url)
            val userInfo = uri.encodedUserInfo ?: return null
            if (!userInfo.contains("%40", ignoreCase = true) && !userInfo.contains("@")) return null

            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else 554
            val colonIdx = userInfo.indexOf(':')
            val rawUser = if (colonIdx >= 0) userInfo.substring(0, colonIdx) else userInfo
            val rawPass = if (colonIdx >= 0) userInfo.substring(colonIdx + 1) else ""

            val user = URLDecoder.decode(rawUser, StandardCharsets.UTF_8.name())
            val pass = URLDecoder.decode(rawPass, StandardCharsets.UTF_8.name())

            val path = uri.encodedPath ?: "/"
            val query = uri.encodedQuery?.let { "?$it" } ?: ""
            return RtspAuthProxy(host, port, user, pass, "$path$query")
        }
    }
}
