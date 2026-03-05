package com.fairshare.repository

import com.fairshare.db.BidVotes
import com.fairshare.db.Bids
import com.fairshare.shared.model.BidVoteDto
import kotlinx.datetime.Clock
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class BidVoteRepository {

    fun findByVoterAndProposal(userId: UUID, proposalId: UUID): BidVoteDto? = transaction {
        (BidVotes innerJoin Bids)
            .selectAll().where {
                (BidVotes.userId eq userId) and (Bids.proposalId eq proposalId)
            }.singleOrNull()?.toBidVoteDto()
    }

    fun create(bidId: UUID, userId: UUID): BidVoteDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()
        BidVotes.insert {
            it[id] = newId
            it[BidVotes.bidId] = bidId
            it[BidVotes.userId] = userId
            it[createdAt] = now
        }
        BidVoteDto(
            id = newId.toString(),
            bidId = bidId.toString(),
            userId = userId.toString(),
            createdAt = now.toString(),
        )
    }

    fun deleteByVoterAndProposal(userId: UUID, proposalId: UUID) = transaction {
        val bidIdsForProposal = Bids.selectAll().where { Bids.proposalId eq proposalId }
            .map { it[Bids.id] }
        BidVotes.deleteWhere {
            with(it) {
                (BidVotes.userId eq userId) and (BidVotes.bidId inList bidIdsForProposal)
            }
        }
    }

    private fun ResultRow.toBidVoteDto() = BidVoteDto(
        id = this[BidVotes.id].toString(),
        bidId = this[BidVotes.bidId].toString(),
        userId = this[BidVotes.userId].toString(),
        createdAt = this[BidVotes.createdAt].toString(),
    )
}
