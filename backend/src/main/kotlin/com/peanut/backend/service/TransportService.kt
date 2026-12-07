package com.peanut.backend.service

import com.peanut.backend.db.*
import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import io.ktor.http.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.time.LocalDate
import java.util.UUID

class TransportService {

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

    private fun ResultRow.toTransportResponse(): TransportResponse {
        val reqUserId = this[TransportRequestsTable.requestedById]
        val reqUser = UsersTable.selectAll().where { UsersTable.id eq reqUserId }.single()
        val fieldId = this[TransportRequestsTable.fieldId]
        val field = FieldsTable.selectAll().where { FieldsTable.id eq fieldId }.single()
        val driverId = this[TransportRequestsTable.driverId]
        val driverName = driverId?.let { dId ->
            UsersTable.selectAll().where { UsersTable.id eq dId }.singleOrNull()?.get(UsersTable.name)
        }

        return TransportResponse(
            id = this[TransportRequestsTable.id],
            requestedById = reqUserId,
            requestedByName = reqUser[UsersTable.name],
            requestedByRole = this[TransportRequestsTable.requestedByRole],
            fieldId = fieldId,
            fieldName = field[FieldsTable.name],
            adminId = this[TransportRequestsTable.adminId],
            driverId = driverId,
            driverName = driverName,
            loadInfo = this[TransportRequestsTable.loadInfo],
            status = this[TransportRequestsTable.status],
            createdAt = this[TransportRequestsTable.createdAt]
        )
    }

