package com.foodgo.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_addresses",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["pinCode"])
    ]
)
data class SavedAddressEntity(
    @PrimaryKey
    val addressId: String,
    val userId: String,
    val label: String,
    val recipientName: String,
    val phone: String,
    val addressLine1: String,
    val addressLine2: String?,
    val landmark: String?,
    val city: String,
    val state: String,
    val pinCode: String,
    val isDefault: Boolean,
    val updatedAt: Long,
    val syncState: String
)
