package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.ProposalRepository
import com.fairshare.service.SettlementService
import com.fairshare.shared.model.CreateProposalRequest
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.datetime.Instant
import java.util.*

fun Route.proposalRoutes(proposalRepository: ProposalRepository, settlementService: SettlementService) {
    route("/issues/{issueId}/proposals") {
        get {
            val issueId = UUID.fromString(call.parameters["issueId"])
            call.respond(proposalRepository.findByIssue(issueId))
        }
        authenticate("auth-jwt") {
            post {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                val issueId = UUID.fromString(call.parameters["issueId"])
                val request = call.receive<CreateProposalRequest>()
                val proposal = proposalRepository.create(
                    issueId = issueId, title = request.title, description = request.description,
                    deadline = Instant.parse(request.deadline), creatorId = userId,
                )
                call.respond(HttpStatusCode.Created, proposal)
            }
        }
    }
    route("/proposals/{id}") {
        get {
            val id = UUID.fromString(call.parameters["id"])
            val proposal = proposalRepository.findById(id)
                ?: return@get call.respond(HttpStatusCode.NotFound, mapOf("error" to "Proposal not found"))
            call.respond(proposal)
        }
        authenticate("auth-jwt") {
            post("/settle") {
                val id = UUID.fromString(call.parameters["id"])
                val result = settlementService.settleProposal(id)
                call.respond(result)
            }
        }
    }
}
