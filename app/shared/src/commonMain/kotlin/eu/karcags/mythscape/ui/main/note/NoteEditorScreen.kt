package eu.karcags.mythscape.ui.main.note

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.karcags.mythscape.core.dtos.campaigns.CampaignTagDTO
import eu.karcags.mythscape.core.dtos.notes.NoteTreeDTO
import eu.karcags.mythscape.data.note.NoteTab
import eu.karcags.mythscape.enums.EditorViewMode
import eu.karcags.mythscape.ui.components.editor.EditorHeader
import eu.karcags.mythscape.ui.components.editor.MythscapeCodeEditor
import eu.karcags.mythscape.ui.components.main.note.NotePreviewPane
import eu.karcags.mythscape.viewmodel.note.NoteEditorViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NoteEditorScreen(
    campaignId: Int,
    tab: NoteTab,
    tags: List<CampaignTagDTO>,
    onDraftChanged: (name: String, content: String, tagId: Int?) -> Unit,
    onNoteCreated: (oldDraftId: Int, createdId: Int, name: String, content: String) -> Unit,
    onNavigateToNote: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tree: List<NoteTreeDTO> = emptyList(),
    viewModel: NoteEditorViewModel = koinViewModel(),
) {
    LaunchedEffect(tab.noteId) {
        viewModel.bindTab(tab)
    }

    LaunchedEffect(tree) {
        viewModel.updateTreeSuggestions(tree)
    }

    val diagnostics by viewModel.diagnostics.collectAsState()
    val isLspConnected by viewModel.isLspConnected.collectAsState()

    val triggerSave = {
        viewModel.syncActiveNote(
            campaignId = campaignId,
            onDraftChanged = onDraftChanged,
            onNoteCreated = onNoteCreated
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        EditorHeader(
            title = viewModel.name,
            onTitleChange = { newTitle ->
                viewModel.updateTitle(newTitle, onDraftChanged)
            },
            tags = tags,
            selectedTagId = viewModel.selectedTagId,
            onTagSelect = { newTagId ->
                viewModel.updateTag(newTagId, onDraftChanged)
            },
            isDirty = viewModel.isDirty,
            viewMode = viewModel.viewMode,
            onViewModeChange = viewModel::updateViewMode,
            onSave = triggerSave,
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (viewModel.viewMode == EditorViewMode.Code || viewModel.viewMode == EditorViewMode.Split) {
                MythscapeCodeEditor(
                    value = viewModel.editorState,
                    onValueChange = { newValue ->
                        viewModel.onEditorValueChange(newValue, onDraftChanged)
                    },
                    onSaveShortcut = triggerSave,
                    lspCompletions = viewModel.lspSuggestions,
                    localSuggestions = viewModel.localSuggestions,
                    diagnostics = diagnostics,
                    isLspConnected = isLspConnected,
                    onRequestHover = viewModel::requestHover,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            if (viewModel.viewMode == EditorViewMode.Split) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outline),
                )
            }

            if (viewModel.viewMode == EditorViewMode.Preview || viewModel.viewMode == EditorViewMode.Split) {
                NotePreviewPane(
                    rawText = viewModel.editorState.text,
                    onWikiLinkClick = { linkName ->
                        viewModel.resolveNoteIdByName(linkName)?.let(onNavigateToNote)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
    }
}