package eu.karcags.mythscape.ui.components.main.note

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.karcags.mythscape.core.dtos.notes.NoteTreeDTO
import eu.karcags.mythscape.ui.components.common.HorizontalLine


@Composable
fun NoteTreeSidebar(
    nodes: List<NoteTreeDTO>,
    selectedNoteId: Int?,
    onSelectNote: (NoteTreeDTO) -> Unit,
    onCreateNote: () -> Unit,
    onCreateFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(230.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Campaign Archives",
                color = Color.Gray,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "+Note",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onCreateNote() }
                )
                Text(
                    text = "+Dir",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onCreateFolder() }
                )
            }
        }

        HorizontalLine(0.4f)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(nodes, key = { it.key }) { node ->
                NoteTreeItem(
                    node = node,
                    depth = 0,
                    selectedNoteId = selectedNoteId,
                    onSelectNote = onSelectNote,
                )
            }
        }
    }
}

@Composable
private fun NoteTreeItem(
    node: NoteTreeDTO,
    depth: Int,
    selectedNoteId: Int?,
    onSelectNote: (NoteTreeDTO) -> Unit,
) {
    var expanded by remember { mutableStateOf(true) }
    val isSelected = node.isNote && node.key.id == selectedNoteId

    Column(
        modifier = Modifier
            .fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(0.15f) else Color.Transparent,
                    shape = MaterialTheme.shapes.small,
                )
                .clickable {
                    if (node.isFolder) {
                        expanded = !expanded
                    } else {
                        onSelectNote(node)
                    }
                }
                .padding(start = (depth * 12 + 6).dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = when {
                    node.isFolder && expanded -> "▾"
                    node.isFolder -> "▸"
                    else -> "•"
                },
                color = if (node.isFolder) MaterialTheme.colorScheme.primary else Color.Gray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )

            Text(
                text = node.name,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                fontSize = 11.sp,
                fontWeight = if (node.isFolder || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
            )
        }

        if (node.isFolder && expanded) {
            node.children?.forEach { child ->
                NoteTreeItem(
                    node = child,
                    depth = depth + 1,
                    selectedNoteId = selectedNoteId,
                    onSelectNote = onSelectNote,
                )
            }
        }
    }
}