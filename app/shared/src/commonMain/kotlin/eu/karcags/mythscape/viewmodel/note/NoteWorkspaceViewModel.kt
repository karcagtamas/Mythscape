package eu.karcags.mythscape.viewmodel.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.karcags.mythscape.data.note.NoteTab
import eu.karcags.mythscape.data.note.NoteWorkspaceItem
import eu.karcags.mythscape.data.note.NoteWorkspaceState
import eu.karcags.mythscape.core.dtos.campaigns.CampaignTagDTO
import eu.karcags.mythscape.core.dtos.notes.NoteTreeDTO
import eu.karcags.mythscape.network.CampaignRepository
import eu.karcags.mythscape.network.NoteRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NoteWorkspaceViewModel(
    private val campaignRepository: CampaignRepository,
    private val noteRepository: NoteRepository,
) : ViewModel() {
    private val _campaignId = MutableStateFlow<Int?>(null)

    private val _state = MutableStateFlow(NoteWorkspaceState())
    val state: StateFlow<NoteWorkspaceState> = _state.asStateFlow()

    val tags: StateFlow<List<CampaignTagDTO>> = _campaignId
        .filterNotNull()
        .distinctUntilChanged()
        .map { id ->
            try {
                val res = campaignRepository.getCampaignTags(id)
                if (res.success && res.data != null) {
                    res.data.orEmpty()
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    currentCoroutineContext().ensureActive()
                }
                emptyList()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )
    private var nextDraftId = -1

    fun setCampaignId(campaignId: Int) {
        if (_campaignId.value == campaignId && _state.value.tree.isNotEmpty()) return
        _campaignId.value = campaignId
        _state.update { it.copy(campaignId = campaignId) }
        loadTree(campaignId)
    }

    fun loadTree(campaignId: Int = _state.value.campaignId) {
        if (campaignId == 0) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val res = noteRepository.getTree(campaignId)
                if (res.success && res.data != null) {
                    val treeData = res.data!!
                    val flatNotes = flattenNotes(treeData)
                    _state.update { it.copy(tree = treeData, items = flatNotes) }
                }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun toggleSidebar() {
        _state.update { it.copy(isSidebarVisible = !it.isSidebarVisible) }
    }

    fun openNote(note: NoteWorkspaceItem.Note) {
        val existingTab = _state.value.openTabs.find { it.noteId == note.id }
        if (existingTab != null) {
            _state.update { it.copy(activeNoteId = note.id) }
            return
        }

        viewModelScope.launch {
            val contentRes = noteRepository.getContent(note.id)
            val content = if (contentRes.success && contentRes.data != null) contentRes.data?.content ?: "" else ""

            val newTab = NoteTab(
                noteId = note.id,
                title = note.name,
                content = content,
                tagId = note.tagId,
                isDirty = false
            )

            _state.update { current ->
                current.copy(
                    openTabs = current.openTabs + newTab,
                    activeNoteId = note.id
                )
            }
        }
    }

    fun selectTab(noteId: Int) {
        _state.update { it.copy(activeNoteId = noteId) }
    }

    fun closeTab(noteId: Int) {
        _state.update { current ->
            val updatedTabs = current.openTabs.filterNot { it.noteId == noteId }
            val nextActive = if (current.activeNoteId == noteId) {
                updatedTabs.lastOrNull()?.noteId
            } else {
                current.activeNoteId
            }
            current.copy(openTabs = updatedTabs, activeNoteId = nextActive)
        }
    }

    fun createNewDraftTab() {
        val draftId = nextDraftId--
        val draftTab = NoteTab(
            noteId = draftId,
            title = "Untitled Note",
            content = "",
            tagId = null,
            isDirty = true
        )
        _state.update { current ->
            current.copy(
                openTabs = current.openTabs + draftTab,
                activeNoteId = draftId
            )
        }
    }

    fun syncTabDraft(noteId: Int, title: String, tagId: Int?, content: String) {
        _state.update { current ->
            val updatedTabs = current.openTabs.map { tab ->
                if (tab.noteId == noteId) {
                    tab.copy(title = title, tagId = tagId, content = content, isDirty = true)
                } else {
                    tab
                }
            }
            current.copy(openTabs = updatedTabs)
        }
    }

    fun promoteDraftTab(oldDraftId: Int, newNoteId: Int, title: String, content: String) {
        _state.update { current ->
            val updatedTabs = current.openTabs.map { tab ->
                if (tab.noteId == oldDraftId) {
                    tab.copy(noteId = newNoteId, title = title, content = content, isDirty = false)
                } else {
                    tab
                }
            }
            val nextActive = if (current.activeNoteId == oldDraftId) newNoteId else current.activeNoteId
            current.copy(openTabs = updatedTabs, activeNoteId = nextActive)
        }
        loadTree()
    }

    private fun flattenNotes(
        nodes: List<NoteTreeDTO>,
        parentId: Int? = null
    ): List<NoteWorkspaceItem.Note> {
        return nodes.flatMap { node ->
            val self = if (node.isNote) {
                listOf(
                    NoteWorkspaceItem.Note(
                        id = node.key.id,
                        name = node.name,
                        parentId = parentId,
                        tagId = null
                    )
                )
            } else {
                emptyList()
            }
            val childParentId = if (node.isFolder) node.key.id else parentId
            self + flattenNotes(node.children.orEmpty(), childParentId)
        }
    }
}