package com.peanut.app.data.repository

import com.peanut.app.data.api.PeanutApi
import com.peanut.app.domain.models.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransportRepository @Inject constructor(
    private val api: PeanutApi
) {
    suspend fun createRequest(fieldId: String, loadInfo: String): Result<TransportResponse> = runCatching {
        api.createTransportRequest(CreateTransportRequest(fieldId, loadInfo))
    }

    suspend fun getMyRequests(): Result<List<TransportResponse>> = runCatching {
        api.getMyTransportRequests()
    }

    suspend fun getAdminRequests(status: String? = null): Result<List<TransportResponse>> = runCatching {
        api.getAdminTransportRequests(status)
    }

    suspend fun getAvailableDrivers(): Result<List<User>> = runCatching {
        api.getAvailableDrivers()
    }

    suspend fun approveRequest(id: String, driverId: String): Result<TransportResponse> = runCatching {
        api.approveTransportRequest(id, ApproveTransportRequest(driverId))
    }

    suspend fun rejectRequest(id: String): Result<TransportResponse> = runCatching {
        api.rejectTransportRequest(id)
    }

    suspend fun getDriverRequests(): Result<List<TransportResponse>> = runCatching {
        api.getDriverTransportRequests()
    }

    suspend fun acceptRequest(id: String): Result<TransportResponse> = runCatching {
        api.acceptTransportRequest(id)
    }

    suspend fun declineRequest(id: String): Result<TransportResponse> = runCatching {
        api.declineTransportRequest(id)
    }

    suspend fun completeRequest(id: String): Result<TransportResponse> = runCatching {
        api.completeTransportRequest(id)
    }
}
