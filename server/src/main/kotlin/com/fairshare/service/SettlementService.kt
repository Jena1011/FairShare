package com.fairshare.service

import com.fairshare.repository.PledgeRepository
import com.fairshare.repository.ProposalRepository
import com.fairshare.shared.model.ExecutionType
import com.fairshare.shared.model.ProposalStatus
import com.fairshare.shared.model.SettlementResultDto
import com.fairshare.shared.model.PledgeResultDto
import com.fairshare.shared.settlement.PledgeInput
import com.fairshare.shared.settlement.SettlementEngine
import java.util.*

class SettlementService(
    private val proposalRepository: ProposalRepository,
    private val pledgeRepository: PledgeRepository,
    private val paymentService: PaymentService,
) {
    fun settleProposal(proposalId: UUID): SettlementResultDto {
        val proposal = proposalRepository.findById(proposalId)
            ?: throw IllegalArgumentException("Proposal not found: $proposalId")
        if (proposal.status != ProposalStatus.FUNDING)
            throw IllegalStateException("Proposal already settled: ${proposal.status}")

        val pledges = pledgeRepository.findByProposal(proposalId)
        if (pledges.isEmpty()) {
            proposalRepository.updateStatus(proposalId, ProposalStatus.FUNDING_FAILED, 0L)
            return SettlementResultDto(proposalId = proposalId.toString(), status = ProposalStatus.FUNDING_FAILED,
                totalRaised = 0, threshold = 0, pledgeResults = emptyList())
        }

        val inputs = pledges.map { PledgeInput(id = it.id, budgetCap = it.budgetCap, personalCap = it.personalCap) }
        val result = SettlementEngine.settle(inputs)
        val iqrMean = SettlementEngine.calculateIqrMean(inputs.map { it.budgetCap })
        val success = result.totalRaised >= iqrMean
        // On success: PLATFORM_MANAGED → EXECUTING, OPEN_BID → BIDDING
        val status = if (success) {
            when (proposal.executionType) {
                ExecutionType.PLATFORM_MANAGED -> ProposalStatus.EXECUTING
                ExecutionType.OPEN_BID -> ProposalStatus.BIDDING
            }
        } else {
            ProposalStatus.FUNDING_FAILED
        }

        val pledgeResults = pledges.map { pledge ->
            val actualAmount = if (success) result.payments[pledge.id] ?: 0L else 0L
            PledgeResultDto(pledgeId = pledge.id, userId = pledge.userId, budgetCap = pledge.budgetCap,
                personalCap = pledge.personalCap, actualAmount = actualAmount)
        }

        val amountMap = pledges.associate {
            UUID.fromString(it.id) to (if (success) result.payments[it.id] ?: 0L else 0L)
        }
        pledgeRepository.updateActualAmounts(amountMap)
        proposalRepository.updateStatus(proposalId, status, if (success) result.totalRaised else 0L)

        return SettlementResultDto(proposalId = proposalId.toString(), status = status,
            totalRaised = if (success) result.totalRaised else 0L, threshold = iqrMean,
            pledgeResults = pledgeResults)
    }
}
