package com.peanut.backend.routes

import com.peanut.backend.models.Role
import com.peanut.backend.plugins.requireRole
import com.peanut.backend.service.ReportService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.reportRoutes(reportService: ReportService) {
    authenticate("auth-jwt") {
        route("/api/v1/reports") {

            get("/contract/{id}") {
                val principal = call.requireRole(Role.ADMIN)
                val contractId = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing contract id")
                val csvContent = reportService.generateContractReportCsv(contractId, principal.userId)
                call.respondText(csvContent, ContentType.Text.CSV, HttpStatusCode.OK)
            }
        }
    }
}
