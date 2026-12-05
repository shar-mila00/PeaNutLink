package com.example.peanut.data.api

import com.example.peanut.data.model.*
import retrofit2.Call
import retrofit2.http.*

interface ContractApi {
    @GET("contracts.php?action=list")
    fun getContracts(@Header("Authorization") token: String): Call<ApiResponse<ContractModel>>

    @GET("contracts.php?action=get")
    fun getContractDetail(@Header("Authorization") token: String, @Query("id") id: Int): Call<ApiResponse<ContractModel>>

    @POST("contracts.php")
    fun createContract(@Header("Authorization") token: String, @Body request: ContractRequest): Call<ApiResponse<ContractModel>>
}

interface FieldApi {
    @GET("fields.php?action=list")
    fun getFields(@Header("Authorization") token: String): Call<ApiResponse<FieldModel>>

    @GET("fields.php?action=get")
    fun getFieldDetail(@Header("Authorization") token: String, @Query("id") id: Int): Call<ApiResponse<FieldModel>>

    @POST("fields.php")
    fun createField(@Header("Authorization") token: String, @Body request: FieldRequest): Call<ApiResponse<FieldModel>>

    @POST("fields.php")
    fun addActivity(@Header("Authorization") token: String, @Body request: ActivityRequest): Call<ApiResponse<FarmingActivity>>
}

interface FarmerApi {
    @GET("farmers.php?action=list")
    fun getFarmers(@Header("Authorization") token: String): Call<ApiResponse<User>>

    @GET("farmers.php?action=summary")
    fun getFarmerSummary(@Header("Authorization") token: String, @Query("farmer_id") farmerId: Int? = null): Call<ApiResponse<FarmerSummary>>
}

interface HarvestApi {
    @GET("harvest_orders.php?action=list")
    fun getHarvestOrders(@Header("Authorization") token: String): Call<ApiResponse<HarvestOrderModel>>

    @POST("harvest_orders.php")
    fun createHarvestOrder(@Header("Authorization") token: String, @Body request: HarvestOrderRequest): Call<ApiResponse<HarvestOrderModel>>
}

interface TransportApi {
    @GET("transport.php?action=list")
    fun getTransportRequests(
        @Header("Authorization") token: String,
        @Query("status") status: String? = null
    ): Call<ApiResponse<TransportRequestModel>>

    @GET("transport.php?action=get")
    fun getTransportDetail(@Header("Authorization") token: String, @Query("id") id: Int): Call<ApiResponse<TransportRequestModel>>

    @POST("transport.php")
    fun createTransportRequest(@Header("Authorization") token: String, @Body request: TransportCreateRequest): Call<ApiResponse<TransportRequestModel>>

    @POST("transport.php")
    fun updateStatus(@Header("Authorization") token: String, @Body request: TransportStatusRequest): Call<ApiResponse<TransportRequestModel>>

    @POST("transport.php?action=approve")
    fun approveTransport(@Header("Authorization") token: String, @Body body: Map<String, Int>): Call<ApiResponse<TransportRequestModel>>

    @POST("transport.php?action=reject")
    fun rejectTransport(@Header("Authorization") token: String, @Body body: Map<String, String>): Call<ApiResponse<TransportRequestModel>>

    @POST("transport.php")
    fun assignDriver(@Header("Authorization") token: String, @Body request: TransportAssignRequest): Call<ApiResponse<TransportRequestModel>>
}

interface DeliveryApi {
    @GET("deliveries.php?action=list")
    fun getDeliveries(@Header("Authorization") token: String): Call<ApiResponse<DeliveryModel>>

    @GET("deliveries.php?action=get")
    fun getDeliveryDetail(@Header("Authorization") token: String, @Query("id") id: Int): Call<ApiResponse<DeliveryModel>>

    @POST("deliveries.php")
    fun createDelivery(@Header("Authorization") token: String, @Body request: DeliveryRequest): Call<ApiResponse<DeliveryModel>>

    @POST("deliveries.php")
    fun recordQuality(@Header("Authorization") token: String, @Body request: QualityInspectionRequest): Call<ApiResponse<QualityRecordModel>>

    @POST("deliveries.php")
    fun linkDeliveryFields(@Header("Authorization") token: String, @Body request: DeliveryLinkFieldsRequest): Call<ApiResponse<DeliveryModel>>
}

interface FinanceApi {
    @GET("finance.php?action=list_advances")
    fun getAdvances(@Header("Authorization") token: String): Call<ApiResponse<AdvanceModel>>

    @POST("finance.php")
    fun createAdvance(@Header("Authorization") token: String, @Body request: AdvanceRequest): Call<ApiResponse<AdvanceModel>>

    @GET("finance.php?action=list_payments")
    fun getPayments(@Header("Authorization") token: String): Call<ApiResponse<PaymentModel>>

    @POST("finance.php")
    fun createPayment(@Header("Authorization") token: String, @Body request: PaymentRequest): Call<ApiResponse<PaymentModel>>

    @POST("finance.php?action=record_transaction")
    fun recordTransaction(@Header("Authorization") token: String, @Body body: Map<String, Any>): Call<ApiResponse<PaymentModel>>
}

interface ReportApi {
    @GET("reports.php?action=summary")
    fun getSummaryReport(@Header("Authorization") token: String): Call<ApiResponse<ReportSummary>>
}

interface NotificationApi {
    @GET("notifications.php?action=list")
    fun getNotifications(@Header("Authorization") token: String): Call<ApiResponse<NotificationModel>>
}

interface SapApi {
    @GET("sap.php?action=logs")
    fun getSapLogs(@Header("Authorization") token: String): Call<ApiResponse<SapSyncLog>>
}

interface DriverApi {
    @GET("drivers.php?action=list")
    fun getDrivers(
        @Header("Authorization") token: String,
        @Query("search") search: String? = null,
        @Query("status") status: String? = null
    ): Call<ApiResponse<DriverModel>>

    @GET("drivers.php?action=available")
    fun getAvailableDrivers(@Header("Authorization") token: String): Call<ApiResponse<DriverModel>>

    @GET("drivers.php?action=get")
    fun getDriverDetail(@Header("Authorization") token: String, @Query("id") id: Int): Call<ApiResponse<DriverModel>>

    @POST("drivers.php")
    fun createDriver(@Header("Authorization") token: String, @Body request: DriverCreateRequest): Call<ApiResponse<DriverModel>>

    @POST("drivers.php")
    fun updateDriver(@Header("Authorization") token: String, @Body request: DriverUpdateRequest): Call<ApiResponse<DriverModel>>

    @POST("drivers.php?action=toggle_status")
    fun toggleDriverStatus(@Header("Authorization") token: String, @Body body: Map<String, Any>): Call<ApiResponse<DriverModel>>

    @GET("drivers.php?action=vehicles")
    fun getVehicles(@Header("Authorization") token: String): Call<ApiResponse<VehicleModel>>
}
