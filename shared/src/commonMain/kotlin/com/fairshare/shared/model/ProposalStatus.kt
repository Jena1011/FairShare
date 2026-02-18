package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProposalStatus {
    FUNDING, FUNDED, FUNDING_FAILED, BIDDING, EXECUTING, COMPLETED, CANCELLED
}
