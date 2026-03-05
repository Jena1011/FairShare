package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class BidDto(
    val id: String,
    val proposalId: String,
    val contractorId: String,
    val amount: Long,
    val description: String,
    val status: BidStatus = BidStatus.PENDING,
    val voteCount: Int = 0,
    val createdAt: String,
    val contractorDisplayName: String? = null,
    val contractorType: String? = null,
)
