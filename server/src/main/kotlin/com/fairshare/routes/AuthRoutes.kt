package com.fairshare.routes

import com.fairshare.plugins.JwtConfig
import com.fairshare.repository.UserRepository
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
data class OAuthLoginRequest(
    val provider: String,
    val providerId: String,
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
)

@Serializable
data class TokenResponse(val token: String, val userId: String)

@Serializable
data class DevLoginRequest(val name: String)

fun Route.authRoutes(userRepository: UserRepository) {
    route("/auth") {
        post("/login") {
            val request = call.receive<OAuthLoginRequest>()
            val existingUser = userRepository.findByProvider(request.provider, request.providerId)
            val user = existingUser ?: userRepository.create(
                name = request.name, email = request.email, avatarUrl = request.avatarUrl,
                provider = request.provider, providerId = request.providerId,
            )
            val token = JwtConfig.makeToken(user.id)
            call.respond(HttpStatusCode.OK, TokenResponse(token, user.id))
        }

        post("/dev-login") {
            val request = call.receive<DevLoginRequest>()
            if (request.name.isBlank()) {
                return@post call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Name must not be blank"))
            }
            val providerId = "dev-${request.name.lowercase()}"
            val email = "${request.name.lowercase()}@dev.fairshare"
            val existingUser = userRepository.findByProvider("dev", providerId)
            val user = existingUser ?: userRepository.create(
                name = request.name, email = email, avatarUrl = null,
                provider = "dev", providerId = providerId,
            )
            val token = JwtConfig.makeToken(user.id)
            call.respond(HttpStatusCode.OK, TokenResponse(token, user.id))
        }
    }
}
