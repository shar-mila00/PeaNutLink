package com.peanut.app.domain.models

import kotlinx.serialization.Serializable

@Serializable
enum class MembershipStatus {
    INVITED,
    REQUESTED,
    ACCEPTED,
    DECLINED
}

@Serializable
enum class ContractStatus {
    ACTIVE,
    EXPIRED
}

@Serializable
data class CreateContractRequest(
    val name: String,
    val description: String,
    val startDate: String,
    val endDate: String
)

@Serializable
data class ContractResponse(
    val id: String,
    val adminId: String,
    val adminName: String? = null,
    val name: String,
    val description: String,
    val startDate: String,
    val endDate: String,
    val status: ContractStatus,
    val acceptedFarmerCount: Int = 0
)

@Serializable
data class FarmerContractFarmerResponse(
    val contractFarmerId: String,
    val contractId: String,
    val farmer: User,
    val status: MembershipStatus,
    val renewalRequested: Boolean
)

@Serializable
data class InviteFarmersRequest(
    val farmerIds: List<String>
)

@Serializable
data class RespondContractRequest(
    val status: MembershipStatus
)

@Serializable
data class RenewContractRequest(
    val newEndDate: String
)

@Serializable
data class FarmerContractResponse(
    val contractFarmerId: String,
    val contractId: String,
    val name: String,
    val description: String,
    val startDate: String,
    val endDate: String,
    val status: ContractStatus,
    val factoryName: String,
    val adminId: String,
    val membershipStatus: MembershipStatus,
    val renewalRequested: Boolean,
    val expiringSoon: Boolean
)

@Serializable
data class ContractWithAdminResponse(
    val id: String,
    val name: String,
    val description: String,
    val startDate: String,
    val endDate: String,
    val adminName: String,
    val adminId: String
)

@Serializable
data class FactoryAdminResponse(
    val adminId: String,
    val name: String,
    val email: String,
    val phone: String,
    val ratingAverage: Double
)

@Serializable
data class FactoryInfoResponse(
    val adminId: String,
    val adminName: String,
    val status: MembershipStatus,
    val recordId: String
)

@Serializable
data class FactoryStaffResponse(
    val id: String,
    val adminId: String,
    val staffId: String,
    val status: MembershipStatus
)

@Serializable
data class StaffRequestResponse(
    val id: String,
    val staff: User,
    val status: MembershipStatus
)

@Serializable
data class RespondStaffRequest(
    val status: MembershipStatus
)

@Serializable
data class MessageResponse(
    val message: String
)
