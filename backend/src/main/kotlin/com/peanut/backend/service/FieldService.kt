package com.peanut.backend.service

import com.peanut.backend.db.*
import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import io.ktor.http.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.util.UUID

class FieldService {

    private fun ResultRow.toFieldResponse(): FieldResponse = FieldResponse(
        id = this[FieldsTable.id],
        farmerId = this[FieldsTable.farmerId],
        name = this[FieldsTable.name],
        areaHectares = this[FieldsTable.areaHectares],
        latitude = this[FieldsTable.latitude],
        longitude = this[FieldsTable.longitude],
        imageUrl = this[FieldsTable.imageUrl],
        cultivar = this[FieldsTable.cultivar],
        active = this[FieldsTable.active]
    )

    private suspend fun verifyFieldOwnership(fieldId: String, farmerId: String): ResultRow {
        val field = FieldsTable.selectAll().where { FieldsTable.id eq fieldId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Field not found")
        if (field[FieldsTable.farmerId] != farmerId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized to access this field")
        }
        return field
    }

    suspend fun createField(farmerId: String?, req: CreateFieldRequest): FieldResponse = DatabaseFactory.dbQuery {
        val fieldId = UUID.randomUUID().toString()
        val ownerId = if (farmerId.isNullOrBlank()) null else farmerId
        FieldsTable.insert {
            it[id] = fieldId
            it[this.farmerId] = ownerId
            it[name] = req.name
            it[areaHectares] = req.areaHectares
            it[latitude] = req.latitude
            it[longitude] = req.longitude
            it[cultivar] = req.cultivar
            it[active] = true
        }
        FieldsTable.selectAll().where { FieldsTable.id eq fieldId }.single().toFieldResponse()
    }

    suspend fun updateFieldPhoto(fieldId: String, farmerId: String, imageUrl: String): FieldResponse = DatabaseFactory.dbQuery {
        verifyFieldOwnership(fieldId, farmerId)
        FieldsTable.update({ FieldsTable.id eq fieldId }) {
            it[this.imageUrl] = imageUrl
        }
        FieldsTable.selectAll().where { FieldsTable.id eq fieldId }.single().toFieldResponse()
    }

    suspend fun getMyFields(farmerId: String): List<FieldResponse> = DatabaseFactory.dbQuery {
        FieldsTable.selectAll().where { FieldsTable.farmerId eq farmerId }.map { it.toFieldResponse() }
    }

    suspend fun updateField(fieldId: String, farmerId: String, req: UpdateFieldRequest): FieldResponse = DatabaseFactory.dbQuery {
        verifyFieldOwnership(fieldId, farmerId)
        FieldsTable.update({ FieldsTable.id eq fieldId }) {
            it[name] = req.name
            it[areaHectares] = req.areaHectares
            it[latitude] = req.latitude
            it[longitude] = req.longitude
            it[cultivar] = req.cultivar
            it[active] = req.active
        }
        FieldsTable.selectAll().where { FieldsTable.id eq fieldId }.single().toFieldResponse()
    }

    suspend fun updateFieldActive(fieldId: String, farmerId: String, active: Boolean): FieldResponse = DatabaseFactory.dbQuery {
        verifyFieldOwnership(fieldId, farmerId)
        FieldsTable.update({ FieldsTable.id eq fieldId }) {
            it[this.active] = active
        }
        FieldsTable.selectAll().where { FieldsTable.id eq fieldId }.single().toFieldResponse()
    }

    suspend fun getAvailableFields(): List<FieldResponse> = DatabaseFactory.dbQuery {
        FieldsTable.selectAll()
            .where { (FieldsTable.farmerId.isNull() or (FieldsTable.farmerId eq "")) and (FieldsTable.active eq true) }
            .map { it.toFieldResponse() }
    }

    suspend fun getFactoryFields(userId: String, userRole: Role): List<FieldResponse> = DatabaseFactory.dbQuery {
        if (userRole == Role.STAFF) {
            val adminId = FactoryStaffTable.selectAll()
                .where { (FactoryStaffTable.staffId eq userId) and (FactoryStaffTable.status eq MembershipStatus.ACCEPTED) }
                .singleOrNull()?.get(FactoryStaffTable.adminId)

            val acceptedFarmerIds = if (adminId != null) {
                (ContractFarmersTable innerJoin ContractsTable)
                    .selectAll()
                    .where { (ContractsTable.adminId eq adminId) and (ContractFarmersTable.status eq MembershipStatus.ACCEPTED) }
                    .map { it[ContractFarmersTable.farmerId] }
            } else emptyList()

            val fields = if (acceptedFarmerIds.isNotEmpty()) {
                FieldsTable.selectAll().where { (FieldsTable.farmerId inList acceptedFarmerIds) and (FieldsTable.active eq true) }.map { it.toFieldResponse() }
            } else {
                FieldsTable.selectAll().where { FieldsTable.active eq true }.map { it.toFieldResponse() }
            }
            fields
        } else if (userRole == Role.FARMER) {
            getAvailableFields()
        } else {
            FieldsTable.selectAll().where { FieldsTable.active eq true }.map { it.toFieldResponse() }
        }
    }

    suspend fun claimField(fieldId: String, farmerId: String): FieldResponse = DatabaseFactory.dbQuery {
        val field = FieldsTable.selectAll().where { FieldsTable.id eq fieldId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Field not found")
        val currentOwner = field[FieldsTable.farmerId]
        if (!currentOwner.isNullOrBlank() && currentOwner != farmerId) {
            throw ApiException(HttpStatusCode.Conflict, "Field is already claimed by another farmer")
        }
        FieldsTable.update({ FieldsTable.id eq fieldId }) {
            it[this.farmerId] = farmerId
        }
        FieldsTable.selectAll().where { FieldsTable.id eq fieldId }.single().toFieldResponse()
    }

    // --- RECORDS ---

    suspend fun addPlantingRecord(fieldId: String, farmerId: String, req: PlantingRecordRequest): PlantingRecordResponse = DatabaseFactory.dbQuery {
        verifyFieldOwnership(fieldId, farmerId)
        val id = UUID.randomUUID().toString()
        PlantingRecordsTable.insert {
            it[this.id] = id
            it[this.fieldId] = fieldId
            it[drillDate] = req.drillDate
            it[drillDensity] = req.drillDensity
        }
        val row = PlantingRecordsTable.selectAll().where { PlantingRecordsTable.id eq id }.single()
        PlantingRecordResponse(row[PlantingRecordsTable.id], row[PlantingRecordsTable.fieldId], row[PlantingRecordsTable.drillDate], row[PlantingRecordsTable.drillDensity])
    }

    suspend fun getPlantingRecords(fieldId: String, farmerId: String): List<PlantingRecordResponse> = DatabaseFactory.dbQuery {
        verifyFieldOwnership(fieldId, farmerId)
        PlantingRecordsTable.selectAll().where { PlantingRecordsTable.fieldId eq fieldId }.map {
            PlantingRecordResponse(it[PlantingRecordsTable.id], it[PlantingRecordsTable.fieldId], it[PlantingRecordsTable.drillDate], it[PlantingRecordsTable.drillDensity])
        }
    }

    suspend fun addChemicalRecord(fieldId: String, farmerId: String, req: ChemicalRecordRequest): ChemicalRecordResponse = DatabaseFactory.dbQuery {
        verifyFieldOwnership(fieldId, farmerId)
        val id = UUID.randomUUID().toString()
        ChemicalRecordsTable.insert {
            it[this.id] = id
            it[this.fieldId] = fieldId
            it[product] = req.product
            it[rate] = req.rate
            it[appliedOn] = req.appliedOn
        }
        val row = ChemicalRecordsTable.selectAll().where { ChemicalRecordsTable.id eq id }.single()
        ChemicalRecordResponse(row[ChemicalRecordsTable.id], row[ChemicalRecordsTable.fieldId], row[ChemicalRecordsTable.product], row[ChemicalRecordsTable.rate], row[ChemicalRecordsTable.appliedOn])
    }

    suspend fun getChemicalRecords(fieldId: String, farmerId: String): List<ChemicalRecordResponse> = DatabaseFactory.dbQuery {
        verifyFieldOwnership(fieldId, farmerId)
        ChemicalRecordsTable.selectAll().where { ChemicalRecordsTable.fieldId eq fieldId }.map {
            ChemicalRecordResponse(it[ChemicalRecordsTable.id], it[ChemicalRecordsTable.fieldId], it[ChemicalRecordsTable.product], it[ChemicalRecordsTable.rate], it[ChemicalRecordsTable.appliedOn])
        }
    }

    suspend fun addWaterRecord(fieldId: String, farmerId: String, req: WaterRecordRequest): WaterRecordResponse = DatabaseFactory.dbQuery {
        verifyFieldOwnership(fieldId, farmerId)
        val id = UUID.randomUUID().toString()
        WaterRecordsTable.insert {
            it[this.id] = id
            it[this.fieldId] = fieldId
            it[waterSource] = req.waterSource
            it[amountMm] = req.amountMm
            it[appliedOn] = req.appliedOn
        }
        val row = WaterRecordsTable.selectAll().where { WaterRecordsTable.id eq id }.single()
        WaterRecordResponse(row[WaterRecordsTable.id], row[WaterRecordsTable.fieldId], row[WaterRecordsTable.waterSource], row[WaterRecordsTable.amountMm], row[WaterRecordsTable.appliedOn])
    }

    suspend fun getWaterRecords(fieldId: String, farmerId: String): List<WaterRecordResponse> = DatabaseFactory.dbQuery {
        verifyFieldOwnership(fieldId, farmerId)
        WaterRecordsTable.selectAll().where { WaterRecordsTable.fieldId eq fieldId }.map {
            WaterRecordResponse(it[WaterRecordsTable.id], it[WaterRecordsTable.fieldId], it[WaterRecordsTable.waterSource], it[WaterRecordsTable.amountMm], it[WaterRecordsTable.appliedOn])
        }
    }

    // --- ADMIN FARMER RECORDS ---

    suspend fun getContractFarmerRecords(contractId: String, adminId: String): List<ContractFarmerRecordsResponse> = DatabaseFactory.dbQuery {
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq contractId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Contract not found")
        if (contract[ContractsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        val acceptedFarmerIds = ContractFarmersTable.selectAll().where {
            (ContractFarmersTable.contractId eq contractId) and (ContractFarmersTable.status eq MembershipStatus.ACCEPTED)
        }.map { it[ContractFarmersTable.farmerId] }

        val farmerRows = UsersTable.selectAll().where { UsersTable.id inList (acceptedFarmerIds.ifEmpty { listOf("") }) }.toList()

        farmerRows.map { fRow ->
            val farmerUser = User(
                id = fRow[UsersTable.id],
                role = fRow[UsersTable.role],
                name = fRow[UsersTable.name],
                email = fRow[UsersTable.email],
                phone = fRow[UsersTable.phone],
                passwordHash = fRow[UsersTable.passwordHash],
                profileImageUrl = fRow[UsersTable.profileImageUrl],
                ratingAverage = fRow[UsersTable.ratingAverage],
                ratingCount = fRow[UsersTable.ratingCount],
                fcmToken = fRow[UsersTable.fcmToken]
            ).toResponse()

            val fields = FieldsTable.selectAll().where { FieldsTable.farmerId eq fRow[UsersTable.id] }.toList()
            val fieldDetails = fields.map { fld ->
                val fldId = fld[FieldsTable.id]
                val fldResp = fld.toFieldResponse()

                val planting = PlantingRecordsTable.selectAll().where { PlantingRecordsTable.fieldId eq fldId }.map {
                    PlantingRecordResponse(it[PlantingRecordsTable.id], it[PlantingRecordsTable.fieldId], it[PlantingRecordsTable.drillDate], it[PlantingRecordsTable.drillDensity])
                }
                val chemicals = ChemicalRecordsTable.selectAll().where { ChemicalRecordsTable.fieldId eq fldId }.map {
                    ChemicalRecordResponse(it[ChemicalRecordsTable.id], it[ChemicalRecordsTable.fieldId], it[ChemicalRecordsTable.product], it[ChemicalRecordsTable.rate], it[ChemicalRecordsTable.appliedOn])
                }
                val water = WaterRecordsTable.selectAll().where { WaterRecordsTable.fieldId eq fldId }.map {
                    WaterRecordResponse(it[WaterRecordsTable.id], it[WaterRecordsTable.fieldId], it[WaterRecordsTable.waterSource], it[WaterRecordsTable.amountMm], it[WaterRecordsTable.appliedOn])
                }

                FieldDetailRecordsResponse(fldResp, planting, chemicals, water)
            }

            ContractFarmerRecordsResponse(farmerUser, fieldDetails)
        }
    }
}
