package com.peanut.backend.routes

import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import com.peanut.backend.plugins.getUserPrincipal
import com.peanut.backend.plugins.requireRole
import com.peanut.backend.service.UserService
import io.ktor.http.*
import io.ktor.http.content.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.io.File
import java.util.UUID

fun Route.profileRoutes(userService: UserService, uploadDirPath: String) {
    authenticate("auth-jwt") {
        route("/api/v1/me") {

            // GET /api/v1/me
            get {
                val principal = call.getUserPrincipal()
                val user = userService.getUserById(principal.userId)
                    ?: throw ApiException(HttpStatusCode.NotFound, "User profile not found")
                call.respond(HttpStatusCode.OK, user.toResponse())
            }

            // PUT /api/v1/me (name, phone)
            put {
                val principal = call.getUserPrincipal()
                val request = call.receive<UpdateProfileRequest>()
                val updatedUser = userService.updateProfile(principal.userId, request)
                call.respond(HttpStatusCode.OK, updatedUser.toResponse())
            }

            // POST /api/v1/me/photo (multipart form data)
            post("/photo") {
                val principal = call.getUserPrincipal()
                val multipartData = call.receiveMultipart()
                var savedFileName: String? = null

                multipartData.forEachPart { part ->
                    if (part is PartData.FileItem) {
                        val originalName = part.originalFileName ?: "photo.jpg"
                        val extension = if (originalName.contains('.')) originalName.substringAfterLast('.') else "jpg"
                        val newFileName = "${UUID.randomUUID()}.$extension"

                        val uploadFolder = File(uploadDirPath)
                        if (!uploadFolder.exists()) {
                            uploadFolder.mkdirs()
                        }

                        val targetFile = File(uploadFolder, newFileName)
                        part.streamProvider().use { input ->
                            targetFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        savedFileName = newFileName
                    }
                    part.dispose()
                }

                if (savedFileName == null) {
                    throw ApiException(HttpStatusCode.BadRequest, "No image file uploaded in photo part")
                }

                val photoUrl = "/uploads/$savedFileName"
                val updatedUser = userService.updatePhotoUrl(principal.userId, photoUrl)
                call.respond(HttpStatusCode.OK, updatedUser.toResponse())
            }

            // PUT /api/v1/me/fcm-token
            put("/fcm-token") {
                val principal = call.getUserPrincipal()
                val request = call.receive<UpdateFcmTokenRequest>()
                if (request.fcmToken.isBlank()) {
                    throw ApiException(HttpStatusCode.BadRequest, "FCM token cannot be blank")
                }
                val updatedUser = userService.updateFcmToken(principal.userId, request.fcmToken.trim())
                call.respond(HttpStatusCode.OK, updatedUser.toResponse())
            }
        }

        // Role Guard Acceptance Test Endpoint: GET /api/v1/test/admin-only
        route("/api/v1/test") {
            get("/admin-only") {
                val principal = call.requireRole(Role.ADMIN)
                call.respond(HttpStatusCode.OK, MessageResponse(message = "Success: Admin access granted for user ${principal.email}"))
            }
        }
    }
}
