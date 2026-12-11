package eu.karcags.mythscape.lsp

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class JsonRpcMessage(
    val jsonrpc: String = "2.0",
    val id: Int? = null,
    val method: String? = null,
    val params: JsonElement? = null,
    val result: JsonElement? = null,
)

@Serializable
data class LspPosition(
    val line: Int,
    val character: Int,
)

@Serializable
data class LspRange(
    val start: LspPosition,
    val end: LspPosition,
)

@Serializable
data class TextDocumentIdentifier(
    val uri: String,
)

@Serializable
data class TextDocumentItem(
    val uri: String,
    val languageId: String = "mythscape-kts",
    val version: Int,
    val text: String,
)

@Serializable
data class VersionedTextDocumentIdentifier(
    val uri: String,
    val version: Int,
)

@Serializable
data class TextDocumentContentChangedEvent(
    val text: String,
)

@Serializable
data class DidOpenTextDocumentParams(
    val textDocument: TextDocumentItem,
)

@Serializable
data class DidChangedTextDocumentParams(
    val textDocument: VersionedTextDocumentIdentifier,
    val contentChanges: List<TextDocumentContentChangedEvent>,
)

@Serializable
data class TextDocumentPositionParams(
    val textDocument: TextDocumentIdentifier,
    val position: LspPosition,
)

@Serializable
data class LspCompletionItem(
    val label: String,
    val kind: Int? = null,
    val detail: String? = null,
    val documentation: String? = null,
    val insertText: String? = null,
)

@Serializable
data class LspMarkupContent(
    val kind: String = "markdown",
    val value: String = "",
)

@Serializable
data class LspHoverResult(
    val contents: LspMarkupContent? = null,
    val range: LspRange? = null,
)

@Serializable
data class LspDiagnostic(
    val range: LspRange,
    val severity: Int? = 1,
    val message: String,
    val source: String? = null,
)

@Serializable
data class PublishDiagnosticsParams(
    val uri: String,
    val diagnostics: List<LspDiagnostic>,
)