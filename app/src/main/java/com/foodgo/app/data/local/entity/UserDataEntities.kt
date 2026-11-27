package com.foodgo.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cart_items",
    indices = [Index(value = ["restaurantId"])]
)
data class CartItemEntity(
    @PrimaryKey
    val foodId: String,
    val restaurantId: String,
    val restaurantName: String,
    val foodName: String,
    val priceSnapshot: Double,
    val quantity: Int,
    val isVeg: Boolean,
    val imageKey: String,
    val addedAtEpochMs: Long
)

@Entity(
    tableName = "recently_viewed",
    indices = [Index(value = ["viewedAtEpochMs"])]
)
data class RecentlyViewedEntity(
    @PrimaryKey
    val foodId: String,
    val restaurantId: String,
    val foodName: String,
    val price: Double,
    val imageKey: String,
    val isVeg: Boolean,
    val viewedAtEpochMs: Long
)

@Entity(
    tableName = "favorites",
    indices = [Index(value = ["userId"])]
)
data class FavoriteEntity(
    @PrimaryKey
    val restaurantId: String,
    val userId: String,
    val addedAtEpochMs: Long
)
