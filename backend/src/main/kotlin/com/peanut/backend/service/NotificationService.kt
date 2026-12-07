package com.peanut.backend.service

import com.peanut.backend.db.*
import com.peanut.backend.models.*
import com.peanut.backend.plugins.ApiException
import io.ktor.http.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq

class NotificationService {

    suspend fun getNotifications(userId: String): List<NotificationResponse> = DatabaseFactory.dbQuery {
        NotificationsTable.selectAll()
            .where { NotificationsTable.userId eq userId }
            .orderBy(NotificationsTable.createdAt, SortOrder.DESC)
            .map { row ->
                NotificationResponse(
                    id = row[NotificationsTable.id],
                    userId = row[NotificationsTable.userId],
                    title = row[NotificationsTable.title],
                    body = row[NotificationsTable.body],
                    createdAt = row[NotificationsTable.createdAt],
                    read = row[NotificationsTable.read]
                )
            }
    }

    suspend fun markAsRead(notificationId: String, userId: String) = DatabaseFactory.dbQuery {
        val row = NotificationsTable.selectAll().where { NotificationsTable.id eq notificationId }.singleOrNull()
            ?: throw ApiException(HttpStatusCode.NotFound, "Notification not found")
        if (row[NotificationsTable.userId] != userId) {
            throw ApiException(HttpStatusCode.Forbidden, "Not authorized")
        }

        NotificationsTable.update({ NotificationsTable.id eq notificationId }) {
            it[read] = true
        }
    }
}
