package com.peanut.backend.plugins

import com.peanut.backend.config.JwtConfig
import com.peanut.backend.models.Role
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*

/**
 * Custom Principal storing authenticated user details extracted from JWT.
 */
data class UserPrincipal(
    val userId: String,
    val role: Role,
    val email: String
) : Principal

/**
 * Installs JWT Authentication plugin on Ktor application.
 */
fun Application.configureSecurity(jwtConfig: JwtConfig) {
    authentication {
        jwt("auth-jwt") {
            realm = jwtConfig.realm
            verifier(jwtConfig.verifier)
            validate { credential ->
                val userId = credential.payload.getClaim("userId").asString()
                val roleStr = credential.payload.getClaim("role").asString()
                val email = credential.payload.getClaim("email").asString() ?: ""

                if (!userId.isNullOrEmpty() && !roleStr.isNullOrEmpty()) {
                    try {
                        val role = Role.valueOf(roleStr)
                        UserPrincipal(userId = userId, role = role, email = email)
                    } catch (e: Exception) {
                        null
                    }
                } else null
            }
            challenge { _, _ ->
                throw ApiException(HttpStatusCode.Unauthorized, "Invalid or expired authorization token")
            }
        }
    }
}

/**
 * Helper to extract authenticated UserPrincipal from current call.
 */
fun ApplicationCall.getUserPrincipal(): UserPrincipal {
    return principal<UserPrincipal>()
        ?: throw ApiException(HttpStatusCode.Unauthorized, "Authentication required")
}

/**
 * Reusable role-guard helper function that verifies the authenticated user has one of the allowed roles.
 * Throws a 403 Forbidden ApiException if role check fails.
 */
fun ApplicationCall.requireRole(vararg allowedRoles: Role): UserPrincipal {
    val userPrincipal = getUserPrincipal()
    if (userPrincipal.role !in allowedRoles) {
        throw ApiException(
            HttpStatusCode.Forbidden,
            "Access denied: user role '${userPrincipal.role}' is not authorized for this resource"
        )
    }
    return userPrincipal
}
