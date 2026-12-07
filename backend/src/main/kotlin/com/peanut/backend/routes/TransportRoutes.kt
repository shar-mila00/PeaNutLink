package com.peanut.backend.routes

import com.peanut.backend.models.*
import com.peanut.backend.plugins.getUserPrincipal
import com.peanut.backend.plugins.requireRole
import com.peanut.backend.service.TransportService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.transportRoutes(transportService: TransportService) {
    authenticate("auth-jwt") {
        route("/api/v1") {

            // POST /api/v1/transport (Farmer or Staff)
            post("/transport") {
                val principal = call.getUserPrincipal()
                if (principal.role != Role.FARMER && principal.role != Role.STAFF) {
                    return@post call.respond(HttpStatusCode.Forbidden, "Only farmers and staff can create transport requests")
                }
                val req = call.receive<CreateTransportRequest>()
                val res = transportService.createRequest(principal.userId, principal.role, req)
                call.respond(HttpStatusCode.Created, res)
            }

            // GET /api/v1/my/transport
            get("/my/transport") {
                val principal = call.getUserPrincipal()
                val res = transportService.getMyRequests(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- ADMIN TRANSPORT ---
            get("/transport") {
                val principal = call.requireRole(Role.ADMIN)
                val statusFilter = call.request.queryParameters["status"]
                val res = transportService.getAdminRequests(principal.userId, statusFilter)
                call.respond(HttpStatusCode.OK, res)
            }

            get("/drivers/available") {
                call.requireRole(Role.ADMIN)
                val res = transportService.getAvailableDrivers()
                call.respond(HttpStatusCode.OK, res)
            }

            put("/transport/{id}/approve") {
                val principal = call.requireRole(Role.ADMIN)
                val id = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing id")
                val req = call.receive<ApproveTransportRequest>()
                val res = transportService.approveRequest(id, principal.userId, req.driverId)
                call.respond(HttpStatusCode.OK, res)
            }

            put("/transport/{id}/reject") {
                val principal = call.requireRole(Role.ADMIN)
                val id = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing id")
                val res = transportService.rejectRequest(id, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- DRIVER TRANSPORT ---
            get("/driver/transport") {
                val principal = call.requireRole(Role.DRIVER)
                val res = transportService.getDriverRequests(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            put("/transport/{id}/accept") {
                val principal = call.requireRole(Role.DRIVER)
                val id = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing id")
                val res = transportService.acceptRequest(id, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            put("/transport/{id}/decline") {
                val principal = call.requireRole(Role.DRIVER)
                val id = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing id")
                val res = transportService.declineRequest(id, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            put("/transport/{id}/complete") {
                val principal = call.requireRole(Role.DRIVER)
                val id = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing id")
                val res = transportService.completeRequest(id, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }
        }
    }
}
