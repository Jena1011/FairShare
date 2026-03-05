package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class ProposalDto(
    val id: String,
    val issueId: String,
    val title: String,
    val description: String,
    val fundingDeadline: String,
    val creatorId: String,
    val status: ProposalStatus,
    val executionType: ExecutionType = ExecutionType.PLATFORM_MANAGED,
    val biddingDeadline: String? = null,
    val votingDeadline: String? = null,
    val totalRaised: Long? = null,
    val createdAt: String,
    val supporterCount: Int = 0,
)
