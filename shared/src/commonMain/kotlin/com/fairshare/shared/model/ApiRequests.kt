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
    val deadline: String,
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
