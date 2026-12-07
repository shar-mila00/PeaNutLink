package com.peanut.app.data.repository

import com.peanut.app.data.api.PeanutApi
import com.peanut.app.domain.models.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LoadRepository @Inject constructor(
    private val api: PeanutApi
) {
    suspend fun createLoad(weightKg: Double, moisturePct: Double, grade: String, fieldIds: List<String>, transportRequestId: String?): Result<LoadEntryResponse> = runCatching {
        api.createLoad(CreateLoadRequest(weightKg, moisturePct, grade, fieldIds, transportRequestId))
    }

    suspend fun getMyLoads(): Result<List<LoadEntryResponse>> = runCatching {
        api.getMyLoads()
    }

    suspend fun getIncomingTransport(): Result<List<TransportResponse>> = runCatching {
        api.getIncomingTransport()
    }

    suspend fun getAcceptedStaff(): Result<List<StaffWithLoadsResponse>> = runCatching {
        api.getAcceptedStaff()
    }

    suspend fun getAdminLoads(): Result<List<LoadEntryResponse>> = runCatching {
        api.getAdminLoads()
    }
}
