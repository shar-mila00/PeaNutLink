package com.example.peanut.data.model

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    val success: Boolean,
    val message: String? = null,
    val user: User? = null,
    val token: String? = null,
    val users: List<User>? = null,
    val contracts: List<ContractModel>? = null,
    val contract: ContractModel? = null,
    val fields: List<FieldModel>? = null,
    val field: FieldModel? = null,
    val activities: List<FarmingActivity>? = null,
    val farmers: List<User>? = null,
    val summary: FarmerSummary? = null,
    val harvest_orders: List<HarvestOrderModel>? = null,
    val transport_requests: List<TransportRequestModel>? = null,
    val deliveries: List<DeliveryModel>? = null,
    val delivery: DeliveryModel? = null,
    val advances: List<AdvanceModel>? = null,
    val payments: List<PaymentModel>? = null,
    val reports: ReportSummary? = null,
    val notifications: List<NotificationModel>? = null,
    val sync_logs: List<SapSyncLog>? = null,
    val drivers: List<DriverModel>? = null,
    val driver: DriverModel? = null,
    val vehicles: List<VehicleModel>? = null
)

data class RegisterRequest(
    val action: String = "register",
    @SerializedName("full_name") val fullName: String,
    val email: String,
    val password: String,
    val phone: String?,
    val role: String = "farmer"
)

data class ContractModel(
    val id: Int,
    @SerializedName("contract_code") val contractCode: String,
    @SerializedName("farmer_id") val farmerId: Int,
    @SerializedName("farmer_name") val farmerName: String?,
    val title: String,
    @SerializedName("agreed_quantity") val agreedQuantity: Double,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("price_per_kg") val pricePerKg: Double,
    val status: String,
    val notes: String?,
    @SerializedName("mrli_code") val mrliCode: String?,
    @SerializedName("chemical_test_passed") val chemicalTestPassed: Int?,
    @SerializedName("max_residue_limit_ppm") val maxResidueLimitPpm: Double?
)

data class ContractRequest(
    val action: String = "create",
    @SerializedName("farmer_id") val farmerId: Int,
    val title: String,
    @SerializedName("agreed_quantity") val agreedQuantity: Double,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("price_per_kg") val pricePerKg: Double,
    val notes: String? = null,
    @SerializedName("mrli_code") val mrliCode: String? = null,
    @SerializedName("chemical_test_passed") val chemicalTestPassed: Int? = 1,
    @SerializedName("max_residue_limit_ppm") val maxResidueLimitPpm: Double? = 0.0100
)

data class FieldModel(
    val id: Int,
    @SerializedName("farmer_id") val farmerId: Int,
    @SerializedName("farmer_name") val farmerName: String?,
    val name: String,
    @SerializedName("location_name") val locationName: String,
    val latitude: Double?,
    val longitude: Double?,
    @SerializedName("area_hectares") val areaHectares: Double,
    val status: String,
    val activities: List<FarmingActivity>? = null
)

data class FieldRequest(
    val action: String = "create",
    @SerializedName("farmer_id") val farmerId: Int? = null,
    val name: String,
    @SerializedName("location_name") val locationName: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("area_hectares") val areaHectares: Double = 1.0,
    val status: String = "active"
)

data class FarmingActivity(
    val id: Int,
    @SerializedName("field_id") val fieldId: Int,
    @SerializedName("activity_type") val activityType: String,
    val description: String,
    @SerializedName("activity_date") val activityDate: String,
    val notes: String?
)

data class ActivityRequest(
    val action: String = "add_activity",
    @SerializedName("field_id") val fieldId: Int,
    @SerializedName("activity_type") val activityType: String,
    val description: String,
    @SerializedName("activity_date") val activityDate: String,
    val notes: String? = null
)

data class FarmerSummary(
    @SerializedName("farmer_id") val farmerId: Int,
    @SerializedName("total_fields") val totalFields: Int,
    @SerializedName("active_contracts") val activeContracts: Int,
    @SerializedName("total_advances") val totalAdvances: Double,
    @SerializedName("total_delivered_kg") val totalDeliveredKg: Double,
    @SerializedName("total_paid") val totalPaid: Double
)

data class HarvestOrderModel(
    val id: Int,
    @SerializedName("farmer_id") val farmerId: Int,
    @SerializedName("farmer_name") val farmerName: String?,
    @SerializedName("field_id") val fieldId: Int,
    @SerializedName("field_name") val fieldName: String?,
    @SerializedName("contract_id") val contractId: Int?,
    @SerializedName("order_code") val orderCode: String,
    @SerializedName("expected_quantity_kg") val expectedQuantityKg: Double,
    @SerializedName("harvest_date") val harvestDate: String,
    val status: String
)

