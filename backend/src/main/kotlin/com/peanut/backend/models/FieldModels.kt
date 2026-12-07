package com.peanut.backend.models

import kotlinx.serialization.Serializable

@Serializable
data class CreateFieldRequest(
    val name: String,
    val areaHectares: Double,
    val latitude: Double,
    val longitude: Double,
    val cultivar: String
)

@Serializable
data class UpdateFieldRequest(
    val name: String,
    val areaHectares: Double,
    val latitude: Double,
    val longitude: Double,
    val cultivar: String,
    val active: Boolean
)

@Serializable
data class FieldResponse(
    val id: String,
    val farmerId: String?,
    val name: String,
    val areaHectares: Double,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String?,
    val cultivar: String,
    val active: Boolean
)

@Serializable
data class PlantingRecordRequest(
    val drillDate: String,
    val drillDensity: Double
)

@Serializable
data class PlantingRecordResponse(
    val id: String,
    val fieldId: String,
    val drillDate: String,
    val drillDensity: Double
)

@Serializable
data class ChemicalRecordRequest(
    val product: String,
    val rate: Double,
    val appliedOn: String
)

@Serializable
data class ChemicalRecordResponse(
    val id: String,
    val fieldId: String,
    val product: String,
    val rate: Double,
    val appliedOn: String
)

@Serializable
data class WaterRecordRequest(
    val waterSource: String, // RAIN | IRRIGATION
    val amountMm: Double,
    val appliedOn: String
)

@Serializable
data class WaterRecordResponse(
    val id: String,
    val fieldId: String,
    val waterSource: String,
    val amountMm: Double,
    val appliedOn: String
)

@Serializable
data class ContractFarmerRecordsResponse(
    val farmer: UserResponse,
    val fields: List<FieldDetailRecordsResponse>
)

@Serializable
data class FieldDetailRecordsResponse(
    val field: FieldResponse,
    val plantingRecords: List<PlantingRecordResponse>,
    val chemicalRecords: List<ChemicalRecordResponse>,
    val waterRecords: List<WaterRecordResponse>
)
