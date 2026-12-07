package com.peanut.backend.routes

import com.peanut.backend.models.*
import com.peanut.backend.plugins.getUserPrincipal
import com.peanut.backend.plugins.requireRole
import com.peanut.backend.service.ContractService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.contractRoutes(contractService: ContractService) {
    authenticate("auth-jwt") {

        // --- ADMIN CONTRACT & STAFF MANAGEMENT ---
        route("/api/v1") {

            // POST /api/v1/contracts
            post("/contracts") {
                val principal = call.requireRole(Role.ADMIN)
                val req = call.receive<CreateContractRequest>()
                val res = contractService.createContract(principal.userId, req)
                call.respond(HttpStatusCode.Created, res)
            }

            // GET /api/v1/contracts (Admin's contracts)
            get("/contracts") {
                val principal = call.requireRole(Role.ADMIN)
                val res = contractService.getAdminContracts(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // GET /api/v1/contracts/{id}/farmers
            get("/contracts/{id}/farmers") {
                val principal = call.requireRole(Role.ADMIN)
                val contractId = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing contract id")
                val res = contractService.getContractFarmers(contractId, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // GET /api/v1/contracts/{id}/farmers/available
            get("/contracts/{id}/farmers/available") {
                val principal = call.requireRole(Role.ADMIN)
                val contractId = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing contract id")
                val res = contractService.getAvailableFarmers(contractId, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // POST /api/v1/contracts/{id}/invite
            post("/contracts/{id}/invite") {
                val principal = call.requireRole(Role.ADMIN)
                val contractId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing contract id")
                val req = call.receive<InviteFarmersRequest>()
                contractService.inviteFarmers(contractId, principal.userId, req)
                call.respond(HttpStatusCode.OK, MessageResponse("Farmers invited successfully"))
            }

            // PUT /api/v1/contract-farmers/{id}/respond (Admin or Farmer response depending on role)
            put("/contract-farmers/{id}/respond") {
                val principal = call.getUserPrincipal()
                val cfId = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing id")
                val req = call.receive<RespondContractRequest>()

                if (principal.role == Role.ADMIN) {
                    contractService.adminRespondContractFarmer(cfId, principal.userId, req.status)
                } else if (principal.role == Role.FARMER) {
                    contractService.farmerRespondContract(cfId, principal.userId, req.status)
                } else {
                    return@put call.respond(HttpStatusCode.Forbidden, "Not authorized")
                }
                call.respond(HttpStatusCode.OK, MessageResponse("Response recorded successfully"))
            }

            // POST /api/v1/contract-farmers/{id}/renew (Admin approve renewal)
            post("/contract-farmers/{id}/renew") {
                val principal = call.requireRole(Role.ADMIN)
                val cfId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing id")
                val req = call.receive<RenewContractRequest>()
                contractService.approveRenewal(cfId, principal.userId, req.newEndDate)
                call.respond(HttpStatusCode.OK, MessageResponse("Contract renewed successfully"))
            }

            // GET /api/v1/staff/requests
            get("/staff/requests") {
                val principal = call.requireRole(Role.ADMIN)
                val res = contractService.getStaffRequests(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // PUT /api/v1/factory-staff/{id}/respond
            put("/factory-staff/{id}/respond") {
                val principal = call.requireRole(Role.ADMIN)
                val staffRecordId = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing id")
                val req = call.receive<RespondStaffRequest>()
                val res = contractService.respondStaffRequest(staffRecordId, principal.userId, req.status)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- FARMER CONTRACTS ---

            // GET /api/v1/my/contracts
            get("/my/contracts") {
                val principal = call.requireRole(Role.FARMER)
                val res = contractService.getFarmerContracts(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // POST /api/v1/contract-farmers/{id}/request-renewal
            post("/contract-farmers/{id}/request-renewal") {
                val principal = call.requireRole(Role.FARMER)
                val cfId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing id")
                contractService.requestRenewal(cfId, principal.userId)
                call.respond(HttpStatusCode.OK, MessageResponse("Renewal requested successfully"))
            }

            // GET /api/v1/contracts/available
            get("/contracts/available") {
                val principal = call.requireRole(Role.FARMER)
                val res = contractService.getAvailableContracts(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // POST /api/v1/contracts/{id}/request-join
            post("/contracts/{id}/request-join") {
                val principal = call.requireRole(Role.FARMER)
                val contractId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing contract id")
                contractService.requestJoinContract(contractId, principal.userId)
                call.respond(HttpStatusCode.OK, MessageResponse("Join request sent successfully"))
            }

            // --- STAFF FACTORY MEMBERSHIP ---

            // GET /api/v1/factories
            get("/factories") {
                val principal = call.getUserPrincipal() // Staff or Admin can view factories
                val res = contractService.getFactoryAdmins()
                call.respond(HttpStatusCode.OK, res)
            }

            // GET /api/v1/my/factory
            get("/my/factory") {
                val principal = call.requireRole(Role.STAFF)
                val res = contractService.getStaffFactory(principal.userId)
                if (res != null) {
                    call.respond(HttpStatusCode.OK, res)
                } else {
                    call.respond(HttpStatusCode.NoContent)
                }
            }

            // POST /api/v1/factories/{adminId}/request-join
            post("/factories/{adminId}/request-join") {
                val principal = call.requireRole(Role.STAFF)
                val adminId = call.parameters["adminId"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing adminId")
                val res = contractService.requestJoinFactory(principal.userId, adminId)
                call.respond(HttpStatusCode.OK, res)
            }

            // POST /api/v1/my/factory/leave
            post("/my/factory/leave") {
                val principal = call.requireRole(Role.STAFF)
                contractService.leaveFactory(principal.userId)
                call.respond(HttpStatusCode.OK, MessageResponse("Left factory successfully"))
            }
        }
    }
}
