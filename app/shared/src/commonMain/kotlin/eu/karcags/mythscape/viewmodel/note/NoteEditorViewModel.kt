package eu.karcags.mythscape.viewmodel.note

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.karcags.mythscape.core.dtos.notes.NoteContentRequestDTO
import eu.karcags.mythscape.core.dtos.notes.NoteRequestDTO
import eu.karcags.mythscape.core.dtos.notes.NoteTreeDTO
import eu.karcags.mythscape.data.note.NoteTab
import eu.karcags.mythscape.enums.EditorViewMode
import eu.karcags.mythscape.lsp.LspDiagnostic
import eu.karcags.mythscape.lsp.LspPosition
import eu.karcags.mythscape.lsp.MythscapeLspClient
import eu.karcags.mythscape.network.NoteRepository
import eu.karcags.mythscape.ui.components.editor.EditorPositionUtils
import eu.karcags.mythscape.ui.components.editor.SuggestionItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class NoteEditorViewModel(
    private val noteRepository: NoteRepository,
    private val lspClient: MythscapeLspClient,
) : ViewModel() {
    var activeNoteId by mutableStateOf<Int?>(null)
        private set

    var name by mutableStateOf("")
        private set

    var selectedTagId by mutableStateOf<Int?>(null)
        private set

    var editorState by mutableStateOf(TextFieldValue(""))
        private set

    var viewMode by mutableStateOf(EditorViewMode.Split)
        private set

    var isDirty by mutableStateOf(false)
        private set

    var lspSuggestions by mutableStateOf<List<SuggestionItem>>(emptyList())
        private set

    var localSuggestions by mutableStateOf<List<SuggestionItem>>(emptyList())
        private set

    private var noteIdByName: Map<String, Int> = emptyMap()
    private var originalContent: String = ""
    private var lspSyncJob: Job? = null

    val isLspConnected: StateFlow<Boolean> = lspClient.isConnected

    val diagnostics: StateFlow<List<LspDiagnostic>> = lspClient.diagnostics
        .map { map ->
            val uri = activeNoteId?.let(::noteUri) ?: return@map emptyList()
            map[uri].orEmpty()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun bindTab(tab: NoteTab) {
        if (activeNoteId == tab.noteId) return

        activeNoteId = tab.noteId
        name = tab.title
        selectedTagId = tab.tagId
        originalContent = tab.content
        editorState = TextFieldValue(tab.content)
        isDirty = tab.isDirty
        lspSuggestions = emptyList()

        lspClient.connect(viewModelScope)
        viewModelScope.launch {
            lspClient.didOpen(noteUri(tab.noteId), tab.content)
        }
    }

    fun updateTreeSuggestions(tree: List<NoteTreeDTO>) {
        val leaves = flattenNoteLeaves(tree)
        noteIdByName = leaves.associate { it.name.lowercase() to it.key.id }
        localSuggestions = leaves.map { node ->
            SuggestionItem(
                trigger = "@${node.name.replace(" ", "_")}",
                insertText = "[[${node.name}]]",
                description = "Link to note #${node.key.id}",
                category = "NOTE",
            )
        }
    }

    fun resolveNoteIdByName(name: String): Int? =
        noteIdByName[name.trim().lowercase()]

    fun updateViewMode(mode: EditorViewMode) {
        viewMode = mode
    }

    fun updateTitle(
        newTitle: String,
        onDraftChanged: (title: String, content: String, tagId: Int?) -> Unit,
    ) {
        name = newTitle
        isDirty = true
        onDraftChanged(newTitle, editorState.text, selectedTagId)
    }

    fun updateTag(
        newTagId: Int?,
        onDraftChanged: (title: String, content: String, tagId: Int?) -> Unit,
    ) {
        selectedTagId = newTagId
        isDirty = true
        onDraftChanged(name, editorState.text, newTagId)
    }

    fun onEditorValueChange(
        newValue: TextFieldValue,
        onDraftChanged: (title: String, content: String, tagId: Int?) -> Unit,
    ) {
        val textChanged = editorState.text != newValue.text
        editorState = newValue
        isDirty = newValue.text != originalContent

        if (textChanged) {
            onDraftChanged(name, newValue.text, selectedTagId)
        }

        val noteId = activeNoteId ?: return
        val uri = noteUri(noteId)

        lspSyncJob?.cancel()
        lspSyncJob = viewModelScope.launch {
            delay(200L.milliseconds)
            if (textChanged) {
                lspClient.didChange(uri, newValue.text)
            }
            val pos = EditorPositionUtils.offsetToPosition(newValue.text, newValue.selection.start)
            val completions = lspClient.requestCompletion(uri, pos.line, pos.character)
            lspSuggestions = completions.map { item ->
                SuggestionItem(
                    trigger = item.label,
                    insertText = item.insertText ?: item.label,
                    description = item.detail.orEmpty(),
                    category = "LSP",
                )
            }
        }
    }

    fun syncActiveNote(
        campaignId: Int,
        onDraftChanged: (name: String, content: String, tagId: Int?) -> Unit,
        onNoteCreated: (oldDraftId: Int, createdId: Int, name: String, content: String) -> Unit,
    ) {
        val currentId = activeNoteId ?: return
        val currentText = editorState.text
        onDraftChanged(name, currentText, selectedTagId)

        viewModelScope.launch {
            if (currentId < 0) {
                val res = noteRepository.create(
                    NoteRequestDTO(
                        campaignId = campaignId,
                        name = name.ifBlank { "Untitled Note" },
                        content = currentText,
                    )
                )
                val createdId = res.data?.id
                if (res.success && createdId != null) {
                    activeNoteId = createdId
                    originalContent = currentText
                    isDirty = false
                    lspClient.didOpen(noteUri(createdId), currentText)
                    onNoteCreated(currentId, createdId, name, currentText)
                }
            } else {
                val res = noteRepository.syncContent(currentId, NoteContentRequestDTO(content = currentText))
                if (res.success) {
                    originalContent = currentText
                    isDirty = editorState.text != currentText
                }
            }
        }
    }

    suspend fun requestHover(position: LspPosition): String? {
        val noteId = activeNoteId ?: return null
        return lspClient.requestHover(noteUri(noteId), position.line, position.character)?.contents?.value
    }

    private fun noteUri(noteId: Int): String = "mythscape://notes/$noteId.kts"

    private fun flattenNoteLeaves(nodes: List<NoteTreeDTO>): List<NoteTreeDTO> =
        nodes.flatMap { node ->
            val self = if (node.isNote) listOf(node) else emptyList()
            self + flattenNoteLeaves(node.children.orEmpty())
        }
}