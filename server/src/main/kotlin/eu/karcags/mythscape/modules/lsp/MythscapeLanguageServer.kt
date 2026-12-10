package eu.karcags.mythscape.modules.lsp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.future.future
import kotlinx.coroutines.launch
import org.eclipse.lsp4j.CompletionItem
import org.eclipse.lsp4j.CompletionItemKind
import org.eclipse.lsp4j.CompletionList
import org.eclipse.lsp4j.CompletionOptions
import org.eclipse.lsp4j.CompletionParams
import org.eclipse.lsp4j.DidChangeConfigurationParams
import org.eclipse.lsp4j.DidChangeTextDocumentParams
import org.eclipse.lsp4j.DidChangeWatchedFilesParams
import org.eclipse.lsp4j.DidCloseTextDocumentParams
import org.eclipse.lsp4j.DidOpenTextDocumentParams
import org.eclipse.lsp4j.DidSaveTextDocumentParams
import org.eclipse.lsp4j.InitializeParams
import org.eclipse.lsp4j.InitializeResult
import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.PublishDiagnosticsParams
import org.eclipse.lsp4j.ServerCapabilities
import org.eclipse.lsp4j.TextDocumentSyncKind
import org.eclipse.lsp4j.jsonrpc.messages.Either
import org.eclipse.lsp4j.services.LanguageClient
import org.eclipse.lsp4j.services.LanguageClientAware
import org.eclipse.lsp4j.services.LanguageServer
import org.eclipse.lsp4j.services.TextDocumentService
import org.eclipse.lsp4j.services.WorkspaceService
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap

class MythscapeLanguageServer : LanguageServer, LanguageClientAware {

    private var client: LanguageClient? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val openDocuments = ConcurrentHashMap<String, String>()

    override fun connect(client: LanguageClient) {
        this.client = client
    }

    override fun initialize(params: InitializeParams?): CompletableFuture<InitializeResult?>? {
        val capabilities = ServerCapabilities().apply {
            textDocumentSync = Either.forLeft(TextDocumentSyncKind.Full)
            completionProvider = CompletionOptions(true, listOf("/", "@", "."))
        }
        return CompletableFuture.completedFuture(InitializeResult(capabilities))
    }

    override fun getTextDocumentService(): TextDocumentService = object : TextDocumentService {
        override fun didOpen(params: DidOpenTextDocumentParams?) {
            val doc = params?.textDocument ?: return
            val uri = doc.uri ?: return
            val text = doc.text.orEmpty()

            openDocuments[uri] = text
            validateAndPublish(uri, text)
        }

        override fun didChange(params: DidChangeTextDocumentParams?) {
            val uri = params?.textDocument?.uri ?: return
            val updatedText = params.contentChanges?.firstOrNull()?.text ?: return

            openDocuments[uri] = updatedText
            validateAndPublish(uri, updatedText)
        }

        override fun completion(position: CompletionParams?): CompletableFuture<Either<List<CompletionItem?>?, CompletionList?>?> {
            return scope.future {
                val uri = position?.textDocument?.uri ?: return@future Either.forLeft(emptyList())
                val pos = position.position ?: Position(0, 0)
                val currentText = openDocuments[uri].orEmpty()

                val items: List<CompletionItem?> = getCompletionItems(currentText, pos)
                Either.forLeft(items)
            }
        }

        override fun didClose(params: DidCloseTextDocumentParams?) {
            params?.also {
                openDocuments.remove(it.textDocument.uri)
            }
        }

        override fun didSave(params: DidSaveTextDocumentParams?) {}
    }

    override fun getWorkspaceService(): WorkspaceService = object : WorkspaceService {
        override fun didChangeConfiguration(params: DidChangeConfigurationParams?) {}

        override fun didChangeWatchedFiles(params: DidChangeWatchedFilesParams?) {}
    }

    override fun shutdown(): CompletableFuture<in Any>? = CompletableFuture.completedFuture(null)

    override fun exit() {}

    private fun validateAndPublish(uri: String, text: String) {
        scope.launch {
            val diagnostics = KotlinDslAnalyzer.analyzeDiagnostics(text)
            client?.publishDiagnostics(PublishDiagnosticsParams(uri, diagnostics))
        }
    }

    private fun getCompletionItems(text: String, pos: Position): List<CompletionItem> {
        return listOf(
            CompletionItem("roll").apply {
                kind = CompletionItemKind.Function
                detail = "Mythscape DSL: roll(dice: String)"
                insertText = "roll(\"1d20\")"
            },
            CompletionItem("npc").apply {
                kind = CompletionItemKind.Snippet
                detail = "Define an NPC block"
                insertText = "npc(\"Name\") {\n \n}"
            }
        )
    }
}