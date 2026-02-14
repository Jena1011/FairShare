package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.PledgeRepository
import com.fairshare.repository.ProposalRepository
import com.fairshare.shared.model.*
import com.fairshare.shared.settlement.PledgeInput
import com.fairshare.shared.settlement.SettlementEngine
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.pledgeRoutes(pledgeRepository: PledgeRepository, proposalRepository: ProposalRepository) {
    authenticate("auth-jwt") {
        route("/proposals/{proposalId}/pledges") {
            post {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                val proposalId = UUID.fromString(call.parameters["proposalId"])
                val request = call.receive<CreatePledgeRequest>()
                val proposal = proposalRepository.findById(proposalId)
                    ?: return@post call.respond(HttpStatusCode.NotFound, mapOf("error" to "Proposal not found"))
                if (proposal.status != ProposalStatus.FUNDING)
                    return@post call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Proposal is no longer accepting pledges"))
                val existing = pledgeRepository.findByUserAndProposal(userId, proposalId)
                if (existing != null)
                    return@post call.respond(HttpStatusCode.Conflict, mapOf("error" to "Already pledged. Use PUT to update."))
                val pledge = pledgeRepository.create(proposalId, userId, request.budgetCap, request.personalCap)
                call.respond(HttpStatusCode.Created, pledge)
            }
            put("/{pledgeId}") {
                val pledgeId = UUID.fromString(call.parameters["pledgeId"])
                val request = call.receive<UpdatePledgeRequest>()
                val updated = pledgeRepository.update(pledgeId, request.budgetCap, request.personalCap)
                if (updated) call.respond(HttpStatusCode.OK, mapOf("message" to "Updated"))
                else call.respond(HttpStatusCode.NotFound, mapOf("error" to "Pledge not found"))
            }
        }
        get("/proposals/{proposalId}/status") {
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val proposal = proposalRepository.findById(proposalId)
                ?: return@get call.respond(HttpStatusCode.NotFound, mapOf("error" to "Proposal not found"))
            val pledges = pledgeRepository.findByProposal(proposalId)
            val inputs = pledges.map { PledgeInput(it.id, it.budgetCap, it.personalCap) }
            val estimated = if (inputs.isNotEmpty()) {
                val result = SettlementEngine.settle(inputs)
                val iqrMean = SettlementEngine.calculateIqrMean(inputs.map { it.budgetCap })
                ProposalStatusDto(proposalId.toString(), proposal.status, pledges.size, result.totalRaised, iqrMean)
            } else {
                ProposalStatusDto(proposalId.toString(), proposal.status, 0, 0, 0)
            }
            call.respond(estimated)
        }
    }
}
