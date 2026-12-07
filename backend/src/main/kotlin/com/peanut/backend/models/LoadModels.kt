package com.peanut.backend.models

import kotlinx.serialization.Serializable

@Serializable
data class CreateLoadRequest(
    val weightKg: Double,
    val moisturePct: Double,
    val grade: String,
    val fieldIds: List<String>,
    val transportRequestId: String? = null
)

@Serializable
data class LoadEntryResponse(
    val id: String,
    val staffId: String,
    val staffName: String,
    val transportRequestId: String?,
    val weightKg: Double,
    val moisturePct: Double,
    val grade: String,
    val createdAt: String,
    val fieldNames: List<String>
)

@Serializable
data class StaffWithLoadsResponse(
    val staff: UserResponse,
    val loads: List<LoadEntryResponse>
)