data class HarvestOrderRequest(
    val action: String = "create",
    @SerializedName("farmer_id") val farmerId: Int? = null,
    @SerializedName("field_id") val fieldId: Int,
    @SerializedName("contract_id") val contractId: Int? = null,
    @SerializedName("expected_quantity_kg") val expectedQuantityKg: Double,
    @SerializedName("harvest_date") val harvestDate: String
)

data class TransportRequestModel(
    val id: Int,
    @SerializedName("harvest_order_id") val harvestOrderId: Int?,
    @SerializedName("order_code") val orderCode: String?,
    @SerializedName("farmer_id") val farmerId: Int?,
    @SerializedName("farmer_name") val farmerName: String?,
    @SerializedName("driver_id") val driverId: Int?,
    @SerializedName("driver_name") val driverName: String?,
    @SerializedName("vehicle_id") val vehicleId: Int?,
    @SerializedName("vehicle_number") val vehicleNumber: String?,
    @SerializedName("vehicle_model") val vehicleModel: String?,
    @SerializedName("transport_code") val transportCode: String,
    @SerializedName("pickup_location") val pickupLocation: String,
    @SerializedName("delivery_location") val deliveryLocation: String,
    @SerializedName("expected_quantity_kg") val expectedQuantityKg: Double?,
    @SerializedName("requested_pickup_date") val requestedPickupDate: String?,
    @SerializedName("additional_instructions") val additionalInstructions: String?,
    val status: String,
    @SerializedName("rejection_reason") val rejectionReason: String?,
    @SerializedName("driver_notes") val driverNotes: String?,
    @SerializedName("pickup_time") val pickupTime: String?,
    @SerializedName("delivery_time") val deliveryTime: String?
)

data class TransportCreateRequest(
    val action: String = "create",
    @SerializedName("harvest_order_id") val harvestOrderId: Int? = null,
    @SerializedName("farmer_id") val farmerId: Int? = null,
    @SerializedName("driver_id") val driverId: Int? = null,
    @SerializedName("vehicle_id") val vehicleId: Int? = null,
    @SerializedName("pickup_location") val pickupLocation: String,
    @SerializedName("delivery_location") val deliveryLocation: String,
    @SerializedName("expected_quantity_kg") val expectedQuantityKg: Double = 0.0,
    @SerializedName("requested_pickup_date") val requestedPickupDate: String? = null,
    @SerializedName("additional_instructions") val additionalInstructions: String? = null
)

data class TransportStatusRequest(
    val action: String = "update_status",
    val id: Int,
    val status: String,
    @SerializedName("driver_notes") val driverNotes: String? = null
)

data class TransportAssignRequest(
    val action: String = "assign_driver",
    val id: Int,
    @SerializedName("driver_id") val driverId: Int,
    @SerializedName("vehicle_id") val vehicleId: Int? = null
)

data class DeliveryModel(
    val id: Int,
    @SerializedName("transport_request_id") val transportRequestId: Int,
    @SerializedName("farmer_id") val farmerId: Int,
    @SerializedName("farmer_name") val farmerName: String?,
    @SerializedName("factory_staff_name") val factoryStaffName: String?,
    @SerializedName("driver_id") val driverId: Int?,
    @SerializedName("driver_name") val driverName: String?,
    @SerializedName("vehicle_number") val vehicleNumber: String?,
    @SerializedName("delivery_code") val deliveryCode: String,
    @SerializedName("gross_weight_kg") val grossWeightKg: Double,
    @SerializedName("tare_weight_kg") val tareWeightKg: Double,
    @SerializedName("net_weight_kg") val netWeightKg: Double,
    @SerializedName("measurement_unit") val measurementUnit: String?,
    @SerializedName("delivery_status") val deliveryStatus: String?,
    val notes: String?,
    @SerializedName("delivery_date") val deliveryDate: String,
    @SerializedName("quality_grade") val qualityGrade: String?,
    @SerializedName("quality_status") val qualityStatus: String?,
    @SerializedName("accepted_quantity_kg") val acceptedQuantityKg: Double?,
    @SerializedName("rejected_quantity_kg") val rejectedQuantityKg: Double?,
    @SerializedName("expected_quantity_kg") val expectedQuantityKg: Double?,
    @SerializedName("quality_record") val qualityRecord: QualityRecordModel? = null,
    @SerializedName("linked_fields") val linkedFields: List<DeliveryFieldModel>? = null
)

