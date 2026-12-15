package com.peanut.backend.routes

import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import com.peanut.backend.plugins.getUserPrincipal
import com.peanut.backend.plugins.requireRole
import com.peanut.backend.service.FieldService
import io.ktor.http.*
import io.ktor.http.content.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.io.File
import java.util.UUID

fun Route.fieldRoutes(fieldService: FieldService, uploadDirPath: String) {
    authenticate("auth-jwt") {
        route("/api/v1") {

            // POST /api/v1/fields
            post("/fields") {
                val principal = call.getUserPrincipal()
                val req = call.receive<CreateFieldRequest>()
                val farmerId = if (principal.role == Role.FARMER) principal.userId else null
                val res = fieldService.createField(farmerId, req)
                call.respond(HttpStatusCode.Created, res)
            }

            // POST /api/v1/fields/{id}/photo
            post("/fields/{id}/photo") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val multipartData = call.receiveMultipart()
                var savedFileName: String? = null

                multipartData.forEachPart { part ->
                    if (part is PartData.FileItem) {
                        val originalName = part.originalFileName ?: "field.jpg"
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
                    throw ApiException(HttpStatusCode.BadRequest, "No image file uploaded")
                }

                val photoUrl = "/uploads/$savedFileName"
                val res = fieldService.updateFieldPhoto(fieldId, principal.userId, photoUrl)
                call.respond(HttpStatusCode.OK, res)
            }

            // GET /api/v1/my/fields
            get("/my/fields") {
                val principal = call.requireRole(Role.FARMER)
                val res = fieldService.getMyFields(principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // PUT /api/v1/fields/{id}
            put("/fields/{id}") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val req = call.receive<UpdateFieldRequest>()
                val res = fieldService.updateField(fieldId, principal.userId, req)
                call.respond(HttpStatusCode.OK, res)
            }

            // PUT /api/v1/fields/{id}/active
            put("/fields/{id}/active") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@put call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val activeParam = call.request.queryParameters["active"]?.toBoolean() ?: true
                val res = fieldService.updateFieldActive(fieldId, principal.userId, activeParam)
                call.respond(HttpStatusCode.OK, res)
            }

            // GET /api/v1/fields/available (Accessible by FARMER, STAFF, ADMIN)
            get("/fields/available") {
                val principal = call.getUserPrincipal()
                val res = fieldService.getFactoryFields(principal.userId, principal.role)
                call.respond(HttpStatusCode.OK, res)
            }

            // POST /api/v1/fields/{id}/claim
            post("/fields/{id}/claim") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val res = fieldService.claimField(fieldId, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- PLANTING RECORDS ---
            post("/fields/{id}/planting") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val req = call.receive<PlantingRecordRequest>()
                val res = fieldService.addPlantingRecord(fieldId, principal.userId, req)
                call.respond(HttpStatusCode.Created, res)
            }

            get("/fields/{id}/planting") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val res = fieldService.getPlantingRecords(fieldId, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- CHEMICAL RECORDS ---
            post("/fields/{id}/chemicals") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val req = call.receive<ChemicalRecordRequest>()
                val res = fieldService.addChemicalRecord(fieldId, principal.userId, req)
                call.respond(HttpStatusCode.Created, res)
            }

            get("/fields/{id}/chemicals") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val res = fieldService.getChemicalRecords(fieldId, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- WATER RECORDS ---
            post("/fields/{id}/water") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val req = call.receive<WaterRecordRequest>()
                val res = fieldService.addWaterRecord(fieldId, principal.userId, req)
                call.respond(HttpStatusCode.Created, res)
            }

            get("/fields/{id}/water") {
                val principal = call.requireRole(Role.FARMER)
                val fieldId = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing field id")
                val res = fieldService.getWaterRecords(fieldId, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }

            // --- ADMIN: CONTRACT FARMER RECORDS ---
            get("/contracts/{id}/farmer-records") {
                val principal = call.requireRole(Role.ADMIN)
                val contractId = call.parameters["id"] ?: return@get call.respond(HttpStatusCode.BadRequest, "Missing contract id")
                val res = fieldService.getContractFarmerRecords(contractId, principal.userId)
                call.respond(HttpStatusCode.OK, res)
            }
        }
    }
}
