package com.fairshare.repository

import com.fairshare.db.Pledges
import com.fairshare.db.Proposals
import com.fairshare.shared.model.ExecutionType
import com.fairshare.shared.model.ProposalDto
import com.fairshare.shared.model.ProposalStatus
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*

class ProposalRepository {
    fun findByIssue(issueId: UUID): List<ProposalDto> = transaction {
        Proposals.selectAll().where { Proposals.issueId eq issueId }
            .orderBy(Proposals.createdAt, SortOrder.DESC).map { it.toProposalDto() }
    }

    fun findById(id: UUID): ProposalDto? = transaction {
        Proposals.selectAll().where { Proposals.id eq id }.map { it.toProposalDto() }.singleOrNull()
    }

    fun create(
        issueId: UUID,
        title: String,
        description: String,
        fundingDeadline: Instant,
        creatorId: UUID,
        executionType: ExecutionType = ExecutionType.PLATFORM_MANAGED,
        biddingDeadline: Instant? = null,
        votingDeadline: Instant? = null,
    ): ProposalDto = transaction {
        val newId = UUID.randomUUID()
        val now = Clock.System.now()
        Proposals.insert {
            it[id] = newId; it[Proposals.issueId] = issueId; it[Proposals.title] = title
            it[Proposals.description] = description; it[Proposals.fundingDeadline] = fundingDeadline
            it[Proposals.creatorId] = creatorId; it[status] = ProposalStatus.FUNDING.name
            it[Proposals.executionType] = executionType.name
            it[Proposals.biddingDeadline] = biddingDeadline
            it[Proposals.votingDeadline] = votingDeadline
            it[totalRaised] = null; it[createdAt] = now
        }
        ProposalDto(id = newId.toString(), issueId = issueId.toString(), title = title,
            description = description, fundingDeadline = fundingDeadline.toString(),
            creatorId = creatorId.toString(), status = ProposalStatus.FUNDING,
            executionType = executionType,
            biddingDeadline = biddingDeadline?.toString(),
            votingDeadline = votingDeadline?.toString(),
            createdAt = now.toString())
    }

    fun findExpiredFunding(): List<ProposalDto> = transaction {
        val now = Clock.System.now()
        Proposals.selectAll().where {
            (Proposals.status eq ProposalStatus.FUNDING.name) and (Proposals.fundingDeadline lessEq now)
        }.map { it.toProposalDto() }
    }

    fun updateStatus(id: UUID, status: ProposalStatus, totalRaised: Long?) = transaction {
        Proposals.update({ Proposals.id eq id }) {
            it[Proposals.status] = status.name; it[Proposals.totalRaised] = totalRaised
        }
    }

    fun findExpiredBidding(): List<ProposalDto> = transaction {
        val now = Clock.System.now()
        Proposals.selectAll().where {
            (Proposals.status eq ProposalStatus.BIDDING.name) and
                (Proposals.biddingDeadline.isNotNull()) and
                (Proposals.biddingDeadline lessEq now)
        }.map { it.toProposalDto() }
    }

    fun findExpiredVoting(): List<ProposalDto> = transaction {
        val now = Clock.System.now()
        Proposals.selectAll().where {
            (Proposals.status eq ProposalStatus.BIDDING.name) and
                (Proposals.votingDeadline.isNotNull()) and
                (Proposals.votingDeadline lessEq now)
        }.map { it.toProposalDto() }
    }

    fun findByCreator(creatorId: UUID): List<ProposalDto> = transaction {
        Proposals.selectAll().where { Proposals.creatorId eq creatorId }
            .orderBy(Proposals.createdAt, SortOrder.DESC).map { it.toProposalDto() }
    }

    private fun ResultRow.toProposalDto(): ProposalDto {
        val proposalId = this[Proposals.id]
        val supporterCount = Pledges.selectAll().where { Pledges.proposalId eq proposalId }.count().toInt()
        return ProposalDto(
            id = proposalId.toString(), issueId = this[Proposals.issueId].toString(),
            title = this[Proposals.title], description = this[Proposals.description],
            fundingDeadline = this[Proposals.fundingDeadline].toString(),
            creatorId = this[Proposals.creatorId].toString(),
            status = ProposalStatus.valueOf(this[Proposals.status]),
            executionType = ExecutionType.valueOf(this[Proposals.executionType]),
            biddingDeadline = this[Proposals.biddingDeadline]?.toString(),
            votingDeadline = this[Proposals.votingDeadline]?.toString(),
            totalRaised = this[Proposals.totalRaised], createdAt = this[Proposals.createdAt].toString(),
            supporterCount = supporterCount,
        )
    }
}
