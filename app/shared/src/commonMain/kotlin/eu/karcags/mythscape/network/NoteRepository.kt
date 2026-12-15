package eu.karcags.mythscape.network

import eu.karcags.mythscape.core.ServerResponse
import eu.karcags.mythscape.core.dtos.notes.NoteContentRequestDTO
import eu.karcags.mythscape.core.dtos.notes.NoteDTO
import eu.karcags.mythscape.core.dtos.notes.NoteDataDTO
import eu.karcags.mythscape.core.dtos.notes.NoteRequestDTO
import eu.karcags.mythscape.core.dtos.notes.NoteTreeDTO
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json

class NoteRepository(private val client: HttpClient) {

    suspend fun getTree(campaignId: Int): ServerResponse<List<NoteTreeDTO>> {
        val response = client.get("/api/notes/tree") {
            parameter("campaignId", campaignId)
        }
        return Json.decodeFromString(response.bodyAsText())
    }

    suspend fun create(dto: NoteRequestDTO): ServerResponse<NoteDTO> {
        val response = client.post("/api/notes") {
            setBody(dto)
        }
        return Json.decodeFromString(response.bodyAsText())
    }

    suspend fun getContent(noteId: Int): ServerResponse<NoteDataDTO> {
        val response = client.get("/api/notes/$noteId")
        return Json.decodeFromString(response.bodyAsText())
    }

    suspend fun syncContent(noteId: Int, dto: NoteContentRequestDTO): ServerResponse<Unit> {
        val response = client.put("/api/notes/$noteId/content") {
            setBody(dto)
        }
        return Json.decodeFromString(response.bodyAsText())
    }
}