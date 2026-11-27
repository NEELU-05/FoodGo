package com.foodgo.app.data.repository

import androidx.room.withTransaction
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.FoodGoDatabase
import com.foodgo.app.data.local.dao.CartDao
import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.domain.repository.AddToCartResult
import com.foodgo.app.domain.repository.CartRepository
import com.foodgo.app.domain.repository.PendingCartAdd
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CartRepositoryImpl @Inject constructor(
    private val database: FoodGoDatabase,
    private val cartDao: CartDao,
    private val timeProvider: TimeProvider
) : CartRepository {

    override fun observeCart(ownerKey: String): Flow<List<CartItemEntity>> =
        cartDao.observeCartItemsByOwner(ownerKey)

    override suspend fun getCartItems(ownerKey: String): List<CartItemEntity> =
        cartDao.getCartItemsByOwner(ownerKey)

    override suspend fun addItem(
        ownerKey: String,
        restaurant: RestaurantEntity,
        foodItem: FoodItemEntity,
        quantityDelta: Int
    ): AddToCartResult {
        if (!foodItem.availability || restaurant.status != FirestoreCollections.STATUS_ACTIVE || quantityDelta <= 0) {
            return AddToCartResult.Unavailable
        }

        return database.withTransaction {
            val currentItems = cartDao.getCartItemsByOwner(ownerKey)
            val existingFirst = currentItems.firstOrNull()
            if (existingFirst != null && existingFirst.restaurantId != restaurant.restaurantId) {
                return@withTransaction AddToCartResult.RestaurantConflict(
                    existingRestaurantId = existingFirst.restaurantId,
                    existingRestaurantName = existingFirst.restaurantName,
                    newRestaurantName = restaurant.name,
                    pendingAdd = PendingCartAdd(
                        restaurantId = restaurant.restaurantId,
                        restaurantName = restaurant.name,
                        foodItem = foodItem,
                        quantity = quantityDelta
                    )
                )
            }

            val existingItem = cartDao.getCartItem(ownerKey, foodItem.foodId)
            val newQty = (existingItem?.quantity ?: 0) + quantityDelta
            cartDao.upsertItem(
                CartItemEntity(
                    foodId = foodItem.foodId,
                    restaurantId = restaurant.restaurantId,
                    restaurantName = restaurant.name,
                    foodName = foodItem.name,
                    priceSnapshot = foodItem.price,
                    quantity = newQty,
                    isVeg = foodItem.isVeg,
                    imageKey = foodItem.imageKey,
                    addedAtEpochMs = existingItem?.addedAtEpochMs ?: timeProvider.nowEpochMs(),
                    ownerKey = ownerKey
                )
            )
            AddToCartResult.Added
        }
    }

    override suspend fun replaceCartAndAdd(ownerKey: String, pending: PendingCartAdd) {
        database.withTransaction {
            cartDao.clearCartForOwner(ownerKey)
            cartDao.upsertItem(
                CartItemEntity(
                    foodId = pending.foodItem.foodId,
                    restaurantId = pending.restaurantId,
                    restaurantName = pending.restaurantName,
                    foodName = pending.foodItem.name,
                    priceSnapshot = pending.foodItem.price,
                    quantity = pending.quantity.coerceAtLeast(1),
                    isVeg = pending.foodItem.isVeg,
                    imageKey = pending.foodItem.imageKey,
                    addedAtEpochMs = timeProvider.nowEpochMs(),
                    ownerKey = ownerKey
                )
            )
        }
    }

    override suspend fun updateQuantity(ownerKey: String, foodId: String, newQuantity: Int) {
        if (newQuantity <= 0) {
            cartDao.deleteItemForOwner(ownerKey, foodId)
            return
        }
        val existing = cartDao.getCartItem(ownerKey, foodId) ?: return
        cartDao.upsertItem(existing.copy(quantity = newQuantity))
    }

    override suspend fun removeItem(ownerKey: String, foodId: String) {
        cartDao.deleteItemForOwner(ownerKey, foodId)
    }

    override suspend fun clearCart(ownerKey: String) {
        cartDao.clearCartForOwner(ownerKey)
    }
}
