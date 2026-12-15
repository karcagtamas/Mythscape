package eu.karcags.mythscape.core.dtos.notes

import kotlinx.serialization.Serializable

@Serializable
data class NoteRequestDTO(
    val campaignId: Int,
    val name: String,
    val content: String,
    val folderId: Int? = null,
)