package eu.karcags.mythscape.modules.lsp.routes

import eu.karcags.mythscape.modules.lsp.MythscapeLanguageServer
import io.ktor.server.routing.Route
import io.ktor.server.websocket.webSocket
import io.ktor.utils.io.core.Closeable
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.eclipse.lsp4j.jsonrpc.Launcher
import org.eclipse.lsp4j.services.LanguageClient
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream

fun Route.lspWebsocketRoutes() {
    webSocket("/lsp") {
        val streams = withContext(Dispatchers.IO) { createPipedStreams() }

        val server = MythscapeLanguageServer()
        val launcher = Launcher.Builder<LanguageClient>()
            .setLocalService(server)
            .setRemoteInterface(LanguageClient::class.java)
            .setInput(streams.clientToServerIn)
            .setOutput(streams.serverToClientOut)
            .create()

        server.connect(launcher.remoteProxy)
        val listeningFuture = launcher.startListening()

        val outboundJob = launch(Dispatchers.IO) {
            try {
                while (isActive) {
                    val contentLength = readContentLength(streams.serverToClientIn) ?: break
                    val bodyBytes = streams.serverToClientIn.readNBytes(contentLength)
                    if (bodyBytes.size < contentLength) break
                    send(Frame.Text(bodyBytes.decodeToString()))
                }
            } catch (_: Exception) {
                ensureActive()
                // Stream closed on disconnect
            }
        }

        try {
            for (frame in incoming) {
                if (frame is Frame.Text) {
                    val jsonBytes = frame.readText().encodeToByteArray()
                    val header = "Content-Length: ${jsonBytes.size}\r\n\r\n".encodeToByteArray()
                    withContext(Dispatchers.IO) {
                        writeLspPacket(streams.clientToServerOut, header, jsonBytes)
                    }
                }
            }
        } finally {
            outboundJob.cancel()
            listeningFuture.cancel(true)
            withContext(Dispatchers.IO) {
                closeQuietly(streams.clientToServerOut)
                closeQuietly(streams.serverToClientOut)
            }
        }
    }
}

private data class PipedStreams(
    val clientToServerOut: PipedOutputStream,
    val clientToServerIn: PipedInputStream,
    val serverToClientOut: PipedOutputStream,
    val serverToClientIn: PipedInputStream
)

private fun createPipedStreams(): PipedStreams {
    val c2sOut = PipedOutputStream()
    val c2sIn = PipedInputStream(c2sOut, 65536)
    val s2cOut = PipedOutputStream()
    val s2cIn = PipedInputStream(s2cOut, 65536)
    return PipedStreams(c2sOut, c2sIn, s2cOut, s2cIn)
}

private fun writeLspPacket(out: OutputStream, header: ByteArray, body: ByteArray) {
    out.write(header)
    out.write(body)
    out.flush()
}

private fun closeQuietly(closeable: Closeable) {
    runCatching { closeable.close() }
}

private fun readContentLength(input: PipedInputStream): Int? {
    val headerBuffer = ByteArrayOutputStream()
    var contentLength: Int? = null

    while (true) {
        val b = input.read()
        if (b == -1) return null
        headerBuffer.write(b)

        val current = headerBuffer.toString(Charsets.UTF_8)
        if (current.endsWith("\r\n\r\n")) {
            current.lines().forEach { line ->
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(":").trim().toIntOrNull()
                }
            }

            return contentLength
        }
    }
}