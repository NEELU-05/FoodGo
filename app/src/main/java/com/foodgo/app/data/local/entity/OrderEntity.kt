package com.foodgo.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "orders",
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["createdAtEpochMs"])
    ]
)
data class OrderEntity(
    @PrimaryKey
    val orderId: String,
    val customerId: String,
    val restaurantId: String,
    val restaurantName: String,
    val status: String,
    val paymentMethod: String,
    val paymentStatus: String,
    val subtotalPaise: Long,
    val discountPaise: Long,
    val deliveryFeePaise: Long,
    val taxPaise: Long,
    val totalPaise: Long,
    val couponCode: String?,
    val recipientName: String,
    val deliveryAddressSummary: String,
    val deliveryPinCode: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val nextTransitionAtEpochMs: Long?,
    val cancellationReason: String?,
    val demoFlag: Boolean,
    val hasReview: Boolean,
    val syncState: String
)
