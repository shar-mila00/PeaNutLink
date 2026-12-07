package com.peanut.backend.models

import kotlinx.serialization.Serializable

/**
 * Shared Enums across backend and mobile application.
 * Names match the master specification exactly.
 */

@Serializable
enum class Role {
    FARMER,
    ADMIN,
    STAFF,
    DRIVER
}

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
enum class TransportStatus {
    PENDING,
    APPROVED,
    REJECTED,
    INCOMING,
    COMPLETED
}

@Serializable
enum class PaymentStatus {
    PENDING,
    APPROVED,
    PAID,
    REJECTED
}

@Serializable
enum class MoneyRequestStatus {
    PENDING,
    APPROVED,
    REJECTED
}
