package com.fairshare.repository

import com.fairshare.db.BidVotes
import com.fairshare.db.Bids
import com.fairshare.db.Contractors
import com.fairshare.shared.model.BidDto
import com.fairshare.shared.model.BidStatus
import kotlinx.datetime.Clock
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class BidRepository {

    fun findByProposal(proposalId: UUID): List<BidDto> = transaction {
        (Bids innerJoin Contractors)
            .selectAll().where { Bids.proposalId eq proposalId }
            .orderBy(Bids.createdAt, SortOrder.ASC)
            .map { it.toBidDtoWithContractor() }
    }

    fun findById(id: UUID): BidDto? = transaction {
        (Bids innerJoin Contractors)
            .selectAll().where { Bids.id eq id }
            .singleOrNull()?.toBidDtoWithContractor()
    }

    fun findByContractorAndProposal(contractorId: UUID, proposalId: UUID): BidDto? = transaction {
        (Bids innerJoin Contractors)
            .selectAll().where {
                (Bids.contractorId eq contractorId) and (Bids.proposalId eq proposalId)
            }.singleOrNull()?.toBidDtoWithContractor()
    }

    fun create(proposalId: UUID, contractorId: UUID, amount: Long, description: String): BidDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()
        Bids.insert {
            it[id] = newId
            it[Bids.proposalId] = proposalId
            it[Bids.contractorId] = contractorId
            it[Bids.amount] = amount
            it[Bids.description] = description
            it[status] = BidStatus.PENDING.name
            it[createdAt] = now
        }
        // Re-read with JOIN to include contractor info
        findById(newId)!!
    }

    fun update(id: UUID, amount: Long, description: String): Boolean = transaction {
        Bids.update({ Bids.id eq id }) {
            it[Bids.amount] = amount
            it[Bids.description] = description
        } > 0
    }

    fun updateStatus(id: UUID, status: BidStatus) = transaction {
        Bids.update({ Bids.id eq id }) {
            it[Bids.status] = status.name
        }
    }

    fun rejectAllExcept(proposalId: UUID, selectedBidId: UUID) = transaction {
        Bids.update({
            (Bids.proposalId eq proposalId) and (Bids.id neq selectedBidId)
        }) {
            it[status] = BidStatus.REJECTED.name
        }
    }

    private fun ResultRow.toBidDtoWithContractor(): BidDto {
        val bidId = this[Bids.id]
        val voteCount = transaction {
            BidVotes.selectAll().where { BidVotes.bidId eq bidId }.count().toInt()
        }
        return BidDto(
            id = bidId.toString(),
            proposalId = this[Bids.proposalId].toString(),
            contractorId = this[Bids.contractorId].toString(),
            amount = this[Bids.amount],
            description = this[Bids.description],
            status = BidStatus.valueOf(this[Bids.status]),
            voteCount = voteCount,
            createdAt = this[Bids.createdAt].toString(),
            contractorDisplayName = this[Contractors.displayName],
            contractorType = this[Contractors.type],
        )
    }
}
