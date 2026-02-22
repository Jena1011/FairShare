package com.fairshare.service

import com.fairshare.repository.*
import com.fairshare.shared.model.*
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import java.util.*

class BiddingService(
    private val bidRepository: BidRepository,
    private val bidVoteRepository: BidVoteRepository,
    private val proposalRepository: ProposalRepository,
    private val pledgeRepository: PledgeRepository,
    private val contractorRepository: ContractorRepository,
) {

    fun submitBid(proposalId: UUID, userId: UUID, contractorId: UUID, amount: Long, description: String): BidDto {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.BIDDING) { "Proposal is not in bidding phase" }
        require(proposal.creatorId != userId.toString()) { "Proposer cannot bid on own proposal" }
        requireDeadlineNotPassed(proposal.biddingDeadline, "Bidding deadline has passed")
        require(amount > 0) { "Amount must be positive" }
        proposal.totalRaised?.let { raised ->
            require(amount <= raised) { "Bid amount exceeds total raised ($raised)" }
        }

        val contractor = contractorRepository.findById(contractorId)
            ?: throw IllegalArgumentException("Contractor not found")
        require(contractor.userId == userId.toString()) { "Contractor does not belong to this user" }

        val existing = bidRepository.findByContractorAndProposal(contractorId, proposalId)
        require(existing == null) { "This contractor already has a bid for this proposal" }

        return bidRepository.create(proposalId, contractorId, amount, description)
    }

    fun updateBid(bidId: UUID, userId: UUID, amount: Long?, description: String?): BidDto {
        val bid = bidRepository.findById(bidId)
            ?: throw IllegalArgumentException("Bid not found")
        val contractor = contractorRepository.findById(UUID.fromString(bid.contractorId))
            ?: throw IllegalStateException("Contractor not found")
        require(contractor.userId == userId.toString()) { "Not authorized to update this bid" }

        val proposal = proposalRepository.findById(UUID.fromString(bid.proposalId))
            ?: throw IllegalStateException("Proposal not found")
        require(proposal.status == ProposalStatus.BIDDING) { "Proposal is not in bidding phase" }
        requireDeadlineNotPassed(proposal.biddingDeadline, "Bidding deadline has passed")

        val newAmount = amount ?: bid.amount
        val newDescription = description ?: bid.description
        require(newAmount > 0) { "Amount must be positive" }
        proposal.totalRaised?.let { raised ->
            require(newAmount <= raised) { "Bid amount exceeds total raised ($raised)" }
        }

        bidRepository.update(bidId, newAmount, newDescription)
        return bidRepository.findById(bidId)!!
    }

    fun vote(proposalId: UUID, userId: UUID, bidId: UUID): BidVoteDto {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.BIDDING) { "Proposal is not in bidding phase" }
        requireDeadlineNotPassed(proposal.votingDeadline, "Voting deadline has passed")

        val pledge = pledgeRepository.findByUserAndProposal(userId, proposalId)
        require(pledge != null) { "Only pledgers can vote" }

        val bid = bidRepository.findById(bidId)
            ?: throw IllegalArgumentException("Bid not found")
        require(bid.proposalId == proposalId.toString()) { "Bid does not belong to this proposal" }

        // Delete existing vote (if any) then create new one
        bidVoteRepository.deleteByVoterAndProposal(userId, proposalId)
        return bidVoteRepository.create(bidId, userId)
    }

    fun selectBid(proposalId: UUID, userId: UUID, bidId: UUID): BidDto {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.BIDDING) { "Proposal is not in bidding phase" }
        require(proposal.creatorId == userId.toString()) { "Only the proposer can select a bid" }

        val bid = bidRepository.findById(bidId)
            ?: throw IllegalArgumentException("Bid not found")
        require(bid.proposalId == proposalId.toString()) { "Bid does not belong to this proposal" }

        bidRepository.updateStatus(bidId, BidStatus.SELECTED)
        bidRepository.rejectAllExcept(proposalId, bidId)
        proposalRepository.updateStatus(proposalId, ProposalStatus.EXECUTING, proposal.totalRaised)

        return bidRepository.findById(bidId)!!
    }

    fun tallyVotes(proposalId: UUID): BiddingResultDto {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.BIDDING) { "Proposal is not in bidding phase" }

        val bids = bidRepository.findByProposal(proposalId)
        if (bids.isEmpty()) {
            return BiddingResultDto(proposalId = proposalId.toString(), selectedBidId = null, bids = bids)
        }

        val maxVotes = bids.maxOf { it.voteCount }
        val winners = bids.filter { it.voteCount == maxVotes && it.voteCount > 0 }

        val selectedBidId = if (winners.size == 1) {
            val winner = winners.first()
            bidRepository.updateStatus(UUID.fromString(winner.id), BidStatus.SELECTED)
            bidRepository.rejectAllExcept(proposalId, UUID.fromString(winner.id))
            proposalRepository.updateStatus(proposalId, ProposalStatus.EXECUTING, proposal.totalRaised)
            winner.id
        } else {
            // Tie or zero votes: leave in BIDDING for proposer manual selection
            null
        }

        val updatedBids = bidRepository.findByProposal(proposalId)
        return BiddingResultDto(proposalId = proposalId.toString(), selectedBidId = selectedBidId, bids = updatedBids)
    }

    fun completeProposal(proposalId: UUID, userId: UUID) {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.status == ProposalStatus.EXECUTING) { "Proposal is not in executing phase" }
        require(proposal.creatorId == userId.toString()) { "Only the proposer can complete the proposal" }

        proposalRepository.updateStatus(proposalId, ProposalStatus.COMPLETED, proposal.totalRaised)
    }

    fun cancelProposal(proposalId: UUID, userId: UUID) {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found")
        require(proposal.creatorId == userId.toString()) { "Only the proposer can cancel the proposal" }
        require(proposal.status != ProposalStatus.COMPLETED) { "Cannot cancel a completed proposal" }

        proposalRepository.updateStatus(proposalId, ProposalStatus.CANCELLED, proposal.totalRaised)
    }

    private fun requireDeadlineNotPassed(deadline: String?, message: String) {
        if (deadline != null) {
            val deadlineInstant = Instant.parse(deadline)
            require(Clock.System.now() < deadlineInstant) { message }
        }
    }
}
