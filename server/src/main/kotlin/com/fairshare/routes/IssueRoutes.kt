package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.IssueRepository
import com.fairshare.shared.model.CreateIssueRequest
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.issueRoutes(issueRepository: IssueRepository) {
    route("/issues") {
        get {
            val offset = call.parameters["offset"]?.toLongOrNull() ?: 0
            val limit = call.parameters["limit"]?.toIntOrNull() ?: 20
            call.respond(issueRepository.findAll(offset, limit))
        }
        get("/{id}") {
            val id = UUID.fromString(call.parameters["id"])
            val issue = issueRepository.findById(id)
                ?: return@get call.respond(HttpStatusCode.NotFound, mapOf("error" to "Issue not found"))
            call.respond(issue)
        }
        authenticate("auth-jwt") {
            post {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                val request = call.receive<CreateIssueRequest>()
                val issue = issueRepository.create(
                    title = request.title, description = request.description,
                    tags = request.tags, creatorId = userId,
                )
                call.respond(HttpStatusCode.Created, issue)
            }
        }
    }
}
