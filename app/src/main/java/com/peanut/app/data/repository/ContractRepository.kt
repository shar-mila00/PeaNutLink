package com.peanut.app.data.repository

import com.peanut.app.data.api.PeanutApi
import com.peanut.app.domain.models.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContractRepository @Inject constructor(
    private val api: PeanutApi
) {
    suspend fun createContract(req: CreateContractRequest): Result<ContractResponse> = runCatching {
        api.createContract(req)
    }

    suspend fun getAdminContracts(): Result<List<ContractResponse>> = runCatching {
        api.getAdminContracts()
    }

    suspend fun getContractFarmers(contractId: String): Result<List<FarmerContractFarmerResponse>> = runCatching {
        api.getContractFarmers(contractId)
    }

    suspend fun getAvailableFarmers(contractId: String): Result<List<User>> = runCatching {
        api.getAvailableFarmers(contractId)
    }

    suspend fun inviteFarmers(contractId: String, req: InviteFarmersRequest): Result<MessageResponse> = runCatching {
        api.inviteFarmers(contractId, req)
    }

    suspend fun respondContractFarmer(id: String, status: MembershipStatus): Result<MessageResponse> = runCatching {
        api.respondContractFarmer(id, RespondContractRequest(status))
    }

    suspend fun approveRenewal(contractFarmerId: String, newEndDate: String): Result<MessageResponse> = runCatching {
        api.approveRenewal(contractFarmerId, RenewContractRequest(newEndDate))
    }

    suspend fun getStaffRequests(): Result<List<StaffRequestResponse>> = runCatching {
        api.getStaffRequests()
    }

    suspend fun respondStaffRequest(staffRecordId: String, status: MembershipStatus): Result<FactoryStaffResponse> = runCatching {
        api.respondStaffRequest(staffRecordId, RespondStaffRequest(status))
    }

    suspend fun getFarmerContracts(): Result<List<FarmerContractResponse>> = runCatching {
        api.getFarmerContracts()
    }

    suspend fun requestRenewal(contractFarmerId: String): Result<MessageResponse> = runCatching {
        api.requestRenewal(contractFarmerId)
    }

    suspend fun getAvailableContracts(): Result<List<ContractWithAdminResponse>> = runCatching {
        api.getAvailableContracts()
    }

    suspend fun requestJoinContract(contractId: String): Result<MessageResponse> = runCatching {
        api.requestJoinContract(contractId)
    }

    suspend fun getFactories(): Result<List<FactoryAdminResponse>> = runCatching {
        api.getFactories()
    }

    suspend fun getMyFactory(): Result<FactoryInfoResponse?> = runCatching {
        api.getMyFactory()
    }

    suspend fun requestJoinFactory(adminId: String): Result<FactoryStaffResponse> = runCatching {
        api.requestJoinFactory(adminId)
    }

    suspend fun leaveFactory(): Result<MessageResponse> = runCatching {
        api.leaveFactory()
    }
}
