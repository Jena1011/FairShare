package com.fairshare.routes

import com.fairshare.plugins.userId
import com.fairshare.repository.ContractorRepository
import com.fairshare.shared.model.CreateContractorRequest
import com.fairshare.shared.model.UpdateContractorRequest
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.*

fun Route.contractorRoutes(contractorRepository: ContractorRepository) {
    authenticate("auth-jwt") {
        route("/contractors") {
            post {
                val userId = UUID.fromString(call.principal<JWTPrincipal>()!!.userId())
                val request = call.receive<CreateContractorRequest>()
                if (request.displayName.isBlank()) {
                    return@post call.respond(HttpStatusCode.BadRequest, mapOf("error" to "displayName is required"))
                }
                val contractor = contractorRepository.create(
                    ownerId = userId,
                    type = request.type,
                    displayName = request.displayName,
                    description = request.description,
                )
                call.respond(HttpStatusCode.Created, contractor)
            }
            get("/me") {
                val userId = UUID.fromString(call.principal<JWTPrincipal>()!!.userId())
                call.respond(contractorRepository.findByOwner(userId))
            }
        }
        route("/contractors/{id}") {
            get {
                val id = UUID.fromString(call.parameters["id"])
                val contractor = contractorRepository.findById(id)
                    ?: return@get call.respond(HttpStatusCode.NotFound, mapOf("error" to "Contractor not found"))
                call.respond(contractor)
            }
            put {
                val id = UUID.fromString(call.parameters["id"])
                val userId = call.principal<JWTPrincipal>()!!.userId()
                val contractor = contractorRepository.findById(id)
                    ?: return@put call.respond(HttpStatusCode.NotFound, mapOf("error" to "Contractor not found"))
                if (contractor.userId != userId) {
                    return@put call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not owner"))
                }
                val request = call.receive<UpdateContractorRequest>()
                contractorRepository.update(
                    id,
                    displayName = request.displayName ?: contractor.displayName,
                    description = request.description ?: contractor.description,
                )
                call.respond(contractorRepository.findById(id)!!)
            }
        }
    }
}
