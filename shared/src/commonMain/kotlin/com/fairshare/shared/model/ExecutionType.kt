package com.fairshare.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExecutionType {
    PLATFORM_MANAGED, OPEN_BID
}
