package com.peanut.app.data.repository

import com.peanut.app.data.api.PeanutApi
import com.peanut.app.domain.models.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FieldRepository @Inject constructor(
    private val api: PeanutApi
) {
    suspend fun createField(req: CreateFieldRequest): Result<FieldResponse> = runCatching {
        api.createField(req)
    }

    suspend fun uploadFieldPhoto(fieldId: String, file: File): Result<FieldResponse> = runCatching {
        val reqFile = file.asRequestBody("image/*".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("photo", file.name, reqFile)
        api.uploadFieldPhoto(fieldId, body)
    }

    suspend fun getMyFields(): Result<List<FieldResponse>> = runCatching {
        api.getMyFields()
    }

    suspend fun updateField(fieldId: String, req: UpdateFieldRequest): Result<FieldResponse> = runCatching {
        api.updateField(fieldId, req)
    }

    suspend fun updateFieldActive(fieldId: String, active: Boolean): Result<FieldResponse> = runCatching {
        api.updateFieldActive(fieldId, active)
    }

    suspend fun getAvailableFields(): Result<List<FieldResponse>> = runCatching {
        api.getAvailableFields()
    }

    suspend fun claimField(fieldId: String): Result<FieldResponse> = runCatching {
        api.claimField(fieldId)
    }

    suspend fun addPlantingRecord(fieldId: String, req: PlantingRecordRequest): Result<PlantingRecordResponse> = runCatching {
        api.addPlantingRecord(fieldId, req)
    }

    suspend fun getPlantingRecords(fieldId: String): Result<List<PlantingRecordResponse>> = runCatching {
        api.getPlantingRecords(fieldId)
    }

    suspend fun addChemicalRecord(fieldId: String, req: ChemicalRecordRequest): Result<ChemicalRecordResponse> = runCatching {
        api.addChemicalRecord(fieldId, req)
    }

    suspend fun getChemicalRecords(fieldId: String): Result<List<ChemicalRecordResponse>> = runCatching {
        api.getChemicalRecords(fieldId)
    }

    suspend fun addWaterRecord(fieldId: String, req: WaterRecordRequest): Result<WaterRecordResponse> = runCatching {
        api.addWaterRecord(fieldId, req)
    }

    suspend fun getWaterRecords(fieldId: String): Result<List<WaterRecordResponse>> = runCatching {
        api.getWaterRecords(fieldId)
    }

    suspend fun getContractFarmerRecords(contractId: String): Result<List<ContractFarmerRecordsResponse>> = runCatching {
        api.getContractFarmerRecords(contractId)
    }
}
