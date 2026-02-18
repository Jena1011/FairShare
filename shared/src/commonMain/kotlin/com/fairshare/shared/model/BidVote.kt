package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class BidVoteDto(
    val id: String,
    val bidId: String,
    val userId: String,
    val createdAt: String,
)
