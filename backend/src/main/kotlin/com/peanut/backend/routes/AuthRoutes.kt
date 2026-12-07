package com.peanut.backend.routes

import com.peanut.backend.config.JwtConfig
import com.peanut.backend.models.AuthResponse
import com.peanut.backend.models.LoginRequest
import com.peanut.backend.models.RegisterRequest
import com.peanut.backend.models.toResponse
import com.peanut.backend.service.UserService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.authRoutes(userService: UserService, jwtConfig: JwtConfig) {
    route("/api/v1/auth") {

        // POST /api/v1/auth/register
        post("/register") {
            val request = call.receive<RegisterRequest>()
            val user = userService.registerUser(request)
            val token = jwtConfig.generateToken(user)
            call.respond(HttpStatusCode.Created, AuthResponse(token = token, user = user.toResponse()))
        }

        // POST /api/v1/auth/login
        post("/login") {
            val request = call.receive<LoginRequest>()
            val user = userService.loginUser(request)
            val token = jwtConfig.generateToken(user)
            call.respond(HttpStatusCode.OK, AuthResponse(token = token, user = user.toResponse()))
        }
    }
}
