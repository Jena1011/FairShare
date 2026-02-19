package com.fairshare.repository

import com.fairshare.db.Contractors
import com.fairshare.shared.model.ContractorDto
import com.fairshare.shared.model.ContractorType
import kotlinx.datetime.Clock
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class ContractorRepository {

    fun findById(id: UUID): ContractorDto? = transaction {
        Contractors.selectAll().where { Contractors.id eq id }
            .singleOrNull()?.toContractorDto()
    }

    fun findByOwner(ownerId: UUID): List<ContractorDto> = transaction {
        Contractors.selectAll().where { Contractors.userId eq ownerId }
            .orderBy(Contractors.createdAt, SortOrder.DESC)
            .map { it.toContractorDto() }
    }

    fun create(ownerId: UUID, type: ContractorType, displayName: String, description: String): ContractorDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()
        Contractors.insert {
            it[id] = newId
            it[userId] = ownerId
            it[Contractors.type] = type.name
            it[Contractors.displayName] = displayName
            it[Contractors.description] = description
            it[createdAt] = now
        }
        ContractorDto(
            id = newId.toString(),
            userId = ownerId.toString(),
            displayName = displayName,
            type = type,
            description = description,
            createdAt = now.toString(),
        )
    }

    fun update(id: UUID, displayName: String, description: String): Boolean = transaction {
        Contractors.update({ Contractors.id eq id }) {
            it[Contractors.displayName] = displayName
            it[Contractors.description] = description
        } > 0
    }

    private fun ResultRow.toContractorDto() = ContractorDto(
        id = this[Contractors.id].toString(),
        userId = this[Contractors.userId].toString(),
        displayName = this[Contractors.displayName],
        type = ContractorType.valueOf(this[Contractors.type]),
        description = this[Contractors.description],
        createdAt = this[Contractors.createdAt].toString(),
    )
}
