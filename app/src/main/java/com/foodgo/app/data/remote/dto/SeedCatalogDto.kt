package com.foodgo.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SeedCatalogPayload(
    val version: Int = 1,
    val city: String = "Siliguri",
    val restaurants: List<SeedRestaurantDto> = emptyList(),
    val categories: List<SeedCategoryDto> = emptyList(),
    val foodItems: List<SeedFoodItemDto> = emptyList(),
    val coupons: List<SeedCouponDto> = emptyList()
)

@Serializable
data class SeedRestaurantDto(
    val restaurantId: String,
    val name: String,
    val description: String = "",
    val address: String = "",
    val locality: String = "",
    val city: String = "Siliguri",
    val servicePinCodes: List<String> = emptyList(),
    val cuisines: List<String> = emptyList(),
    val costForTwo: Int = 0,
    val ratingAvg: Double = 0.0,
    val ratingCount: String = "",
    val imageKey: String = "food_placeholder",
    val status: String = "ACTIVE",
    val vegOnly: Boolean = false
)

@Serializable
data class SeedCategoryDto(
    val categoryId: String,
    val restaurantId: String,
    val categoryName: String,
    val sortOrder: Int = 0
)

@Serializable
data class SeedFoodItemDto(
    val foodId: String,
    val restaurantId: String,
    val categoryId: String,
    val name: String,
    val description: String = "",
    val price: Double = 0.0,
    val imageKey: String = "food_placeholder",
    val isVeg: Boolean = true,
    val availability: Boolean = true
)

@Serializable
data class SeedCouponDto(
    val couponId: String,
    val code: String,
    val description: String = "",
    val discountType: String,
    val discountValue: Double,
    val minOrderAmount: Double = 0.0,
    val maxDiscount: Double = 0.0,
    val expiryEpochMs: Long,
    val usageLimit: Int = 0,
    val usedCount: Int = 0,
    val status: String = "ACTIVE"
)
