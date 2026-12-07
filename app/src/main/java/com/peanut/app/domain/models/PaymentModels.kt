package com.peanut.app.domain.models

import kotlinx.serialization.Serializable

@Serializable
enum class PaymentStatus {
    PENDING,
    APPROVED,
    PAID,
    REJECTED
}

@Serializable
enum class MoneyRequestStatus {
    PENDING,
    APPROVED,
    REJECTED
}

@Serializable
data class CreatePaymentRequest(
    val recipientId: String,
    val amount: Double,
    val note: String
)

@Serializable
data class UpdatePaymentStatusRequest(
    val status: PaymentStatus
)

@Serializable
data class PaymentResponse(
    val id: String,
    val recipientId: String,
    val recipientName: String,
    val recipientRole: Role,
    val adminId: String,
    val amount: Double,
    val note: String,
    val status: PaymentStatus,
    val createdAt: String
)

@Serializable
data class CreateMoneyRequest(
    val purpose: String,
    val amount: Double
)

@Serializable
data class UpdateMoneyRequestStatus(
    val status: MoneyRequestStatus
)

@Serializable
data class MoneyRequestResponse(
    val id: String,
    val farmerId: String,
    val farmerName: String,
    val adminId: String,
    val purpose: String,
    val amount: Double,
    val status: MoneyRequestStatus,
    val createdAt: String
)

@Serializable
data class RatingRequest(
    val targetUserId: String,
    val stars: Int
)

@Serializable
data class RatingResponse(
    val id: String,
    val adminId: String,
    val targetUserId: String,
    val stars: Int
)
