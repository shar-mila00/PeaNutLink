package com.peanut.backend.service

import com.peanut.backend.db.DatabaseFactory.dbQuery
import com.peanut.backend.db.UsersTable
import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import io.ktor.http.*
import org.jetbrains.exposed.sql.*
import java.util.UUID

class UserService {

    private fun ResultRow.toUser(): User = User(
        id = this[UsersTable.id],
        role = this[UsersTable.role],
        name = this[UsersTable.name],
        email = this[UsersTable.email],
        phone = this[UsersTable.phone],
        passwordHash = this[UsersTable.passwordHash],
        profileImageUrl = this[UsersTable.profileImageUrl],
        ratingAverage = this[UsersTable.ratingAverage],
        ratingCount = this[UsersTable.ratingCount],
        fcmToken = this[UsersTable.fcmToken]
    )

    suspend fun registerUser(request: RegisterRequest): User = dbQuery {
        val trimmedEmail = request.email.trim().lowercase()
        val trimmedName = request.name.trim()
        val trimmedPhone = request.phone.trim()

        // Validation
        if (trimmedName.isBlank()) {
            throw ApiException(HttpStatusCode.BadRequest, "Name cannot be empty")
        }
        if (trimmedEmail.isBlank() || !trimmedEmail.contains("@")) {
            throw ApiException(HttpStatusCode.BadRequest, "Invalid email address format")
        }
        if (trimmedPhone.isBlank()) {
            throw ApiException(HttpStatusCode.BadRequest, "Phone number cannot be empty")
        }
        if (request.password.length < 6) {
            throw ApiException(HttpStatusCode.BadRequest, "Password must be at least 6 characters long")
        }

        // Check email uniqueness
        val existingUser = UsersTable.selectAll().where { UsersTable.email eq trimmedEmail }.firstOrNull()
        if (existingUser != null) {
            throw ApiException(HttpStatusCode.Conflict, "Email address is already registered")
        }

        val newId = UUID.randomUUID().toString()
        val hashedPassword = PasswordHasher.hashPassword(request.password)

        UsersTable.insert {
            it[id] = newId
            it[role] = request.role
            it[name] = trimmedName
            it[email] = trimmedEmail
            it[phone] = trimmedPhone
            it[passwordHash] = hashedPassword
            it[profileImageUrl] = null
            it[ratingAverage] = 0.0
            it[ratingCount] = 0
            it[fcmToken] = null
        }

        UsersTable.selectAll().where { UsersTable.id eq newId }.single().toUser()
    }

    suspend fun loginUser(request: LoginRequest): User = dbQuery {
        val trimmedEmail = request.email.trim().lowercase()

        if (trimmedEmail.isBlank() || request.password.isBlank()) {
            throw ApiException(HttpStatusCode.BadRequest, "Email and password are required")
        }

        val row = UsersTable.selectAll().where { UsersTable.email eq trimmedEmail }.firstOrNull()
            ?: throw ApiException(HttpStatusCode.Unauthorized, "Invalid email or password")

        val user = row.toUser()
        if (!PasswordHasher.verifyPassword(request.password, user.passwordHash)) {
            throw ApiException(HttpStatusCode.Unauthorized, "Invalid email or password")
        }

        user
    }

    suspend fun getUserById(userId: String): User? = dbQuery {
        UsersTable.selectAll().where { UsersTable.id eq userId }.firstOrNull()?.toUser()
    }

    suspend fun updateProfile(userId: String, request: UpdateProfileRequest): User = dbQuery {
        val trimmedName = request.name.trim()
        val trimmedPhone = request.phone.trim()

        if (trimmedName.isBlank()) {
            throw ApiException(HttpStatusCode.BadRequest, "Name cannot be empty")
        }
        if (trimmedPhone.isBlank()) {
            throw ApiException(HttpStatusCode.BadRequest, "Phone cannot be empty")
        }

        val updatedCount = UsersTable.update({ UsersTable.id eq userId }) {
            it[name] = trimmedName
            it[phone] = trimmedPhone
        }

        if (updatedCount == 0) {
            throw ApiException(HttpStatusCode.NotFound, "User not found")
        }

        UsersTable.selectAll().where { UsersTable.id eq userId }.single().toUser()
    }

    suspend fun updatePhotoUrl(userId: String, photoUrl: String): User = dbQuery {
        val updatedCount = UsersTable.update({ UsersTable.id eq userId }) {
            it[profileImageUrl] = photoUrl
        }

        if (updatedCount == 0) {
            throw ApiException(HttpStatusCode.NotFound, "User not found")
        }

        UsersTable.selectAll().where { UsersTable.id eq userId }.single().toUser()
    }

    suspend fun updateFcmToken(userId: String, token: String): User = dbQuery {
        val updatedCount = UsersTable.update({ UsersTable.id eq userId }) {
            it[fcmToken] = token
        }

        if (updatedCount == 0) {
            throw ApiException(HttpStatusCode.NotFound, "User not found")
        }

        UsersTable.selectAll().where { UsersTable.id eq userId }.single().toUser()
    }
}