data class DeliveryFieldModel(
    val id: Int? = null,
    @SerializedName("delivery_id") val deliveryId: Int,
    @SerializedName("field_id") val fieldId: Int,
    @SerializedName("field_name") val fieldName: String? = null,
    @SerializedName("quantity_kg") val quantityKg: Double,
    val notes: String? = null
)

data class DeliveryRequest(
    val action: String = "create",
    @SerializedName("transport_request_id") val transportRequestId: Int,
    @SerializedName("farmer_id") val farmerId: Int? = null,
    @SerializedName("gross_weight_kg") val grossWeightKg: Double,
    @SerializedName("tare_weight_kg") val tareWeightKg: Double = 0.0,
    @SerializedName("measurement_unit") val measurementUnit: String = "kg",
    val notes: String? = null
)

data class DeliveryLinkFieldsRequest(
    val action: String = "link_fields",
    @SerializedName("delivery_id") val deliveryId: Int,
    @SerializedName("field_contributions") val fieldContributions: List<DeliveryFieldContribution>
)

data class DeliveryFieldContribution(
    @SerializedName("field_id") val fieldId: Int,
    @SerializedName("quantity_kg") val quantityKg: Double,
    val notes: String? = null
)

data class QualityRecordModel(
    val id: Int,
    @SerializedName("delivery_id") val deliveryId: Int,
    @SerializedName("moisture_content_pct") val moistureContentPct: Double,
    @SerializedName("aflatoxin_ppb") val aflatoxinPpb: Double,
    @SerializedName("defect_rate_pct") val defectRatePct: Double,
    @SerializedName("accepted_quantity_kg") val acceptedQuantityKg: Double,
    @SerializedName("rejected_quantity_kg") val rejectedQuantityKg: Double,
    @SerializedName("quality_grade") val qualityGrade: String,
    @SerializedName("inspection_notes") val inspectionNotes: String?
)

data class QualityInspectionRequest(
    val action: String = "record_quality",
    @SerializedName("delivery_id") val deliveryId: Int,
    @SerializedName("moisture_content_pct") val moistureContentPct: Double,
    @SerializedName("aflatoxin_ppb") val aflatoxinPpb: Double,
    @SerializedName("defect_rate_pct") val defectRatePct: Double,
    @SerializedName("accepted_quantity_kg") val acceptedQuantityKg: Double,
    @SerializedName("rejected_quantity_kg") val rejectedQuantityKg: Double,
    @SerializedName("quality_grade") val qualityGrade: String,
    @SerializedName("quality_status") val qualityStatus: String = "accepted",
    @SerializedName("rejection_reasons") val rejectionReasons: String? = null,
    @SerializedName("inspection_notes") val inspectionNotes: String? = null
)

data class AdvanceModel(
    val id: Int,
    @SerializedName("farmer_id") val farmerId: Int,
    @SerializedName("farmer_name") val farmerName: String?,
    @SerializedName("contract_code") val contractCode: String?,
    val amount: Double,
    @SerializedName("advance_date") val advanceDate: String,
    val status: String,
    val notes: String?
)

data class AdvanceRequest(
    val action: String = "create_advance",
    @SerializedName("farmer_id") val farmerId: Int,
    @SerializedName("contract_id") val contractId: Int? = null,
    val amount: Double,
    @SerializedName("advance_date") val advanceDate: String,
    val notes: String? = null
)

data class PaymentModel(
    val id: Int,
    @SerializedName("delivery_id") val deliveryId: Int,
    @SerializedName("farmer_id") val farmerId: Int,
    @SerializedName("farmer_name") val farmerName: String?,
    @SerializedName("delivery_code") val deliveryCode: String?,
    @SerializedName("payment_code") val paymentCode: String,
    @SerializedName("gross_amount") val grossAmount: Double?,
    @SerializedName("deductions") val deductions: Double?,
    @SerializedName("bonus_penalty") val bonusPenalty: Double?,
    @SerializedName("net_amount") val netAmount: Double,
    @SerializedName("payment_status") val paymentStatus: String,
    @SerializedName("payment_method") val paymentMethod: String?,
    @SerializedName("payment_date") val paymentDate: String,
    @SerializedName("reference_no") val referenceNo: String?,
    val notes: String?,
    val transactions: List<PaymentTransactionModel>? = null
)

