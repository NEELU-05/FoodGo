package com.foodgo.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "order_item_snapshots",
    indices = [Index(value = ["orderId"])]
)
data class OrderItemSnapshotEntity(
    @PrimaryKey
    val itemSnapshotId: String,
    val orderId: String,
    val foodItemId: String,
    val foodNameSnapshot: String,
    val imageAssetKey: String,
    val unitPricePaise: Long,
    val quantity: Int,
    val lineTotalPaise: Long,
    val isVeg: Boolean
)
