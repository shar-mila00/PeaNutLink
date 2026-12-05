
package com.example.peanut.data.model

data class LoginRequest(
    val action: String = "login",
    val email: String,
    val password: String
)
