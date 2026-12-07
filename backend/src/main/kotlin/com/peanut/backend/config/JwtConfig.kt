package com.peanut.backend.config

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.peanut.backend.models.User
import io.ktor.server.config.*
import java.util.*

class JwtConfig(config: ApplicationConfig) {
    val secret: String = config.propertyOrNull("jwt.secret")?.getString() ?: "peanut-secret-key-super-secure-jwt-token-key-2025"
    val issuer: String = config.propertyOrNull("jwt.issuer")?.getString() ?: "http://0.0.0.0:8080/"
    val audience: String = config.propertyOrNull("jwt.audience")?.getString() ?: "http://0.0.0.0:8080/peanut"
    val realm: String = config.propertyOrNull("jwt.realm")?.getString() ?: "peanut app"

    private val algorithm: Algorithm = Algorithm.HMAC256(secret)

    val verifier: JWTVerifier = JWT.require(algorithm)
        .withIssuer(issuer)
        .withAudience(audience)
        .build()

    fun generateToken(user: User): String {
        val expirationTime = Date(System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000) // 30 days
        return JWT.create()
            .withSubject("Authentication")
            .withIssuer(issuer)
            .withAudience(audience)
            .withClaim("userId", user.id)
            .withClaim("role", user.role.name)
            .withClaim("email", user.email)
            .withExpiresAt(expirationTime)
            .sign(algorithm)
    }
}