data class PaymentTransactionModel(
    val id: Int,
    @SerializedName("payment_id") val paymentId: Int,
    @SerializedName("transaction_code") val transactionCode: String,
    @SerializedName("amount_paid") val amountPaid: Double,
    @SerializedName("payment_method") val paymentMethod: String,
    @SerializedName("reference_no") val referenceNo: String?,
    @SerializedName("recorded_by_name") val recordedByName: String?,
    @SerializedName("transaction_date") val transactionDate: String
)

data class PaymentRequest(
    val action: String = "create_payment",
    @SerializedName("delivery_id") val deliveryId: Int,
    @SerializedName("farmer_id") val farmerId: Int? = null,
    @SerializedName("gross_amount") val grossAmount: Double,
    val deductions: Double = 0.0,
    @SerializedName("bonus_penalty") val bonusPenalty: Double = 0.0,
    @SerializedName("payment_status") val paymentStatus: String = "pending",
    @SerializedName("payment_method") val paymentMethod: String = "Bank Transfer",
    @SerializedName("reference_no") val referenceNo: String? = null,
    val notes: String? = null
)

data class ReportSummary(
    @SerializedName("total_farmers") val totalFarmers: Int,
    @SerializedName("total_fields") val totalFields: Int,
    @SerializedName("total_harvested_kg") val totalHarvestedKg: Double,
    @SerializedName("total_delivered_kg") val totalDeliveredKg: Double,
    @SerializedName("total_accepted_kg") val totalAcceptedKg: Double,
    @SerializedName("total_rejected_kg") val totalRejectedKg: Double,
    @SerializedName("active_contracts") val activeContracts: Int,
    @SerializedName("total_payments_amount") val totalPaymentsAmount: Double
)

data class NotificationModel(
    val id: Int,
    @SerializedName("user_id") val userId: Int,
    val title: String,
    val message: String,
    @SerializedName("is_read") val isRead: Int,
    val type: String,
    @SerializedName("created_at") val createdAt: String
)

data class SapSyncLog(
    val id: Int,
    @SerializedName("entity_type") val entityType: String,
    @SerializedName("entity_id") val entityId: Int,
    val action: String,
    @SerializedName("sync_status") val syncStatus: String,
    @SerializedName("error_message") val errorMessage: String?,
    @SerializedName("created_at") val createdAt: String
)

data class DriverModel(
    val id: Int,
    @SerializedName("full_name") val fullName: String,
    val email: String,
    val phone: String?,
    @SerializedName("account_status") val accountStatus: String?,
    @SerializedName("license_number") val licenseNumber: String?,
    @SerializedName("driver_status") val driverStatus: String?,
    @SerializedName("vehicle_id") val vehicleId: Int?,
    @SerializedName("vehicle_number") val vehicleNumber: String?,
    @SerializedName("vehicle_model") val vehicleModel: String?,
    @SerializedName("capacity_kg") val capacityKg: Double?,
    @SerializedName("assignment_history") val assignmentHistory: List<DriverAssignmentModel>? = null,
    val notes: String?
)

data class VehicleModel(
    val id: Int,
    @SerializedName("vehicle_number") val vehicleNumber: String,
    val model: String,
    @SerializedName("capacity_kg") val capacityKg: Double,
    @SerializedName("driver_id") val driverId: Int?,
    @SerializedName("driver_name") val driverName: String?,
    val status: String,
    val notes: String?
)

data class DriverAssignmentModel(
    val id: Int,
    @SerializedName("transport_request_id") val transportRequestId: Int,
    @SerializedName("driver_id") val driverId: Int,
    @SerializedName("vehicle_id") val vehicleId: Int?,
    @SerializedName("assigned_by_name") val assignedByName: String?,
    @SerializedName("assigned_at") val assignedAt: String?,
    val status: String,
    @SerializedName("transport_code") val transportCode: String?,
    @SerializedName("pickup_location") val pickupLocation: String?,
    @SerializedName("delivery_location") val deliveryLocation: String?,
    @SerializedName("transport_status") val transportStatus: String?
)

data class DriverCreateRequest(
    val action: String = "create",
    @SerializedName("full_name") val fullName: String,
    val email: String,
    val password: String = "Password123",
    val phone: String?,
    @SerializedName("license_number") val licenseNumber: String,
    @SerializedName("vehicle_id") val vehicleId: Int? = null,
    val notes: String? = null
)

data class DriverUpdateRequest(
    val action: String = "update",
    val id: Int,
    @SerializedName("full_name") val fullName: String,
    val phone: String?,
    @SerializedName("license_number") val licenseNumber: String,
    val status: String = "active",
    @SerializedName("vehicle_id") val vehicleId: Int? = null,
    val notes: String? = null
)

