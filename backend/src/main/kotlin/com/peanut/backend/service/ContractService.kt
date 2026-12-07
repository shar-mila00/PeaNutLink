package com.peanut.backend.service

import com.peanut.backend.db.*
import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import io.ktor.http.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import java.time.LocalDate
import java.util.UUID

class ContractService {

    private fun createNotification(userId: String, title: String, body: String) {
        NotificationsTable.insert {
            it[id] = UUID.randomUUID().toString()
            it[this.userId] = userId
            it[this.title] = title
            it[this.body] = body
            it[createdAt] = LocalDate.now().toString()
            it[read] = false
        }
    }

    private fun ResultRow.toUser(): User = User(
        id = this[UsersTable.id],
        role = this[UsersTable.role],
        name = this[UsersTable.name],
        email = this[UsersTable.email],
        phone = this[UsersTable.phone],
        passwordHash = this[UsersTable.passwordHash],
        profileImageUrl = this[UsersTable.profileImageUrl],
        ratingAverage = this[UsersTable.ratingAverage],
        ratingCount = this[UsersTable.ratingCount],
        fcmToken = this[UsersTable.fcmToken]
    )

    // --- ADMIN CONTRACTS ---

    suspend fun createContract(adminId: String, req: CreateContractRequest): ContractResponse = DatabaseFactory.dbQuery {
        val contractId = UUID.randomUUID().toString()
        ContractsTable.insert {
            it[id] = contractId
            it[this.adminId] = adminId
            it[name] = req.name
            it[description] = req.description
            it[startDate] = req.startDate
            it[endDate] = req.endDate
            it[status] = ContractStatus.ACTIVE
        }
        val adminUser = UsersTable.selectAll().where { UsersTable.id eq adminId }.singleOrNull()
        val adminName = adminUser?.get(UsersTable.name)

        ContractResponse(
            id = contractId,
            adminId = adminId,
            adminName = adminName,
            name = req.name,
            description = req.description,
            startDate = req.startDate,
            endDate = req.endDate,
            status = ContractStatus.ACTIVE,
            acceptedFarmerCount = 0
        )
    }

    suspend fun getAdminContracts(adminId: String): List<ContractResponse> = DatabaseFactory.dbQuery {
        val contracts = ContractsTable.selectAll().where { ContractsTable.adminId eq adminId }.toList()
        val adminUser = UsersTable.selectAll().where { UsersTable.id eq adminId }.singleOrNull()
        val adminName = adminUser?.get(UsersTable.name)

        contracts.map { row ->
            val contractId = row[ContractsTable.id]
            val acceptedCount = ContractFarmersTable.selectAll().where {
                (ContractFarmersTable.contractId eq contractId) and (ContractFarmersTable.status eq MembershipStatus.ACCEPTED)
            }.count().toInt()

            ContractResponse(
                id = contractId,
                adminId = adminId,
                adminName = adminName,
                name = row[ContractsTable.name],
                description = row[ContractsTable.description],
                startDate = row[ContractsTable.startDate],
                endDate = row[ContractsTable.endDate],
                status = row[ContractsTable.status],
                acceptedFarmerCount = acceptedCount
            )
        }
    }