    suspend fun createRequest(userId: String, userRole: Role, req: CreateTransportRequest): TransportResponse = DatabaseFactory.dbQuery {
        val adminId = if (userRole == Role.FARMER) {
            val contractRow = (ContractFarmersTable innerJoin ContractsTable)
                .selectAll()
                .where { (ContractFarmersTable.farmerId eq userId) and (ContractFarmersTable.status eq MembershipStatus.ACCEPTED) }
                .singleOrNull() ?: throw ApiException(HttpStatusCode.BadRequest, "Farmer has no active accepted contract to determine factory admin")
            contractRow[ContractsTable.adminId]
        } else if (userRole == Role.STAFF) {
            val staffRow = FactoryStaffTable.selectAll()
                .where { (FactoryStaffTable.staffId eq userId) and (FactoryStaffTable.status eq MembershipStatus.ACCEPTED) }
                .singleOrNull() ?: throw ApiException(HttpStatusCode.BadRequest, "Staff member is not assigned to any accepted factory")
            staffRow[FactoryStaffTable.adminId]
        } else {
            throw ApiException(HttpStatusCode.Forbidden, "Only farmers and staff can create transport requests")
        }

        val id = UUID.randomUUID().toString()
        val today = LocalDate.now().toString()

        TransportRequestsTable.insert {
            it[this.id] = id
            it[requestedById] = userId
            it[requestedByRole] = userRole
            it[this.fieldId] = req.fieldId
            it[this.adminId] = adminId
            it[loadInfo] = req.loadInfo
            it[status] = TransportStatus.PENDING
            it[createdAt] = today
        }

        createNotification(adminId, "New Transport Request", "A new transport request has been submitted.")
        TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq id }.single().toTransportResponse()
    }

    suspend fun getMyRequests(userId: String): List<TransportResponse> = DatabaseFactory.dbQuery {
        TransportRequestsTable.selectAll()
            .where { TransportRequestsTable.requestedById eq userId }
            .map { it.toTransportResponse() }
    }

    suspend fun getAdminRequests(adminId: String, statusFilter: String?): List<TransportResponse> = DatabaseFactory.dbQuery {
        val query = TransportRequestsTable.selectAll().where { TransportRequestsTable.adminId eq adminId }
        if (!statusFilter.isNullOrBlank()) {
            try {
                val st = TransportStatus.valueOf(statusFilter.uppercase())
                query.andWhere { TransportRequestsTable.status eq st }
            } catch (_: Exception) {}
        }
        query.map { it.toTransportResponse() }
    }

    suspend fun getAvailableDrivers(): List<UserResponse> = DatabaseFactory.dbQuery {
        UsersTable.selectAll().where { UsersTable.role eq Role.DRIVER }.map { row ->
            User(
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
        }
    }

    suspend fun approveRequest(requestId: String, adminId: String, driverId: String): TransportResponse = DatabaseFactory.dbQuery {
        val row = TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Transport request not found")
        if (row[TransportRequestsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }
        if (row[TransportRequestsTable.status] != TransportStatus.PENDING) {
            throw ApiException(HttpStatusCode.BadRequest, "Only PENDING requests can be approved")
        }

        TransportRequestsTable.update({ TransportRequestsTable.id eq requestId }) {
            it[status] = TransportStatus.APPROVED
            it[this.driverId] = driverId
        }

        val requesterId = row[TransportRequestsTable.requestedById]
        createNotification(driverId, "New Transport Assignment", "You have been assigned to a transport request.")
        createNotification(requesterId, "Transport Approved", "Your transport request has been approved and assigned to a driver.")

        TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.single().toTransportResponse()
    }

    suspend fun rejectRequest(requestId: String, adminId: String): TransportResponse = DatabaseFactory.dbQuery {
        val row = TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Transport request not found")
        if (row[TransportRequestsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }
        if (row[TransportRequestsTable.status] != TransportStatus.PENDING) {
            throw ApiException(HttpStatusCode.BadRequest, "Only PENDING requests can be rejected")
        }

        TransportRequestsTable.update({ TransportRequestsTable.id eq requestId }) {
            it[status] = TransportStatus.REJECTED
        }

        val requesterId = row[TransportRequestsTable.requestedById]
        createNotification(requesterId, "Transport Rejected", "Your transport request was rejected by admin.")

        TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.single().toTransportResponse()
    }

    suspend fun getDriverRequests(driverId: String): List<TransportResponse> = DatabaseFactory.dbQuery {
        TransportRequestsTable.selectAll()
            .where { TransportRequestsTable.driverId eq driverId }
            .map { it.toTransportResponse() }
    }

    suspend fun acceptRequest(requestId: String, driverId: String): TransportResponse = DatabaseFactory.dbQuery {
        val row = TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Transport request not found")
        if (row[TransportRequestsTable.driverId] != driverId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not assigned to this driver")
        }
        if (row[TransportRequestsTable.status] != TransportStatus.APPROVED) {
            throw ApiException(HttpStatusCode.BadRequest, "Only APPROVED requests can be accepted")
        }

        TransportRequestsTable.update({ TransportRequestsTable.id eq requestId }) {
            it[status] = TransportStatus.INCOMING
        }

        val adminId = row[TransportRequestsTable.adminId]
        val requesterId = row[TransportRequestsTable.requestedById]
        createNotification(adminId, "Transport Accepted", "Driver has accepted the transport task.")
        createNotification(requesterId, "Transport Incoming", "Your transport is now incoming.")

        TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.single().toTransportResponse()
    }

    suspend fun declineRequest(requestId: String, driverId: String): TransportResponse = DatabaseFactory.dbQuery {
        val row = TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Transport request not found")
        if (row[TransportRequestsTable.driverId] != driverId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not assigned to this driver")
        }
        if (row[TransportRequestsTable.status] != TransportStatus.APPROVED) {
            throw ApiException(HttpStatusCode.BadRequest, "Only APPROVED requests can be declined")
        }

        val adminId = row[TransportRequestsTable.adminId]

        TransportRequestsTable.update({ TransportRequestsTable.id eq requestId }) {
            it[status] = TransportStatus.PENDING
            it[this.driverId] = null
        }

        createNotification(adminId, "Driver Declined Transport", "Driver declined the transport task. Request returned to PENDING.")

        TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.single().toTransportResponse()
    }

    suspend fun completeRequest(requestId: String, driverId: String): TransportResponse = DatabaseFactory.dbQuery {
        val row = TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Transport request not found")
        if (row[TransportRequestsTable.driverId] != driverId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not assigned to this driver")
        }
        if (row[TransportRequestsTable.status] != TransportStatus.INCOMING) {
            throw ApiException(HttpStatusCode.BadRequest, "Only INCOMING requests can be completed")
        }

        TransportRequestsTable.update({ TransportRequestsTable.id eq requestId }) {
            it[status] = TransportStatus.COMPLETED
        }

        val adminId = row[TransportRequestsTable.adminId]
        val requesterId = row[TransportRequestsTable.requestedById]
        createNotification(adminId, "Transport Completed", "Delivery has been marked as completed.")
        createNotification(requesterId, "Delivery Completed", "Your transport delivery is completed.")

        TransportRequestsTable.selectAll().where { TransportRequestsTable.id eq requestId }.single().toTransportResponse()
    }
}
