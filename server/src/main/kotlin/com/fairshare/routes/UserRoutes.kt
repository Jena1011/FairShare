package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.*
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.userRoutes(
    userRepository: UserRepository, issueRepository: IssueRepository,
    proposalRepository: ProposalRepository, pledgeRepository: PledgeRepository,
) {
    authenticate("auth-jwt") {
        route("/users/me") {
            get {
                val principal = call.principal<JWTPrincipal>()!!
                val userId = UUID.fromString(principal.userId())
                val user = userRepository.findById(userId)
                    ?: return@get call.respond(HttpStatusCode.NotFound)
                call.respond(user)
            }
            get("/issues") {
                val principal = call.principal<JWTPrincipal>()!!
                call.respond(issueRepository.findByCreator(UUID.fromString(principal.userId())))
            }
            get("/proposals") {
                val principal = call.principal<JWTPrincipal>()!!
                call.respond(proposalRepository.findByCreator(UUID.fromString(principal.userId())))
            }
            get("/pledges") {
                val principal = call.principal<JWTPrincipal>()!!
                call.respond(pledgeRepository.findByUser(UUID.fromString(principal.userId())))
            }
        }
    }
}
