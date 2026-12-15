package eu.karcags.mythscape.core.dtos.notes

import kotlinx.serialization.Serializable

@Serializable
data class NoteContentRequestDTO(
    val content: String,
)