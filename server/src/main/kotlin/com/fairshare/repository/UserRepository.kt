package com.fairshare.repository

import com.fairshare.db.Users
import com.fairshare.shared.model.UserDto
import kotlinx.datetime.Clock
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class UserRepository {
    fun findById(id: UUID): UserDto? = transaction {
        Users.selectAll().where { Users.id eq id }.map { it.toUserDto() }.singleOrNull()
    }

    fun findByProvider(provider: String, providerId: String): UserDto? = transaction {
        Users.selectAll().where {
            (Users.provider eq provider) and (Users.providerId eq providerId)
        }.map { it.toUserDto() }.singleOrNull()
    }

    fun create(name: String, email: String, avatarUrl: String?, provider: String, providerId: String): UserDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()
        Users.insert {
            it[id] = newId; it[Users.name] = name; it[Users.email] = email
            it[Users.avatarUrl] = avatarUrl; it[Users.provider] = provider
            it[Users.providerId] = providerId; it[createdAt] = now
        }
        UserDto(id = newId.toString(), name = name, email = email, avatarUrl = avatarUrl, provider = provider)
    }

    private fun ResultRow.toUserDto() = UserDto(
        id = this[Users.id].toString(), name = this[Users.name],
        email = this[Users.email], avatarUrl = this[Users.avatarUrl], provider = this[Users.provider],
    )
}
