package com.foodgo.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.foodgo.app.data.local.entity.CategoryEntity
import com.foodgo.app.data.local.entity.CouponEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RestaurantDao {
    @Query("SELECT * FROM restaurants ORDER BY ratingAvg DESC, name ASC")
    fun observeAll(): Flow<List<RestaurantEntity>>

    @Query("SELECT COUNT(*) FROM restaurants")
    suspend fun count(): Int

    @Query("SELECT MAX(syncedAtEpochMs) FROM restaurants")
    suspend fun latestSyncedAtEpochMs(): Long?

    @Query("SELECT * FROM restaurants WHERE restaurantId = :id LIMIT 1")
    suspend fun getById(id: String): RestaurantEntity?

    @Query("SELECT * FROM restaurants WHERE restaurantId = :id LIMIT 1")
    fun observeById(id: String): Flow<RestaurantEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<RestaurantEntity>)
}

@Dao
interface FoodItemDao {
    @Query("SELECT * FROM food_items ORDER BY name ASC")
    fun observeAllFoodItems(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE restaurantId = :restaurantId ORDER BY name ASC")
    fun observeByRestaurant(restaurantId: String): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE foodId = :foodId LIMIT 1")
    fun observeById(foodId: String): Flow<FoodItemEntity?>

    @Query("SELECT * FROM food_items WHERE foodId = :foodId LIMIT 1")
    suspend fun getById(foodId: String): FoodItemEntity?

    @Query("SELECT * FROM categories WHERE restaurantId = :restaurantId ORDER BY sortOrder ASC, categoryName ASC")
    fun observeCategories(restaurantId: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, categoryName ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM food_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFoodItems(items: List<FoodItemEntity>)

    @Query(
        "SELECT * FROM food_items " +
            "WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' " +
            "ORDER BY name ASC"
    )
    fun searchByQuery(query: String): Flow<List<FoodItemEntity>>
}

@Dao
interface CouponDao {
    @Query("SELECT * FROM coupons WHERE status = 'ACTIVE' ORDER BY minOrderAmount ASC")
    fun observeActiveCoupons(): Flow<List<CouponEntity>>

    @Query("SELECT * FROM coupons WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun getByCode(code: String): CouponEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CouponEntity>)
}
