package com.peanut.backend.service

import com.peanut.backend.db.*
import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import io.ktor.http.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.time.LocalDate
import java.util.UUID

class PaymentService {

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

    private fun ResultRow.toPaymentResponse(): PaymentResponse {
        val recId = this[PaymentsTable.recipientId]
        val recipient = UsersTable.selectAll().where { UsersTable.id eq recId }.single()
        return PaymentResponse(
            id = this[PaymentsTable.id],
            recipientId = recId,
            recipientName = recipient[UsersTable.name],
            recipientRole = recipient[UsersTable.role],
            adminId = this[PaymentsTable.adminId],
            amount = this[PaymentsTable.amount],
            note = this[PaymentsTable.note],
            status = this[PaymentsTable.status],
            createdAt = this[PaymentsTable.createdAt]
        )
    }

    private fun ResultRow.toMoneyRequestResponse(): MoneyRequestResponse {
        val fId = this[MoneyRequestsTable.farmerId]
        val farmer = UsersTable.selectAll().where { UsersTable.id eq fId }.single()
        return MoneyRequestResponse(
            id = this[MoneyRequestsTable.id],
            farmerId = fId,
            farmerName = farmer[UsersTable.name],
            adminId = this[MoneyRequestsTable.adminId],
            purpose = this[MoneyRequestsTable.purpose],
            amount = this[MoneyRequestsTable.amount],
            status = this[MoneyRequestsTable.status],
            createdAt = this[MoneyRequestsTable.createdAt]
        )
    }

    suspend fun createPayment(adminId: String, req: CreatePaymentRequest): PaymentResponse = DatabaseFactory.dbQuery {
        val id = UUID.randomUUID().toString()
        val today = LocalDate.now().toString()

        PaymentsTable.insert {
            it[this.id] = id
            it[recipientId] = req.recipientId
            it[this.adminId] = adminId
            it[amount] = req.amount
            it[note] = req.note
            it[status] = PaymentStatus.PENDING
            it[createdAt] = today
        }

        createNotification(req.recipientId, "New Payment Created", "A payment of $${req.amount} has been created for you.")
        PaymentsTable.selectAll().where { PaymentsTable.id eq id }.single().toPaymentResponse()
    }

    suspend fun updatePaymentStatus(paymentId: String, adminId: String, status: PaymentStatus): PaymentResponse = DatabaseFactory.dbQuery {
        val row = PaymentsTable.selectAll().where { PaymentsTable.id eq paymentId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Payment not found")
        if (row[PaymentsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        PaymentsTable.update({ PaymentsTable.id eq paymentId }) {
            it[this.status] = status
        }

        createNotification(row[PaymentsTable.recipientId], "Payment Status Updated", "Your payment status has been updated to $status.")
        PaymentsTable.selectAll().where { PaymentsTable.id eq paymentId }.single().toPaymentResponse()
    }

    suspend fun getAdminPayments(adminId: String, roleFilter: String?, statusFilter: String?): List<PaymentResponse> = DatabaseFactory.dbQuery {
        val query = PaymentsTable.selectAll().where { PaymentsTable.adminId eq adminId }
        val payments = query.map { it.toPaymentResponse() }

        payments.filter { p ->
            val matchRole = roleFilter.isNullOrBlank() || p.recipientRole.name.equals(roleFilter, ignoreCase = true)
            val matchStatus = statusFilter.isNullOrBlank() || p.status.name.equals(statusFilter, ignoreCase = true)
            matchRole && matchStatus
        }
    }

    suspend fun getMyPayments(userId: String): List<PaymentResponse> = DatabaseFactory.dbQuery {
        PaymentsTable.selectAll().where { PaymentsTable.recipientId eq userId }.map { it.toPaymentResponse() }
    }

    suspend fun createMoneyRequest(farmerId: String, req: CreateMoneyRequest): MoneyRequestResponse = DatabaseFactory.dbQuery {
        val contractRow = (ContractFarmersTable innerJoin ContractsTable)
            .selectAll()
            .where { (ContractFarmersTable.farmerId eq farmerId) and (ContractFarmersTable.status eq MembershipStatus.ACCEPTED) }
            .singleOrNull() ?: throw ApiException(HttpStatusCode.BadRequest, "Farmer has no active accepted contract")

        val adminId = contractRow[ContractsTable.adminId]
        val id = UUID.randomUUID().toString()
        val today = LocalDate.now().toString()

        MoneyRequestsTable.insert {
            it[this.id] = id
            it[this.farmerId] = farmerId
            it[this.adminId] = adminId
            it[purpose] = req.purpose
            it[amount] = req.amount
            it[status] = MoneyRequestStatus.PENDING
            it[createdAt] = today
        }

        createNotification(adminId, "New Money Request", "A farmer has submitted a money request for $${req.amount}.")
        MoneyRequestsTable.selectAll().where { MoneyRequestsTable.id eq id }.single().toMoneyRequestResponse()
    }

    suspend fun getMyMoneyRequests(farmerId: String): List<MoneyRequestResponse> = DatabaseFactory.dbQuery {
        MoneyRequestsTable.selectAll().where { MoneyRequestsTable.farmerId eq farmerId }.map { it.toMoneyRequestResponse() }
    }

    suspend fun getAdminMoneyRequests(adminId: String): List<MoneyRequestResponse> = DatabaseFactory.dbQuery {
        MoneyRequestsTable.selectAll().where { MoneyRequestsTable.adminId eq adminId }.map { it.toMoneyRequestResponse() }
    }

    suspend fun updateMoneyRequestStatus(requestId: String, adminId: String, status: MoneyRequestStatus): MoneyRequestResponse = DatabaseFactory.dbQuery {
        val row = MoneyRequestsTable.selectAll().where { MoneyRequestsTable.id eq requestId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Money request not found")
        if (row[MoneyRequestsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        MoneyRequestsTable.update({ MoneyRequestsTable.id eq requestId }) {
            it[this.status] = status
        }

        createNotification(row[MoneyRequestsTable.farmerId], "Money Request Status Updated", "Your money request status has been updated to $status.")
        MoneyRequestsTable.selectAll().where { MoneyRequestsTable.id eq requestId }.single().toMoneyRequestResponse()
    }

    suspend fun upsertRating(adminId: String, req: RatingRequest): RatingResponse = DatabaseFactory.dbQuery {
        if (req.stars !in 1..5) {
            throw ApiException(HttpStatusCode.BadRequest, "Rating stars must be between 1 and 5")
        }

        val existing = RatingsTable.selectAll().where {
            (RatingsTable.adminId eq adminId) and (RatingsTable.targetUserId eq req.targetUserId)
        }.singleOrNull()

        val ratingId = existing?.get(RatingsTable.id) ?: UUID.randomUUID().toString()

        if (existing == null) {
            RatingsTable.insert {
                it[id] = ratingId
                it[this.adminId] = adminId
                it[targetUserId] = req.targetUserId
                it[stars] = req.stars
            }
        } else {
            RatingsTable.update({ RatingsTable.id eq ratingId }) {
                it[stars] = req.stars
            }
        }

        // Recalculate target user rating average & count
        val allRatingsForTarget = RatingsTable.selectAll().where { RatingsTable.targetUserId eq req.targetUserId }.map { it[RatingsTable.stars] }
        val count = allRatingsForTarget.size
        val avg = if (count > 0) allRatingsForTarget.average() else 0.0

        UsersTable.update({ UsersTable.id eq req.targetUserId }) {
            it[ratingAverage] = avg
            it[ratingCount] = count
        }

        RatingResponse(ratingId, adminId, req.targetUserId, req.stars)
    }
}
