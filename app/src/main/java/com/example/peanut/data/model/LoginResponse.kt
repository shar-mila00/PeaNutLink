
package com.example.peanut.data.model

data class LoginResponse(
    val success: Boolean,
    val message: String,
    val token: String? = null,
    val expires_at: String? = null,
    val user: User? = null
)

data class User(
    val id: Int,
    val full_name: String,
    val email: String,
    val role: String,
    val phone: String?
)
