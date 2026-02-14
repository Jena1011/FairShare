package com.fairshare.repository

import com.fairshare.db.Issues
import com.fairshare.db.Pledges
import com.fairshare.db.Proposals
import com.fairshare.shared.model.IssueDto
import kotlinx.datetime.Clock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class IssueRepository {
    fun findAll(offset: Long = 0, limit: Int = 20): List<IssueDto> = transaction {
        Issues.selectAll().orderBy(Issues.createdAt, SortOrder.DESC)
            .limit(limit).offset(offset).map { it.toIssueDto() }
    }

    fun findById(id: UUID): IssueDto? = transaction {
        Issues.selectAll().where { Issues.id eq id }.map { it.toIssueDto() }.singleOrNull()
    }

    fun create(title: String, description: String, tags: List<String>, creatorId: UUID): IssueDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()
        Issues.insert {
            it[id] = newId; it[Issues.title] = title; it[Issues.description] = description
            it[Issues.tags] = Json.encodeToString(ListSerializer(String.serializer()), tags)
            it[Issues.creatorId] = creatorId; it[createdAt] = now
        }
        IssueDto(id = newId.toString(), title = title, description = description,
            tags = tags, creatorId = creatorId.toString(), createdAt = now.toString())
    }

    fun findByCreator(creatorId: UUID): List<IssueDto> = transaction {
        Issues.selectAll().where { Issues.creatorId eq creatorId }
            .orderBy(Issues.createdAt, SortOrder.DESC).map { it.toIssueDto() }
    }

    private fun ResultRow.toIssueDto(): IssueDto {
        val issueId = this[Issues.id]
        val proposalCount = Proposals.selectAll().where { Proposals.issueId eq issueId }.count().toInt()
        val totalSupporters = if (proposalCount > 0) {
            Pledges.innerJoin(Proposals).selectAll().where { Proposals.issueId eq issueId }
                .map { it[Pledges.userId] }.distinct().size
        } else 0
        return IssueDto(
            id = issueId.toString(), title = this[Issues.title], description = this[Issues.description],
            tags = try { Json.decodeFromString<List<String>>(this[Issues.tags]) } catch (_: Exception) { emptyList() },
            creatorId = this[Issues.creatorId].toString(), createdAt = this[Issues.createdAt].toString(),
            proposalCount = proposalCount, totalSupporters = totalSupporters,
        )
    }
}
