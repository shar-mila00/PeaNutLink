package com.peanut.backend.routes

import com.peanut.backend.models.MessageResponse
import com.peanut.backend.plugins.getUserPrincipal
import com.peanut.backend.service.NotificationService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.notificationRoutes(notificationService: NotificationService) {
    authenticate("auth-jwt") {
        route("/api/v1") {

            get("/notifications") {
                val principal = call.getUserPrincipal()
                val res = notificationService.getNotifications(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            put("/notifications/{id}/read") {
                val principal = call.getUserPrincipal()
                val id = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing notification id")
                notificationService.markAsRead(id, principal.userId)
                call.respond(HttpStatusCode.OK, MessageResponse("Notification marked as read"))
            }
        }
    }
}
