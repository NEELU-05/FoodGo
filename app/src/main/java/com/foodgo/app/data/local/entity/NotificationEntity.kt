package com.foodgo.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["createdAtEpochMs"])
    ]
)
data class NotificationEntity(
    @PrimaryKey
    val notificationId: String,
    val userId: String,
    val orderId: String?,
    val title: String,
    val message: String,
    val notificationType: String,
    val isRead: Boolean,
    val createdAtEpochMs: Long
)
