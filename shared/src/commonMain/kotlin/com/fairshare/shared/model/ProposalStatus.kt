package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProposalStatus {
    FUNDING, SUCCESS, FAILED
}
