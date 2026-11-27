package com.foodgo.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.FavoriteEntity
import com.foodgo.app.data.local.entity.FavoriteFoodEntity
import com.foodgo.app.data.local.entity.RecentlyViewedEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items ORDER BY addedAtEpochMs ASC")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE ownerKey = :ownerKey ORDER BY addedAtEpochMs ASC")
    fun observeCartItemsByOwner(ownerKey: String): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE ownerKey = :ownerKey ORDER BY addedAtEpochMs ASC")
    suspend fun getCartItemsByOwner(ownerKey: String): List<CartItemEntity>

    @Query("SELECT restaurantId FROM cart_items LIMIT 1")
    suspend fun getCartRestaurantId(): String?

    @Query("SELECT restaurantId FROM cart_items WHERE ownerKey = :ownerKey LIMIT 1")
    suspend fun getCartRestaurantIdByOwner(ownerKey: String): String?

    @Query("SELECT * FROM cart_items WHERE ownerKey = :ownerKey AND foodId = :foodId LIMIT 1")
    suspend fun getCartItem(ownerKey: String, foodId: String): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE foodId = :foodId")
    suspend fun deleteItem(foodId: String)

    @Query("DELETE FROM cart_items WHERE ownerKey = :ownerKey AND foodId = :foodId")
    suspend fun deleteItemForOwner(ownerKey: String, foodId: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Query("DELETE FROM cart_items WHERE ownerKey = :ownerKey")
    suspend fun clearCartForOwner(ownerKey: String)
}

@Dao
interface CustomerLocalDao {
    @Query("SELECT * FROM recently_viewed ORDER BY viewedAtEpochMs DESC LIMIT :limit")
    fun observeRecentlyViewed(limit: Int = 10): Flow<List<RecentlyViewedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentlyViewed(item: RecentlyViewedEntity)

    @Query("DELETE FROM recently_viewed")
    suspend fun clearRecentlyViewed()

    @Query("SELECT restaurantId FROM favorites WHERE userId = :userId ORDER BY addedAtEpochMs DESC")
    fun observeFavoriteIds(userId: String): Flow<List<String>>

    @Query("SELECT restaurantId FROM favorites WHERE ownerKey = :ownerKey ORDER BY addedAtEpochMs DESC")
    fun observeFavoriteRestaurantIdsByOwner(ownerKey: String): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM favorites WHERE restaurantId = :restaurantId AND ownerKey = :ownerKey")
    suspend fun isRestaurantFavorite(restaurantId: String, ownerKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE restaurantId = :restaurantId AND userId = :userId")
    suspend fun deleteFavorite(restaurantId: String, userId: String)

    @Query("DELETE FROM favorites WHERE restaurantId = :restaurantId AND ownerKey = :ownerKey")
    suspend fun deleteFavoriteForOwner(restaurantId: String, ownerKey: String)

    @Query("DELETE FROM favorites WHERE ownerKey = :ownerKey OR userId = :ownerKey")
    suspend fun clearFavoritesForOwner(ownerKey: String)

    @Query("SELECT foodId FROM favorite_foods WHERE ownerKey = :ownerKey ORDER BY addedAtEpochMs DESC")
    fun observeFavoriteFoodIdsByOwner(ownerKey: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteFood(item: FavoriteFoodEntity)

    @Query("DELETE FROM favorite_foods WHERE foodId = :foodId AND ownerKey = :ownerKey")
    suspend fun deleteFavoriteFoodForOwner(foodId: String, ownerKey: String)

    @Query("DELETE FROM favorite_foods WHERE ownerKey = :ownerKey")
    suspend fun clearFavoriteFoodsForOwner(ownerKey: String)
}
