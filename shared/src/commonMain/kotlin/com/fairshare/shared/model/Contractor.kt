package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class ContractorDto(
    val id: String,
    val userId: String,
    val displayName: String,
    val type: ContractorType,
    val description: String = "",
    val createdAt: String,
)
