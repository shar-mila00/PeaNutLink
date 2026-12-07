package com.peanut.app.domain.models

import kotlinx.serialization.Serializable

@Serializable
enum class Role {
    FARMER,
    ADMIN,
    STAFF,
    DRIVER
}

@Serializable
data class User(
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
data class AuthResponse(
    val token: String,
    val user: User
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

sealed interface Resource<out T> {
    data class Success<T>(val data: T) : Resource<T>
    data class Error(val message: String) : Resource<Nothing>
    object Loading : Resource<Nothing>
}
