package com.foodgo.app.domain.repository

import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import kotlinx.coroutines.flow.Flow

data class PendingCartAdd(
    val restaurantId: String,
    val restaurantName: String,
    val foodItem: FoodItemEntity,
    val quantity: Int
)

sealed interface AddToCartResult {
    data object Added : AddToCartResult
    data object Unavailable : AddToCartResult
    data class RestaurantConflict(
        val existingRestaurantId: String,
        val existingRestaurantName: String,
        val newRestaurantName: String,
        val pendingAdd: PendingCartAdd
    ) : AddToCartResult
}

interface CartRepository {
    fun observeCart(ownerKey: String): Flow<List<CartItemEntity>>
    suspend fun getCartItems(ownerKey: String): List<CartItemEntity>
    suspend fun addItem(
        ownerKey: String,
        restaurant: RestaurantEntity,
        foodItem: FoodItemEntity,
        quantityDelta: Int = 1
    ): AddToCartResult

    suspend fun replaceCartAndAdd(ownerKey: String, pending: PendingCartAdd)
    suspend fun updateQuantity(ownerKey: String, foodId: String, newQuantity: Int)
    suspend fun removeItem(ownerKey: String, foodId: String)
    suspend fun clearCart(ownerKey: String)
}
