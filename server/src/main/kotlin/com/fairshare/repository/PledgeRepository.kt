package com.fairshare.repository

import com.fairshare.db.Pledges
import com.fairshare.db.Proposals
import com.fairshare.shared.model.PledgeDto
import kotlinx.datetime.Clock
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class PledgeRepository {
    fun findByProposal(proposalId: UUID): List<PledgeDto> = transaction {
        Pledges.selectAll().where { Pledges.proposalId eq proposalId }.map { it.toPledgeDto() }
    }

    fun findByUser(userId: UUID): List<PledgeDto> = transaction {
        (Pledges innerJoin Proposals)
            .select(Pledges.columns + Proposals.title)
            .where { Pledges.userId eq userId }
            .orderBy(Pledges.createdAt, SortOrder.DESC)
            .map { it.toPledgeDto(proposalTitle = it[Proposals.title]) }
    }

    fun findByUserAndProposal(userId: UUID, proposalId: UUID): PledgeDto? = transaction {
        Pledges.selectAll().where {
            (Pledges.userId eq userId) and (Pledges.proposalId eq proposalId)
        }.map { it.toPledgeDto() }.singleOrNull()
    }

    fun create(proposalId: UUID, userId: UUID, budgetCap: Long, personalCap: Long): PledgeDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()
        Pledges.insert {
            it[id] = newId; it[Pledges.proposalId] = proposalId; it[Pledges.userId] = userId
            it[Pledges.budgetCap] = budgetCap; it[Pledges.personalCap] = personalCap
            it[actualAmount] = null; it[createdAt] = now
        }
        PledgeDto(id = newId.toString(), proposalId = proposalId.toString(), userId = userId.toString(),
            budgetCap = budgetCap, personalCap = personalCap, createdAt = now.toString())
    }

    fun update(id: UUID, budgetCap: Long, personalCap: Long): Boolean = transaction {
        Pledges.update({ Pledges.id eq id }) {
            it[Pledges.budgetCap] = budgetCap; it[Pledges.personalCap] = personalCap
        } > 0
    }

    fun updateActualAmounts(amounts: Map<UUID, Long>) = transaction {
        amounts.forEach { (pledgeId, amount) ->
            Pledges.update({ Pledges.id eq pledgeId }) { it[actualAmount] = amount }
        }
    }

    private fun ResultRow.toPledgeDto(proposalTitle: String? = null) = PledgeDto(
        id = this[Pledges.id].toString(), proposalId = this[Pledges.proposalId].toString(),
        userId = this[Pledges.userId].toString(), budgetCap = this[Pledges.budgetCap],
        personalCap = this[Pledges.personalCap], actualAmount = this[Pledges.actualAmount],
        createdAt = this[Pledges.createdAt].toString(), proposalTitle = proposalTitle,
    )
}