    suspend fun getContractFarmers(contractId: String, adminId: String): List<FarmerContractFarmerResponse> = DatabaseFactory.dbQuery {
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq contractId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Contract not found")
        if (contract[ContractsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized to view farmers for this contract")
        }

        val rows = ContractFarmersTable
            .innerJoin(UsersTable, { ContractFarmersTable.farmerId }, { UsersTable.id })
            .selectAll()
            .where { ContractFarmersTable.contractId eq contractId }
            .toList()

        rows.map { row ->
            val farmerUser = row.toUser().toResponse()
            FarmerContractFarmerResponse(
                contractFarmerId = row[ContractFarmersTable.id],
                contractId = contractId,
                farmer = farmerUser,
                status = row[ContractFarmersTable.status],
                renewalRequested = row[ContractFarmersTable.renewalRequested]
            )
        }
    }

    suspend fun getAvailableFarmers(contractId: String, adminId: String): List<UserResponse> = DatabaseFactory.dbQuery {
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq contractId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Contract not found")
        if (contract[ContractsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        val alreadyInContractFarmerIds = ContractFarmersTable.selectAll()
            .where { ContractFarmersTable.contractId eq contractId }
            .map { it[ContractFarmersTable.farmerId] }

        val farmers = UsersTable.selectAll()
            .where { (UsersTable.role eq Role.FARMER) and (UsersTable.id notInList (alreadyInContractFarmerIds.ifEmpty { listOf("") })) }
            .toList()

        farmers.map { row ->
            row.toUser().toResponse()
        }
    }

    suspend fun inviteFarmers(contractId: String, adminId: String, req: InviteFarmersRequest) = DatabaseFactory.dbQuery {
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq contractId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Contract not found")
        if (contract[ContractsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        for (farmerId in req.farmerIds) {
            val existing = ContractFarmersTable.selectAll().where {
                (ContractFarmersTable.contractId eq contractId) and (ContractFarmersTable.farmerId eq farmerId)
            }.singleOrNull()

            if (existing == null) {
                ContractFarmersTable.insert {
                    it[id] = UUID.randomUUID().toString()
                    it[this.contractId] = contractId
                    it[this.farmerId] = farmerId
                    it[status] = MembershipStatus.INVITED
                    it[renewalRequested] = false
                }
            } else {
                ContractFarmersTable.update({ (ContractFarmersTable.contractId eq contractId) and (ContractFarmersTable.farmerId eq farmerId) }) {
                    it[status] = MembershipStatus.INVITED
                }
            }
            createNotification(farmerId, "Contract Invitation", "You have been invited to join the contract '${contract[ContractsTable.name]}'.")
        }
    }

    suspend fun adminRespondContractFarmer(contractFarmerId: String, adminId: String, status: MembershipStatus) = DatabaseFactory.dbQuery {
        val cf = ContractFarmersTable.selectAll().where { ContractFarmersTable.id eq contractFarmerId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Contract farmer record not found")
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq cf[ContractFarmersTable.contractId] }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Contract not found")
        if (contract[ContractsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        ContractFarmersTable.update({ ContractFarmersTable.id eq contractFarmerId }) {
            it[this.status] = status
        }
        val farmerId = cf[ContractFarmersTable.farmerId]
        createNotification(farmerId, "Contract Join Request Updated", "Your request to join contract '${contract[ContractsTable.name]}' has been ${status.name.lowercase()}.")
    }

    suspend fun approveRenewal(contractFarmerId: String, adminId: String, newEndDate: String) = DatabaseFactory.dbQuery {
        val cf = ContractFarmersTable.selectAll().where { ContractFarmersTable.id eq contractFarmerId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Record not found")
        val contractId = cf[ContractFarmersTable.contractId]
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq contractId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Contract not found")
        if (contract[ContractsTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        ContractsTable.update({ ContractsTable.id eq contractId }) {
            it[endDate] = newEndDate
            it[status] = ContractStatus.ACTIVE
        }
        ContractFarmersTable.update({ ContractFarmersTable.id eq contractFarmerId }) {
            it[renewalRequested] = false
            it[status] = MembershipStatus.ACCEPTED
        }
        val farmerId = cf[ContractFarmersTable.farmerId]
        createNotification(farmerId, "Contract Renewal Approved", "Your contract '${contract[ContractsTable.name]}' has been renewed.")
    }

    // --- FARMER CONTRACTS ---

    suspend fun getFarmerContracts(farmerId: String): List<FarmerContractResponse> = DatabaseFactory.dbQuery {
        val rows = ContractFarmersTable
            .innerJoin(ContractsTable, { ContractFarmersTable.contractId }, { ContractsTable.id })
            .innerJoin(UsersTable, { ContractsTable.adminId }, { UsersTable.id })
            .selectAll()
            .where { ContractFarmersTable.farmerId eq farmerId }
            .toList()

        val today = LocalDate.now()

        rows.map { row ->
            val endDateStr = row[ContractsTable.endDate]
            val endDate = try { LocalDate.parse(endDateStr) } catch (_: Exception) { today.plusDays(60) }
            val daysBetween = java.time.temporal.ChronoUnit.DAYS.between(today, endDate)
            val expiringSoon = daysBetween in 0..30
            val isExpired = endDate.isBefore(today)

            val contractStatus = if (isExpired) ContractStatus.EXPIRED else row[ContractsTable.status]

            FarmerContractResponse(
                contractFarmerId = row[ContractFarmersTable.id],
                contractId = row[ContractsTable.id],
                name = row[ContractsTable.name],
                description = row[ContractsTable.description],
                startDate = row[ContractsTable.startDate],
                endDate = endDateStr,
                status = contractStatus,
                factoryName = row[UsersTable.name],
                adminId = row[ContractsTable.adminId],
                membershipStatus = row[ContractFarmersTable.status],
                renewalRequested = row[ContractFarmersTable.renewalRequested],
                expiringSoon = expiringSoon
            )
        }
    }

    suspend fun farmerRespondContract(contractFarmerId: String, farmerId: String, status: MembershipStatus) = DatabaseFactory.dbQuery {
        val cf = ContractFarmersTable.selectAll().where { ContractFarmersTable.id eq contractFarmerId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Record not found")
        if (cf[ContractFarmersTable.farmerId] != farmerId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }
        ContractFarmersTable.update({ ContractFarmersTable.id eq contractFarmerId }) {
            it[this.status] = status
        }
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq cf[ContractFarmersTable.contractId] }.single()
        val farmerUser = UsersTable.selectAll().where { UsersTable.id eq farmerId }.single()
        createNotification(contract[ContractsTable.adminId], "Contract Invitation Response", "Farmer ${farmerUser[UsersTable.name]} has ${status.name.lowercase()} contract invitation for '${contract[ContractsTable.name]}'.")
    }

    suspend fun requestRenewal(contractFarmerId: String, farmerId: String) = DatabaseFactory.dbQuery {
        val cf = ContractFarmersTable.selectAll().where { ContractFarmersTable.id eq contractFarmerId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Record not found")
        if (cf[ContractFarmersTable.farmerId] != farmerId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }
        ContractFarmersTable.update({ ContractFarmersTable.id eq contractFarmerId }) {
            it[renewalRequested] = true
        }
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq cf[ContractFarmersTable.contractId] }.single()
        val farmerUser = UsersTable.selectAll().where { UsersTable.id eq farmerId }.single()
        createNotification(contract[ContractsTable.adminId], "Contract Renewal Requested", "Farmer ${farmerUser[UsersTable.name]} requested contract renewal for '${contract[ContractsTable.name]}'.")
    }

    suspend fun getAvailableContracts(farmerId: String): List<ContractWithAdminResponse> = DatabaseFactory.dbQuery {
        val myContractIds = ContractFarmersTable.selectAll()
            .where { ContractFarmersTable.farmerId eq farmerId }
            .map { it[ContractFarmersTable.contractId] }

        val activeContracts = ContractsTable
            .innerJoin(UsersTable, { ContractsTable.adminId }, { UsersTable.id })
            .selectAll()
            .where { (ContractsTable.status eq ContractStatus.ACTIVE) and (ContractsTable.id notInList (myContractIds.ifEmpty { listOf("") })) }
            .toList()

        activeContracts.map { row ->
            ContractWithAdminResponse(
                id = row[ContractsTable.id],
                name = row[ContractsTable.name],
                description = row[ContractsTable.description],
                startDate = row[ContractsTable.startDate],
                endDate = row[ContractsTable.endDate],
                adminName = row[UsersTable.name],
                adminId = row[ContractsTable.adminId]
            )
        }
    }

    suspend fun requestJoinContract(contractId: String, farmerId: String) = DatabaseFactory.dbQuery {
        val existing = ContractFarmersTable.selectAll().where {
            (ContractFarmersTable.contractId eq contractId) and (ContractFarmersTable.farmerId eq farmerId)
        }.singleOrNull()

        if (existing == null) {
            ContractFarmersTable.insert {
                it[id] = UUID.randomUUID().toString()
                it[this.contractId] = contractId
                it[this.farmerId] = farmerId
                it[status] = MembershipStatus.REQUESTED
                it[renewalRequested] = false
            }
        } else {
            ContractFarmersTable.update({ (ContractFarmersTable.contractId eq contractId) and (ContractFarmersTable.farmerId eq farmerId) }) {
                it[status] = MembershipStatus.REQUESTED
            }
        }
        val contract = ContractsTable.selectAll().where { ContractsTable.id eq contractId }.single()
        val farmerUser = UsersTable.selectAll().where { UsersTable.id eq farmerId }.single()
        createNotification(contract[ContractsTable.adminId], "Contract Join Request", "Farmer ${farmerUser[UsersTable.name]} requested to join contract '${contract[ContractsTable.name]}'.")
    }

    // --- FACTORY STAFF & MEMBERSHIP ---

    suspend fun getFactoryAdmins(): List<FactoryAdminResponse> = DatabaseFactory.dbQuery {
        val admins = UsersTable.selectAll().where { UsersTable.role eq Role.ADMIN }.toList()
        admins.map { row ->
            FactoryAdminResponse(
                adminId = row[UsersTable.id],
                name = row[UsersTable.name],
                email = row[UsersTable.email],
                phone = row[UsersTable.phone],
                ratingAverage = row[UsersTable.ratingAverage]
            )
        }
    }

    suspend fun getStaffFactory(staffId: String): FactoryInfoResponse? = DatabaseFactory.dbQuery {
        val row = FactoryStaffTable
            .innerJoin(UsersTable, { FactoryStaffTable.adminId }, { UsersTable.id })
            .selectAll()
            .where { FactoryStaffTable.staffId eq staffId }
            .singleOrNull() ?: return@dbQuery null

        FactoryInfoResponse(
            adminId = row[FactoryStaffTable.adminId],
            adminName = row[UsersTable.name],
            status = row[FactoryStaffTable.status],
            recordId = row[FactoryStaffTable.id]
        )
    }

    suspend fun requestJoinFactory(staffId: String, adminId: String): FactoryStaffResponse = DatabaseFactory.dbQuery {
        val existing = FactoryStaffTable.selectAll().where { FactoryStaffTable.staffId eq staffId }.singleOrNull()
        val recordId = existing?.get(FactoryStaffTable.id) ?: UUID.randomUUID().toString()

        if (existing == null) {
            FactoryStaffTable.insert {
                it[id] = recordId
                it[this.adminId] = adminId
                it[this.staffId] = staffId
                it[status] = MembershipStatus.REQUESTED
            }
        } else {
            FactoryStaffTable.update({ FactoryStaffTable.id eq recordId }) {
                it[this.adminId] = adminId
                it[status] = MembershipStatus.REQUESTED
            }
        }

        val staffUser = UsersTable.selectAll().where { UsersTable.id eq staffId }.single()
        createNotification(adminId, "Factory Join Request", "Staff member ${staffUser[UsersTable.name]} requested to join your factory.")

        FactoryStaffResponse(recordId, adminId, staffId, MembershipStatus.REQUESTED)
    }

    suspend fun leaveFactory(staffId: String) = DatabaseFactory.dbQuery {
        FactoryStaffTable.deleteWhere { FactoryStaffTable.staffId eq staffId }
    }

    suspend fun getStaffRequests(adminId: String): List<StaffRequestResponse> = DatabaseFactory.dbQuery {
        val rows = FactoryStaffTable
            .innerJoin(UsersTable, { FactoryStaffTable.staffId }, { UsersTable.id })
            .selectAll()
            .where { (FactoryStaffTable.adminId eq adminId) and (FactoryStaffTable.status eq MembershipStatus.REQUESTED) }
            .toList()

        rows.map { row ->
            val staffUser = row.toUser().toResponse()
            StaffRequestResponse(
                id = row[FactoryStaffTable.id],
                staff = staffUser,
                status = row[FactoryStaffTable.status]
            )
        }
    }

    suspend fun respondStaffRequest(staffRecordId: String, adminId: String, status: MembershipStatus): FactoryStaffResponse = DatabaseFactory.dbQuery {
        val record = FactoryStaffTable.selectAll().where { FactoryStaffTable.id eq staffRecordId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Staff request not found")
        if (record[FactoryStaffTable.adminId] != adminId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        FactoryStaffTable.update({ FactoryStaffTable.id eq staffRecordId }) {
            it[this.status] = status
        }

        val staffId = record[FactoryStaffTable.staffId]
        createNotification(staffId, "Factory Request Updated", "Your request to join the factory has been ${status.name.lowercase()}.")

        FactoryStaffResponse(staffRecordId, adminId, staffId, status)
    }

    // --- DAILY SCHEDULED JOB ---

    suspend fun runExpiryJob() = DatabaseFactory.dbQuery {
        val today = LocalDate.now()
        val contracts = ContractsTable.selectAll().where { ContractsTable.status eq ContractStatus.ACTIVE }.toList()

        for (c in contracts) {
            val endDate = try { LocalDate.parse(c[ContractsTable.endDate]) } catch (_: Exception) { continue }
            val contractId = c[ContractsTable.id]

            if (endDate.isBefore(today)) {
                ContractsTable.update({ ContractsTable.id eq contractId }) {
                    it[status] = ContractStatus.EXPIRED
                }
            } else {
                val days = java.time.temporal.ChronoUnit.DAYS.between(today, endDate)
                if (days in 0..30) {
                    val acceptedFarmers = ContractFarmersTable.selectAll().where {
                        (ContractFarmersTable.contractId eq contractId) and (ContractFarmersTable.status eq MembershipStatus.ACCEPTED)
                    }.map { it[ContractFarmersTable.farmerId] }

                    for (farmerId in acceptedFarmers) {
                        val existingNotification = NotificationsTable.selectAll().where {
                            (NotificationsTable.userId eq farmerId) and (NotificationsTable.title eq "Contract Expiring Soon") and (NotificationsTable.body.like("%${c[ContractsTable.name]}%"))
                        }.singleOrNull()

                        if (existingNotification == null) {
                            NotificationsTable.insert {
                                it[id] = UUID.randomUUID().toString()
                                it[this.userId] = farmerId
                                it[title] = "Contract Expiring Soon"
                                it[body] = "Your contract '${c[ContractsTable.name]}' expires on ${c[ContractsTable.endDate]}."
                                it[createdAt] = today.toString()
                                it[read] = false
                            }
                        }
                    }
                }
            }
        }
    }
}
