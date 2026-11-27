package com.foodgo.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "restaurants")
data class RestaurantEntity(
    @PrimaryKey
    val restaurantId: String,
    val name: String,
    val description: String,
    val address: String,
    val locality: String,
    val city: String,
    val servicePinCodesCsv: String,
    val cuisinesCsv: String,
    val costForTwo: Int,
    val ratingAvg: Double,
    val ratingCount: String,
    val imageKey: String,
    val status: String,
    val vegOnly: Boolean,
    val syncedAtEpochMs: Long
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["restaurantId"])]
)
data class CategoryEntity(
    @PrimaryKey
    val categoryId: String,
    val restaurantId: String,
    val categoryName: String,
    val sortOrder: Int
)

@Entity(
    tableName = "food_items",
    indices = [
        Index(value = ["restaurantId"]),
        Index(value = ["categoryId"])
    ]
)
data class FoodItemEntity(
    @PrimaryKey
    val foodId: String,
    val restaurantId: String,
    val categoryId: String,
    val name: String,
    val description: String,
    val price: Double,
    val imageKey: String,
    val isVeg: Boolean,
    val availability: Boolean
)

@Entity(
    tableName = "coupons",
    indices = [Index(value = ["code"], unique = true)]
)
data class CouponEntity(
    @PrimaryKey
    val couponId: String,
    val code: String,
    val description: String,
    val discountType: String,
    val discountValue: Double,
    val minOrderAmount: Double,
    val maxDiscount: Double,
    val expiryEpochMs: Long,
    val usageLimit: Int,
    val usedCount: Int,
    val status: String
)
