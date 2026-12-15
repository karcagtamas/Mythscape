package eu.karcags.mythscape.modules.note.routes

import eu.karcags.mythscape.core.dtos.notes.NoteContentRequestDTO
import eu.karcags.mythscape.core.dtos.notes.NoteRequestDTO
import eu.karcags.mythscape.modules.campaign.dao.CampaignEntity
import eu.karcags.mythscape.modules.note.dao.FolderEntity
import eu.karcags.mythscape.modules.note.dao.NoteEntity
import eu.karcags.mythscape.utils.UserPrincipal
import eu.karcags.mythscape.utils.current
import eu.karcags.mythscape.utils.dbQuery
import eu.karcags.mythscape.utils.requireNonNull
import eu.karcags.mythscape.utils.required
import eu.karcags.mythscape.utils.wrapped
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.routing.*

fun Route.noteRoutes() {
    route("/notes") {
        get("/{id}") {
            val id = call.parameters["id"]?.toIntOrNull().requireNonNull()

            val note = dbQuery {
                NoteEntity.findById(id).required().dataDTO()
            }

            call.wrapped(note)
        }

        post {
            val dto = call.receive<NoteRequestDTO>()

            val data = dbQuery {
                val campaign = CampaignEntity.findById(dto.campaignId).required()
                val folder = dto.folderId?.let { FolderEntity.findById(it) }
                val principal = call.principal<UserPrincipal>().required()

                NoteEntity.new {
                    this.campaign = campaign
                    content = dto.content
                    name = dto.name
                    this.folder = folder
                    creator = principal.user
                    creation = current()
                    lastUpdate = current()
                }.dto()
            }

            call.wrapped(data)
        }

        get("/tree") {
            val id = call.parameters["campaignId"]?.toIntOrNull().requireNonNull()

            val tree = dbQuery {
                CampaignEntity.findById(id).required().treeDTO()
            }

            call.wrapped(tree)
        }

        get("/{id}/content") {
            val id = call.parameters["id"]?.toIntOrNull().requireNonNull()

            val data = dbQuery {
                NoteEntity.findById(id).required().dataDTO()
            }

            call.wrapped(data)
        }

        put("/{id}/content") {
            val id = call.parameters["id"]?.toIntOrNull().requireNonNull()
            val dto = call.receive<NoteContentRequestDTO>()

            dbQuery {
                NoteEntity.findByIdAndUpdate(id) {
                    it.content = dto.content
                    it.lastUpdate = current()
                }.required().dto()
            }

            call.wrapped(dto.content)
        }
    }
}