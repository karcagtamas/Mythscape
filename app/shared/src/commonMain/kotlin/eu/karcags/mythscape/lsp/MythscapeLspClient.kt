package eu.karcags.mythscape.lsp

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.putJsonObject
import kotlin.time.Duration.Companion.milliseconds

class MythscapeLspClient(private val httpClient: HttpClient) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private var session: DefaultClientWebSocketSession? = null
    private var connectionJob: Job? = null
    private var nextRequestId = 1
    private var documentVersion = 1

    private val pendingRequests = mutableMapOf<Int, CompletableDeferred<JsonElement?>>()

    private val _diagnostics = MutableStateFlow<Map<String, List<LspDiagnostic>>>(emptyMap())
    val diagnostics = _diagnostics.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected = _isConnected.asStateFlow()

    fun connect(scope: CoroutineScope) {
        if (connectionJob?.isActive == true) return

        connectionJob = scope.launch(Dispatchers.Default) {
            try {
                httpClient.webSocket(path = "/lsp") {
                    session = this
                    _isConnected.value = true

                    // LSP handshake
                    sendRequest("initialize", buildJsonObject {
                        put("processId", JsonNull)
                        put("rootUri", JsonNull)
                        putJsonObject("capabilities") {}
                    })
                    sendNotification("initialized", buildJsonObject {})

                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            handleFrame(frame.readText())
                        }
                    }
                }
            } catch (e: Exception) {
                // Connection closed or failed
                println("LSP WebSocket connection error: ${e.message}")
            } finally {
                session = null
                _isConnected.value = false
                pendingRequests.values.forEach { it.cancel() }
                pendingRequests.clear()
            }
        }
    }

    fun disconnect() {
        connectionJob?.cancel()
        session = null
        _isConnected.value = false
    }

    suspend fun didOpen(uri: String, text: String) {
        documentVersion = 1
        val params = DidOpenTextDocumentParams(
            textDocument = TextDocumentItem(uri = uri, version = documentVersion, text = text)
        )
        sendNotification("textDocument/didOpen", json.encodeToJsonElement(params))
    }

    suspend fun didChange(uri: String, newText: String) {
        documentVersion++
        val params = DidChangedTextDocumentParams(
            textDocument = VersionedTextDocumentIdentifier(uri = uri, version = documentVersion),
            contentChanges = listOf(TextDocumentContentChangedEvent(text = newText))
        )
        sendNotification("textDocument/didChange", json.encodeToJsonElement(params))
    }

    suspend fun requestCompletion(uri: String, line: Int, character: Int): List<LspCompletionItem> {
        val params = TextDocumentPositionParams(
            textDocument = TextDocumentIdentifier(uri = uri),
            position = LspPosition(line = line, character = character),
        )
        val resultElement = sendRequest("textDocument/completion", json.encodeToJsonElement(params))

        return runCatching {
            when (resultElement) {
                is JsonArray -> json.decodeFromJsonElement<List<LspCompletionItem>>(resultElement)
                is JsonObject -> {
                    val itemsArray = resultElement["items"] ?: return emptyList()
                    json.decodeFromJsonElement<List<LspCompletionItem>>(itemsArray)
                }

                else -> emptyList()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun requestHover(uri: String, line: Int, character: Int): LspHoverResult? {
        val params = TextDocumentPositionParams(
            textDocument = TextDocumentIdentifier(uri),
            position = LspPosition(line = line, character = character),
        )
        val resultElement = sendRequest("textDocument/hover", json.encodeToJsonElement(params)) ?: return null

        return runCatching {
            json.decodeFromJsonElement<LspHoverResult>(resultElement)
        }.getOrNull()
    }

    private suspend fun sendRequest(method: String, params: JsonElement): JsonElement? {
        val activeSession = session ?: return null
        val id = nextRequestId++
        val deferred = CompletableDeferred<JsonElement?>()
        pendingRequests[id] = deferred

        val message = JsonRpcMessage(id = id, method = method, params = params)
        activeSession.send(Frame.Text(json.encodeToString(message)))

        return withTimeoutOrNull(2000L.milliseconds) {
            deferred.await()
        }.also {
            pendingRequests.remove(id)
        }
    }

    private suspend fun sendNotification(method: String, params: JsonElement) {
        val activeSession = session ?: return
        val message = JsonRpcMessage(id = null, method = method, params = params)
        activeSession.send(Frame.Text(json.encodeToString(message)))
    }

    private fun handleFrame(rawJson: String) {
        val msg = runCatching { json.decodeFromString<JsonRpcMessage>(rawJson) }.getOrNull() ?: return

        // Handling already pending requests
        if (msg.id != null) {
            pendingRequests.remove(msg.id)?.complete(msg.result)
            return
        }

        if (msg.method == "textDocument/publishDiagnostics" && msg.params != null) {
            val diagParams = runCatching {
                json.decodeFromJsonElement<PublishDiagnosticsParams>(msg.params)
            }.getOrNull() ?: return

            _diagnostics.value += (diagParams.uri to diagParams.diagnostics)
        }
    }
}