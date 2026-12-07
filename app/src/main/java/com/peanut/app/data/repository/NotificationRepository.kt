package com.peanut.app.data.repository

import com.peanut.app.data.api.PeanutApi
import com.peanut.app.domain.models.*
import okhttp3.ResponseBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepository @Inject constructor(
    private val api: PeanutApi
) {
    suspend fun getNotifications(): Result<List<NotificationResponse>> = runCatching {
        api.getNotifications()
    }

    suspend fun markAsRead(id: String): Result<MessageResponse> = runCatching {
        api.markNotificationRead(id)
    }

    suspend fun downloadContractReportCsv(contractId: String): Result<ResponseBody> = runCatching {
        api.downloadContractReportCsv(contractId)
    }
}
