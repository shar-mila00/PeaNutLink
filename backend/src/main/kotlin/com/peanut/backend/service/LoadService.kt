package com.peanut.backend.service

import com.peanut.backend.db.*
import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import io.ktor.http.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.time.LocalDate
import java.util.UUID

class LoadService {

    private fun createNotification(userId: String, title: String, body: String) {
        NotificationsTable.insert {
            it[id] = UUID.randomUUID().toString()
            it[this.userId] = userId
            it[this.title] = title
            it[this.body] = body
            it[createdAt] = LocalDate.now().toString()
            it[read] = false
        }
    }

    private fun ResultRow.toLoadEntryResponse(): LoadEntryResponse {
        val sId = this[LoadEntriesTable.staffId]
        val staffUser = UsersTable.selectAll().where { UsersTable.id eq sId }.single()
        val loadId = this[LoadEntriesTable.id]

        val fieldIds = LoadFieldsTable.selectAll().where { LoadFieldsTable.loadId eq loadId }.map { it[LoadFieldsTable.fieldId] }
        val fieldNames = FieldsTable.selectAll().where { FieldsTable.id inList (fieldIds.ifEmpty { listOf("") }) }.map { it[FieldsTable.name] }

        return LoadEntryResponse(
            id = loadId,
            staffId = sId,
            staffName = staffUser[UsersTable.name],
            transportRequestId = this[LoadEntriesTable.transportRequestId],
            weightKg = this[LoadEntriesTable.weightKg],
            moisturePct = this[LoadEntriesTable.moisturePct],
            grade = this[LoadEntriesTable.grade],
            createdAt = this[LoadEntriesTable.createdAt],
            fieldNames = fieldNames
        )
    }

    private suspend fun getStaffAdminId(staffId: String): String = DatabaseFactory.dbQuery {
        val staffRow = FactoryStaffTable.selectAll()
            .where { (FactoryStaffTable.staffId eq staffId) and (FactoryStaffTable.status eq MembershipStatus.ACCEPTED) }
            .singleOrNull() ?: throw ApiException(HttpStatusCode.BadRequest, "Staff member is not accepted in any factory")
        staffRow[FactoryStaffTable.adminId]
    }

    suspend fun createLoad(staffId: String, req: CreateLoadRequest): LoadEntryResponse = DatabaseFactory.dbQuery {
        val adminId = getStaffAdminId(staffId)

        val loadId = UUID.randomUUID().toString()
        val today = LocalDate.now().toString()

        LoadEntriesTable.insert {
            it[id] = loadId
            it[this.staffId] = staffId
            it[transportRequestId] = req.transportRequestId
            it[weightKg] = req.weightKg
            it[moisturePct] = req.moisturePct
            it[grade] = req.grade
            it[createdAt] = today
        }

        for (fieldId in req.fieldIds) {
            LoadFieldsTable.insert {
                it[this.loadId] = loadId
                it[this.fieldId] = fieldId
            }
        }

        val staffUser = UsersTable.selectAll().where { UsersTable.id eq staffId }.single()
        createNotification(adminId, "New Load Intake Recorded", "Staff member ${staffUser[UsersTable.name]} recorded a load intake of ${req.weightKg} kg.")

        LoadEntriesTable.selectAll().where { LoadEntriesTable.id eq loadId }.single().toLoadEntryResponse()
    }

    suspend fun getMyLoads(staffId: String): List<LoadEntryResponse> = DatabaseFactory.dbQuery {
        LoadEntriesTable.selectAll().where { LoadEntriesTable.staffId eq staffId }.map { it.toLoadEntryResponse() }
    }

    suspend fun getIncomingTransport(staffId: String): List<TransportResponse> = DatabaseFactory.dbQuery {
        val adminId = getStaffAdminId(staffId)
        TransportRequestsTable.selectAll()
            .where {
                (TransportRequestsTable.adminId eq adminId) and
                        ((TransportRequestsTable.status eq TransportStatus.INCOMING) or (TransportRequestsTable.status eq TransportStatus.COMPLETED))
            }
            .map { row ->
                val reqUserId = row[TransportRequestsTable.requestedById]
                val reqUser = UsersTable.selectAll().where { UsersTable.id eq reqUserId }.single()
                val fieldId = row[TransportRequestsTable.fieldId]
                val field = FieldsTable.selectAll().where { FieldsTable.id eq fieldId }.single()
                val driverId = row[TransportRequestsTable.driverId]
                val driverName = driverId?.let { dId ->
                    UsersTable.selectAll().where { UsersTable.id eq dId }.singleOrNull()?.get(UsersTable.name)
                }

                TransportResponse(
                    id = row[TransportRequestsTable.id],
                    requestedById = reqUserId,
                    requestedByName = reqUser[UsersTable.name],
                    requestedByRole = row[TransportRequestsTable.requestedByRole],
                    fieldId = fieldId,
                    fieldName = field[FieldsTable.name],
                    adminId = row[TransportRequestsTable.adminId],
                    driverId = driverId,
                    driverName = driverName,
                    loadInfo = row[TransportRequestsTable.loadInfo],
                    status = row[TransportRequestsTable.status],
                    createdAt = row[TransportRequestsTable.createdAt]
                )
            }
    }

    suspend fun getAcceptedStaff(adminId: String): List<StaffWithLoadsResponse> = DatabaseFactory.dbQuery {
        val staffRows = FactoryStaffTable
            .innerJoin(UsersTable, { FactoryStaffTable.staffId }, { UsersTable.id })
            .selectAll()
            .where { (FactoryStaffTable.adminId eq adminId) and (FactoryStaffTable.status eq MembershipStatus.ACCEPTED) }
            .toList()

        staffRows.map { row ->
            val staffUser = User(
                id = row[UsersTable.id],
                role = row[UsersTable.role],
                name = row[UsersTable.name],
                email = row[UsersTable.email],
                phone = row[UsersTable.phone],
                passwordHash = row[UsersTable.passwordHash],
                profileImageUrl = row[UsersTable.profileImageUrl],
                ratingAverage = row[UsersTable.ratingAverage],
                ratingCount = row[UsersTable.ratingCount],
                fcmToken = row[UsersTable.fcmToken]
            ).toResponse()

            val loads = LoadEntriesTable.selectAll().where { LoadEntriesTable.staffId eq staffUser.id }.map { it.toLoadEntryResponse() }

            StaffWithLoadsResponse(staff = staffUser, loads = loads)
        }
    }

    suspend fun getAdminLoads(adminId: String): List<LoadEntryResponse> = DatabaseFactory.dbQuery {
        val acceptedStaffIds = FactoryStaffTable.selectAll()
            .where { (FactoryStaffTable.adminId eq adminId) and (FactoryStaffTable.status eq MembershipStatus.ACCEPTED) }
            .map { it[FactoryStaffTable.staffId] }

        LoadEntriesTable.selectAll()
            .where { LoadEntriesTable.staffId inList (acceptedStaffIds.ifEmpty { listOf("") }) }
            .map { it.toLoadEntryResponse() }
    }
}
