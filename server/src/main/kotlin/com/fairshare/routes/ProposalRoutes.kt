package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.ProposalRepository
import com.fairshare.service.SettlementService
import com.fairshare.shared.model.CreateProposalRequest
import com.fairshare.shared.model.ExecutionType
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

                val fundingDeadline = Instant.parse(request.fundingDeadline)

                if (request.executionType == ExecutionType.OPEN_BID) {
                    val rawBidding = request.biddingDeadline
                    val rawVoting = request.votingDeadline
                    if (rawBidding == null || rawVoting == null) {
                        return@post call.respond(HttpStatusCode.BadRequest,
                            mapOf("error" to "OPEN_BID requires biddingDeadline and votingDeadline"))
                    }
                    val biddingDeadline = Instant.parse(rawBidding)
                    val votingDeadline = Instant.parse(rawVoting)
                    if (biddingDeadline <= fundingDeadline) {
                        return@post call.respond(HttpStatusCode.BadRequest,
                            mapOf("error" to "biddingDeadline must be after fundingDeadline"))
                    }
                    if (votingDeadline <= biddingDeadline) {
                        return@post call.respond(HttpStatusCode.BadRequest,
                            mapOf("error" to "votingDeadline must be after biddingDeadline"))
                    }
                }

                val proposal = proposalRepository.create(
                    issueId = issueId, title = request.title, description = request.description,
                    fundingDeadline = fundingDeadline, creatorId = userId,
                    executionType = request.executionType,
                    biddingDeadline = request.biddingDeadline?.let { Instant.parse(it) },
                    votingDeadline = request.votingDeadline?.let { Instant.parse(it) },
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
