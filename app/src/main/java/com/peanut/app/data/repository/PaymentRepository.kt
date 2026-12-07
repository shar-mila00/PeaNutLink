package com.peanut.app.data.repository

import com.peanut.app.data.api.PeanutApi
import com.peanut.app.domain.models.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentRepository @Inject constructor(
    private val api: PeanutApi
) {
    suspend fun createPayment(recipientId: String, amount: Double, note: String): Result<PaymentResponse> = runCatching {
        api.createPayment(CreatePaymentRequest(recipientId, amount, note))
    }

    suspend fun updatePaymentStatus(id: String, status: PaymentStatus): Result<PaymentResponse> = runCatching {
        api.updatePaymentStatus(id, UpdatePaymentStatusRequest(status))
    }

    suspend fun getAdminPayments(role: String? = null, status: String? = null): Result<List<PaymentResponse>> = runCatching {
        api.getAdminPayments(role, status)
    }

    suspend fun getMyPayments(): Result<List<PaymentResponse>> = runCatching {
        api.getMyPayments()
    }

    suspend fun createMoneyRequest(purpose: String, amount: Double): Result<MoneyRequestResponse> = runCatching {
        api.createMoneyRequest(CreateMoneyRequest(purpose, amount))
    }

    suspend fun getMyMoneyRequests(): Result<List<MoneyRequestResponse>> = runCatching {
        api.getMyMoneyRequests()
    }

    suspend fun getAdminMoneyRequests(): Result<List<MoneyRequestResponse>> = runCatching {
        api.getAdminMoneyRequests()
    }

    suspend fun updateMoneyRequestStatus(id: String, status: MoneyRequestStatus): Result<MoneyRequestResponse> = runCatching {
        api.updateMoneyRequestStatus(id, UpdateMoneyRequestStatus(status))
    }

    suspend fun rateUser(targetUserId: String, stars: Int): Result<RatingResponse> = runCatching {
        api.rateUser(RatingRequest(targetUserId, stars))
    }
}
