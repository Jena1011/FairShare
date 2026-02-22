package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class CreateIssueRequest(
    val title: String,
    val description: String,
    val tags: List<String> = emptyList(),
)

@Serializable
data class CreateProposalRequest(
    val title: String,
    val description: String,
    val fundingDeadline: String,
    val executionType: ExecutionType = ExecutionType.PLATFORM_MANAGED,
    val biddingDeadline: String? = null,
    val votingDeadline: String? = null,
)

@Serializable
data class CreatePledgeRequest(
    val budgetCap: Long,
    val personalCap: Long,
)

@Serializable
data class UpdatePledgeRequest(
    val budgetCap: Long,
    val personalCap: Long,
)

@Serializable
data class SettlementResultDto(
    val proposalId: String,
    val status: ProposalStatus,
    val totalRaised: Long,
    val threshold: Long,
    val pledgeResults: List<PledgeResultDto>,
)

@Serializable
data class PledgeResultDto(
    val pledgeId: String,
    val userId: String,
    val budgetCap: Long,
    val personalCap: Long,
    val actualAmount: Long,
)

@Serializable
data class ProposalStatusDto(
    val proposalId: String,
    val status: ProposalStatus,
    val supporterCount: Int,
    val estimatedTotal: Long,
    val iqrThreshold: Long,
)

// --- Bidding system request/response DTOs ---

@Serializable
data class CreateContractorRequest(
    val displayName: String,
    val type: ContractorType,
    val description: String = "",
)

@Serializable
data class UpdateContractorRequest(
    val displayName: String? = null,
    val description: String? = null,
)

@Serializable
data class CreateBidRequest(
    val contractorId: String,
    val amount: Long,
    val description: String,
)

@Serializable
data class UpdateBidRequest(
    val amount: Long? = null,
    val description: String? = null,
)

@Serializable
data class VoteBidRequest(
    val bidId: String,
)

@Serializable
data class SelectBidRequest(
    val bidId: String,
)

@Serializable
data class BiddingResultDto(
    val proposalId: String,
    val selectedBidId: String?,
    val bids: List<BidDto>,
)
