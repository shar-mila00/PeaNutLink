package com.peanut.app.domain.models

import kotlinx.serialization.Serializable

@Serializable
enum class TransportStatus {
    PENDING,
    APPROVED,
    REJECTED,
    INCOMING,
    COMPLETED
}

@Serializable
data class CreateTransportRequest(
    val fieldId: String,
    val loadInfo: String
)

@Serializable
data class ApproveTransportRequest(
    val driverId: String
)

@Serializable
data class TransportResponse(
    val id: String,
    val requestedById: String,
    val requestedByName: String,
    val requestedByRole: Role,
    val fieldId: String,
    val fieldName: String,
    val adminId: String,
    val driverId: String?,
    val driverName: String?,
    val loadInfo: String,
    val status: TransportStatus,
    val createdAt: String
)
