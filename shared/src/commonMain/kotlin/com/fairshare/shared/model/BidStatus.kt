package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class BidStatus {
    PENDING, SELECTED, REJECTED, WITHDRAWN
}
