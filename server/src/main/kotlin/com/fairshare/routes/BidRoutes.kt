package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.BidRepository
import com.fairshare.service.BiddingService
import com.fairshare.shared.model.*
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.bidRoutes(bidRepository: BidRepository, biddingService: BiddingService) {
    authenticate("auth-jwt") {
        route("/proposals/{proposalId}/bids") {
            get {
                val proposalId = UUID.fromString(call.parameters["proposalId"])
                call.respond(bidRepository.findByProposal(proposalId))
            }
            post {
                val userId = UUID.fromString(call.principal<JWTPrincipal>()!!.userId())
                val proposalId = UUID.fromString(call.parameters["proposalId"])
                val request = call.receive<CreateBidRequest>()
                try {
                    val bid = biddingService.submitBid(
                        proposalId, userId,
                        UUID.fromString(request.contractorId),
                        request.amount, request.description,
                    )
                    call.respond(HttpStatusCode.Created, bid)
                } catch (e: IllegalArgumentException) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Bad request")))
                } catch (e: IllegalStateException) {
                    call.respond(HttpStatusCode.Conflict, mapOf("error" to (e.message ?: "Conflict")))
                }
            }
        }

        put("/bids/{bidId}") {
            val userId = UUID.fromString(call.principal<JWTPrincipal>()!!.userId())
            val bidId = UUID.fromString(call.parameters["bidId"])
            val request = call.receive<UpdateBidRequest>()
            try {
                val bid = biddingService.updateBid(bidId, userId, request.amount, request.description)
                call.respond(bid)
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Bad request")))
            } catch (e: IllegalStateException) {
                call.respond(HttpStatusCode.Conflict, mapOf("error" to (e.message ?: "Conflict")))
            }
        }

        post("/proposals/{proposalId}/vote") {
            val userId = UUID.fromString(call.principal<JWTPrincipal>()!!.userId())
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val request = call.receive<VoteBidRequest>()
            try {
                val vote = biddingService.vote(proposalId, userId, UUID.fromString(request.bidId))
                call.respond(HttpStatusCode.Created, vote)
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Bad request")))
            }
        }

        post("/proposals/{proposalId}/select-bid") {
            val userId = UUID.fromString(call.principal<JWTPrincipal>()!!.userId())
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            val request = call.receive<SelectBidRequest>()
            try {
                val bid = biddingService.selectBid(proposalId, userId, UUID.fromString(request.bidId))
                call.respond(bid)
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Bad request")))
            }
        }

        post("/proposals/{proposalId}/complete") {
            val userId = UUID.fromString(call.principal<JWTPrincipal>()!!.userId())
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            try {
                biddingService.completeProposal(proposalId, userId)
                call.respond(mapOf("status" to "completed"))
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Bad request")))
            }
        }

        post("/proposals/{proposalId}/cancel") {
            val userId = UUID.fromString(call.principal<JWTPrincipal>()!!.userId())
            val proposalId = UUID.fromString(call.parameters["proposalId"])
            try {
                biddingService.cancelProposal(proposalId, userId)
                call.respond(mapOf("status" to "cancelled"))
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to (e.message ?: "Bad request")))
            }
        }
    }
}
