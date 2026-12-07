package com.peanut.backend.service

import com.peanut.backend.db.*
import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import io.ktor.http.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq

class ReportService {

    suspend fun generateContractReportCsv(contractId: String, adminId: String): String = DatabaseFactory.dbQuery {
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq contractId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Contract not found")
        if (contract[ContractsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        val acceptedFarmerIds = ContractFarmersTable.selectAll().where {
            (ContractFarmersTable.contractId eq contractId) and (ContractFarmersTable.status eq MembershipStatus.ACCEPTED)
        }.map { it[ContractFarmersTable.farmerId] }

        val farmerRows = UsersTable.selectAll().where { UsersTable.id inList (acceptedFarmerIds.ifEmpty { listOf("") }) }.toList()

        val csvBuilder = StringBuilder()
        csvBuilder.append("FarmerName,FieldName,AreaHectares,ChemicalApplicationsCount,TotalWaterMm,TotalDeliveredKg,PaymentsByStatus\n")

        for (fRow in farmerRows) {
            val farmerId = fRow[UsersTable.id]
            val farmerName = fRow[UsersTable.name]

            val fields = FieldsTable.selectAll().where { FieldsTable.farmerId eq farmerId }.toList()
            val payments = PaymentsTable.selectAll().where { PaymentsTable.recipientId eq farmerId }.toList()
            val paymentSummary = payments.groupBy { it[PaymentsTable.status] }.entries.joinToString(";") { "${it.key}:${it.value.sumOf { p -> p[PaymentsTable.amount] }}" }

            if (fields.isEmpty()) {
                csvBuilder.append("\"$farmerName\",\"No Fields\",0.0,0,0.0,0.0,\"$paymentSummary\"\n")
            } else {
                for (fld in fields) {
                    val fldId = fld[FieldsTable.id]
                    val fldName = fld[FieldsTable.name]
                    val area = fld[FieldsTable.areaHectares]

                    val chemCount = ChemicalRecordsTable.selectAll().where { ChemicalRecordsTable.fieldId eq fldId }.count()
                    val totalWater = WaterRecordsTable.selectAll().where { WaterRecordsTable.fieldId eq fldId }.sumOf { it[WaterRecordsTable.amountMm] }

                    val loadIds = LoadFieldsTable.selectAll().where { LoadFieldsTable.fieldId eq fldId }.map { it[LoadFieldsTable.loadId] }
                    val totalDeliveredKg = LoadEntriesTable.selectAll().where { LoadEntriesTable.id inList (loadIds.ifEmpty { listOf("") }) }.sumOf { it[LoadEntriesTable.weightKg] }

                    csvBuilder.append("\"$farmerName\",\"$fldName\",$area,$chemCount,$totalWater,$totalDeliveredKg,\"$paymentSummary\"\n")
                }
            }
        }

        csvBuilder.toString()
    }
}
