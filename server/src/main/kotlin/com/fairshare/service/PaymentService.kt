package com.fairshare.service

import java.util.*

data class PaymentResult(val success: Boolean, val transactionId: String?)

interface PaymentService {
    suspend fun charge(userId: UUID, amount: Long): PaymentResult
    suspend fun refund(userId: UUID, amount: Long): PaymentResult
}

class MockPaymentService : PaymentService {
    override suspend fun charge(userId: UUID, amount: Long) =
        PaymentResult(success = true, transactionId = "mock-${UUID.randomUUID()}")
    override suspend fun refund(userId: UUID, amount: Long) =
        PaymentResult(success = true, transactionId = "mock-refund-${UUID.randomUUID()}")
}
