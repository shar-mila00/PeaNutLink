package com.peanut.app.data.api

import com.peanut.app.domain.models.*
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.*

interface PeanutApi {

    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @GET("api/v1/me")
    suspend fun getMe(): User

    @PUT("api/v1/me")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): User

    @Multipart
    @POST("api/v1/me/photo")
    suspend fun uploadPhoto(@Part photo: MultipartBody.Part): User

    @PUT("api/v1/me/fcm-token")
    suspend fun updateFcmToken(@Body request: UpdateFcmTokenRequest): User

    @POST("api/v1/contracts")
    suspend fun createContract(@Body request: CreateContractRequest): ContractResponse

    @GET("api/v1/contracts")
    suspend fun getAdminContracts(): List<ContractResponse>

    @GET("api/v1/contracts/{id}/farmers")
    suspend fun getContractFarmers(@Path("id") contractId: String): List<FarmerContractFarmerResponse>

    @GET("api/v1/contracts/{id}/farmers/available")
    suspend fun getAvailableFarmers(@Path("id") contractId: String): List<User>

    @POST("api/v1/contracts/{id}/invite")
    suspend fun inviteFarmers(@Path("id") contractId: String, @Body request: InviteFarmersRequest): MessageResponse

    @PUT("api/v1/contract-farmers/{id}/respond")
    suspend fun respondContractFarmer(@Path("id") contractFarmerId: String, @Body request: RespondContractRequest): MessageResponse

    @POST("api/v1/contract-farmers/{id}/renew")
    suspend fun approveRenewal(@Path("id") contractFarmerId: String, @Body request: RenewContractRequest): MessageResponse

    @GET("api/v1/staff/requests")
    suspend fun getStaffRequests(): List<StaffRequestResponse>

    @PUT("api/v1/factory-staff/{id}/respond")
    suspend fun respondStaffRequest(@Path("id") staffRecordId: String, @Body request: RespondStaffRequest): FactoryStaffResponse

    @GET("api/v1/my/contracts")
    suspend fun getFarmerContracts(): List<FarmerContractResponse>

    @POST("api/v1/contract-farmers/{id}/request-renewal")
    suspend fun requestRenewal(@Path("id") contractFarmerId: String): MessageResponse

    @GET("api/v1/contracts/available")
    suspend fun getAvailableContracts(): List<ContractWithAdminResponse>

    @POST("api/v1/contracts/{id}/request-join")
    suspend fun requestJoinContract(@Path("id") contractId: String): MessageResponse

    @GET("api/v1/factories")
    suspend fun getFactories(): List<FactoryAdminResponse>

    @GET("api/v1/my/factory")
    suspend fun getMyFactory(): FactoryInfoResponse?

    @POST("api/v1/factories/{adminId}/request-join")
    suspend fun requestJoinFactory(@Path("adminId") adminId: String): FactoryStaffResponse

    @POST("api/v1/my/factory/leave")
    suspend fun leaveFactory(): MessageResponse

    // Fields & Season Records
    @POST("api/v1/fields")
    suspend fun createField(@Body request: CreateFieldRequest): FieldResponse

    @Multipart
    @POST("api/v1/fields/{id}/photo")
    suspend fun uploadFieldPhoto(@Path("id") fieldId: String, @Part photo: MultipartBody.Part): FieldResponse

    @GET("api/v1/my/fields")
    suspend fun getMyFields(): List<FieldResponse>

    @PUT("api/v1/fields/{id}")
    suspend fun updateField(@Path("id") fieldId: String, @Body request: UpdateFieldRequest): FieldResponse

    @PUT("api/v1/fields/{id}/active")
    suspend fun updateFieldActive(@Path("id") fieldId: String, @Query("active") active: Boolean): FieldResponse

    @GET("api/v1/fields/available")
    suspend fun getAvailableFields(): List<FieldResponse>

    @POST("api/v1/fields/{id}/claim")
    suspend fun claimField(@Path("id") fieldId: String): FieldResponse

    @POST("api/v1/fields/{id}/planting")
    suspend fun addPlantingRecord(@Path("id") fieldId: String, @Body request: PlantingRecordRequest): PlantingRecordResponse

    @GET("api/v1/fields/{id}/planting")
    suspend fun getPlantingRecords(@Path("id") fieldId: String): List<PlantingRecordResponse>

    @POST("api/v1/fields/{id}/chemicals")
    suspend fun addChemicalRecord(@Path("id") fieldId: String, @Body request: ChemicalRecordRequest): ChemicalRecordResponse

    @GET("api/v1/fields/{id}/chemicals")
    suspend fun getChemicalRecords(@Path("id") fieldId: String): List<ChemicalRecordResponse>

    @POST("api/v1/fields/{id}/water")
    suspend fun addWaterRecord(@Path("id") fieldId: String, @Body request: WaterRecordRequest): WaterRecordResponse

    @GET("api/v1/fields/{id}/water")
    suspend fun getWaterRecords(@Path("id") fieldId: String): List<WaterRecordResponse>

    @GET("api/v1/contracts/{id}/farmer-records")
    suspend fun getContractFarmerRecords(@Path("id") contractId: String): List<ContractFarmerRecordsResponse>

    // Transport
    @POST("api/v1/transport")
    suspend fun createTransportRequest(@Body request: CreateTransportRequest): TransportResponse

    @GET("api/v1/my/transport")
    suspend fun getMyTransportRequests(): List<TransportResponse>

    @GET("api/v1/transport")
    suspend fun getAdminTransportRequests(@Query("status") status: String? = null): List<TransportResponse>

    @GET("api/v1/drivers/available")
    suspend fun getAvailableDrivers(): List<User>

    @PUT("api/v1/transport/{id}/approve")
    suspend fun approveTransportRequest(@Path("id") id: String, @Body request: ApproveTransportRequest): TransportResponse

    @PUT("api/v1/transport/{id}/reject")
    suspend fun rejectTransportRequest(@Path("id") id: String): TransportResponse

    @GET("api/v1/driver/transport")
    suspend fun getDriverTransportRequests(): List<TransportResponse>

    @PUT("api/v1/transport/{id}/accept")
    suspend fun acceptTransportRequest(@Path("id") id: String): TransportResponse

    @PUT("api/v1/transport/{id}/decline")
    suspend fun declineTransportRequest(@Path("id") id: String): TransportResponse

    @PUT("api/v1/transport/{id}/complete")
    suspend fun completeTransportRequest(@Path("id") id: String): TransportResponse

    // Loads
    @POST("api/v1/loads")
    suspend fun createLoad(@Body request: CreateLoadRequest): LoadEntryResponse

    @GET("api/v1/my/loads")
    suspend fun getMyLoads(): List<LoadEntryResponse>

    @GET("api/v1/transport/incoming")
    suspend fun getIncomingTransport(): List<TransportResponse>

    @GET("api/v1/staff")
    suspend fun getAcceptedStaff(): List<StaffWithLoadsResponse>

    @GET("api/v1/loads")
    suspend fun getAdminLoads(): List<LoadEntryResponse>

    // Payments & Ratings
    @POST("api/v1/payments")
    suspend fun createPayment(@Body request: CreatePaymentRequest): PaymentResponse

    @PUT("api/v1/payments/{id}/status")
    suspend fun updatePaymentStatus(@Path("id") id: String, @Body request: UpdatePaymentStatusRequest): PaymentResponse

    @GET("api/v1/payments")
    suspend fun getAdminPayments(@Query("role") role: String? = null, @Query("status") status: String? = null): List<PaymentResponse>

    @GET("api/v1/my/payments")
    suspend fun getMyPayments(): List<PaymentResponse>

    @POST("api/v1/money-requests")
    suspend fun createMoneyRequest(@Body request: CreateMoneyRequest): MoneyRequestResponse

    @GET("api/v1/my/money-requests")
    suspend fun getMyMoneyRequests(): List<MoneyRequestResponse>

    @GET("api/v1/money-requests")
    suspend fun getAdminMoneyRequests(): List<MoneyRequestResponse>

    @PUT("api/v1/money-requests/{id}/status")
    suspend fun updateMoneyRequestStatus(@Path("id") id: String, @Body request: UpdateMoneyRequestStatus): MoneyRequestResponse

    @POST("api/v1/ratings")
    suspend fun rateUser(@Body request: RatingRequest): RatingResponse

    // Notifications & Reports
    @GET("api/v1/notifications")
    suspend fun getNotifications(): List<NotificationResponse>

    @PUT("api/v1/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String): MessageResponse

    @GET("api/v1/reports/contract/{id}")
    @Streaming
    suspend fun downloadContractReportCsv(@Path("id") contractId: String): ResponseBody
}
