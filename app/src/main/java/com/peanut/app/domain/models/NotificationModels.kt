package com.peanut.app.domain.models

import kotlinx.serialization.Serializable

@Serializable
data class NotificationResponse(
    val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val read: Boolean
)
