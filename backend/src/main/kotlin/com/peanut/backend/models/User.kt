package com.peanut.backend.models

import kotlinx.serialization.Serializable

/**
 * Core User entity and Data Transfer Objects (DTOs) for Auth & Profile operations.
 */

@Serializable
data class User(
    val id: String,
    val role: Role,
    val name: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val profileImageUrl: String? = null,
    val ratingAverage: Double = 0.0,
    val ratingCount: Int = 0,
    val fcmToken: String? = null
)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val phone: String,
    val password: String,
    val role: Role
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class UserResponse(
    val id: String,
    val role: Role,
    val name: String,
    val email: String,
    val phone: String,
    val profileImageUrl: String? = null,
    val ratingAverage: Double = 0.0,
    val ratingCount: Int = 0,
    val fcmToken: String? = null
)

fun User.toResponse(): UserResponse {
    return UserResponse(
        id = id,
        role = role,
        name = name,
        email = email,
        phone = phone,
        profileImageUrl = profileImageUrl,
        ratingAverage = ratingAverage,
        ratingCount = ratingCount,
        fcmToken = fcmToken
    )
}

@Serializable
data class AuthResponse(
    val token: String,
    val user: UserResponse
)

@Serializable
data class UpdateProfileRequest(
    val name: String,
    val phone: String
)

@Serializable
data class UpdateFcmTokenRequest(
    val fcmToken: String
)

@Serializable
data class ErrorResponse(
    val error: String
)

@Serializable
data class MessageResponse(
    val message: String
)
