package com.peanut.backend.routes

import com.peanut.backend.models.*
import com.peanut.backend.plugins.getUserPrincipal
import com.peanut.backend.plugins.requireRole
import com.peanut.backend.service.LoadService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.loadRoutes(loadService: LoadService) {
    authenticate("auth-jwt") {
        route("/api/v1") {

            // --- STAFF LOAD INTAKE ---
            post("/loads") {
                val principal = call.requireRole(Role.STAFF)
                val req = call.receive<CreateLoadRequest>()
                val res = loadService.createLoad(principal.userId, req)
                call.respond(HttpStatusCode.Created, res)
            }

            get("/my/loads") {
                val principal = call.requireRole(Role.STAFF)
                val res = loadService.getMyLoads(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            get("/transport/incoming") {
                val principal = call.requireRole(Role.STAFF)
                val res = loadService.getIncomingTransport(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- ADMIN STAFF & LOADS ---
            get("/staff") {
                val principal = call.requireRole(Role.ADMIN)
                val res = loadService.getAcceptedStaff(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            get("/loads") {
                val principal = call.requireRole(Role.ADMIN)
                val res = loadService.getAdminLoads(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }
        }
    }
}
