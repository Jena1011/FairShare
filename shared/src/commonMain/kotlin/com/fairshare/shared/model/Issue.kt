package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class IssueDto(
    val id: String,
    val title: String,
    val description: String,
    val tags: List<String>,
    val creatorId: String,
    val createdAt: String,
    val proposalCount: Int = 0,
    val totalSupporters: Int = 0,
)
