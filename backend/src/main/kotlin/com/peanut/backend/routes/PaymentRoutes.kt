package com.peanut.backend.routes

import com.peanut.backend.models.*
import com.peanut.backend.plugins.getUserPrincipal
import com.peanut.backend.plugins.requireRole
import com.peanut.backend.service.PaymentService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.paymentRoutes(paymentService: PaymentService) {
    authenticate("auth-jwt") {
        route("/api/v1") {

            // --- PAYMENTS ---
            post("/payments") {
                val principal = call.requireRole(Role.ADMIN)
                val req = call.receive<CreatePaymentRequest>()
                val res = paymentService.createPayment(principal.userId, req)
                call.respond(HttpStatusCode.Created, res)
            }

            put("/payments/{id}/status") {
                val principal = call.requireRole(Role.ADMIN)
                val id = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing payment id")
                val req = call.receive<UpdatePaymentStatusRequest>()
                val res = paymentService.updatePaymentStatus(id, principal.userId, req.status)
                call.respond(HttpStatusCode.OK, res)
            }

            get("/payments") {
                val principal = call.requireRole(Role.ADMIN)
                val roleFilter = call.request.queryParameters["role"]
                val statusFilter = call.request.queryParameters["status"]
                val res = paymentService.getAdminPayments(principal.userId, roleFilter, statusFilter)
                call.respond(HttpStatusCode.OK, res)
            }

            get("/my/payments") {
                val principal = call.getUserPrincipal()
                val res = paymentService.getMyPayments(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- MONEY REQUESTS ---
            post("/money-requests") {
                val principal = call.requireRole(Role.FARMER)
                val req = call.receive<CreateMoneyRequest>()
                val res = paymentService.createMoneyRequest(principal.userId, req)
                call.respond(HttpStatusCode.Created, res)
            }

            get("/my/money-requests") {
                val principal = call.requireRole(Role.FARMER)
                val res = paymentService.getMyMoneyRequests(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            get("/money-requests") {
                val principal = call.requireRole(Role.ADMIN)
                val res = paymentService.getAdminMoneyRequests(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            put("/money-requests/{id}/status") {
                val principal = call.requireRole(Role.ADMIN)
                val id = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing request id")
                val req = call.receive<UpdateMoneyRequestStatus>()
                val res = paymentService.updateMoneyRequestStatus(id, principal.userId, req.status)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- RATINGS ---
            post("/ratings") {
                val principal = call.requireRole(Role.ADMIN)
                val req = call.receive<RatingRequest>()
                val res = paymentService.upsertRating(principal.userId, req)
                call.respond(HttpStatusCode.OK, res)
            }
        }
    }
}
