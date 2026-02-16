package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class PledgeDto(
    val id: String,
    val proposalId: String,
    val userId: String,
    val budgetCap: Long,
    val personalCap: Long,
    val actualAmount: Long? = null,
    val createdAt: String,
    val proposalTitle: String? = null,
)
