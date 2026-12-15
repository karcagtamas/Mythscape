package eu.karcags.mythscape.data.note

import eu.karcags.mythscape.core.dtos.notes.NoteTreeDTO

data class NoteWorkspaceState(
    val campaignId: Int = 0,
    val isSidebarVisible: Boolean = true,
    val tree: List<NoteTreeDTO> = emptyList(),
    val items: List<NoteWorkspaceItem> = emptyList(),
    val openTabs: List<NoteTab> = emptyList(),
    val activeNoteId: Int? = null,
    val isLoading: Boolean = false
) {
    val activeTab: NoteTab?
        get() = openTabs.find { it.noteId == activeNoteId }
}