package com.foodgo.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.FavoriteEntity
import com.foodgo.app.data.local.entity.RecentlyViewedEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items ORDER BY addedAtEpochMs ASC")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Query("SELECT restaurantId FROM cart_items LIMIT 1")
    suspend fun getCartRestaurantId(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE foodId = :foodId")
    suspend fun deleteItem(foodId: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()
}

@Dao
interface CustomerLocalDao {
    @Query("SELECT * FROM recently_viewed ORDER BY viewedAtEpochMs DESC LIMIT :limit")
    fun observeRecentlyViewed(limit: Int = 10): Flow<List<RecentlyViewedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentlyViewed(item: RecentlyViewedEntity)

    @Query("SELECT restaurantId FROM favorites WHERE userId = :userId ORDER BY addedAtEpochMs DESC")
    fun observeFavoriteIds(userId: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE restaurantId = :restaurantId AND userId = :userId")
    suspend fun deleteFavorite(restaurantId: String, userId: String)
}
