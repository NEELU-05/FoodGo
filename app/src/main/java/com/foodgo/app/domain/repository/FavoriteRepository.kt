package com.foodgo.app.domain.repository

import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RecentlyViewedEntity
import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {
    fun observeFavoriteRestaurantIds(ownerKey: String): Flow<List<String>>
    fun observeFavoriteFoodIds(ownerKey: String): Flow<List<String>>
    fun observeRecentlyViewed(limit: Int = 10): Flow<List<RecentlyViewedEntity>>

    suspend fun toggleRestaurantFavorite(ownerKey: String, restaurantId: String)
    suspend fun toggleFoodFavorite(ownerKey: String, restaurantId: String, foodId: String)
    suspend fun recordRecentlyViewed(item: FoodItemEntity)
    suspend fun clearRecentlyViewed()
}
