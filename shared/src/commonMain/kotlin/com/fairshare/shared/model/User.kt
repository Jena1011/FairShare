package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
    val provider: String,
)
