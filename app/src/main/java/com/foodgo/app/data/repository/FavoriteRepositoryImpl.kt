package com.foodgo.app.data.repository

import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.dao.CustomerLocalDao
import com.foodgo.app.data.local.entity.FavoriteEntity
import com.foodgo.app.data.local.entity.FavoriteFoodEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RecentlyViewedEntity
import com.foodgo.app.domain.repository.FavoriteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavoriteRepositoryImpl @Inject constructor(
    private val customerLocalDao: CustomerLocalDao,
    private val timeProvider: TimeProvider
) : FavoriteRepository {

    override fun observeFavoriteRestaurantIds(ownerKey: String): Flow<List<String>> =
        customerLocalDao.observeFavoriteRestaurantIdsByOwner(ownerKey)

    override fun observeFavoriteFoodIds(ownerKey: String): Flow<List<String>> =
        customerLocalDao.observeFavoriteFoodIdsByOwner(ownerKey)

    override fun observeRecentlyViewed(limit: Int): Flow<List<RecentlyViewedEntity>> =
        customerLocalDao.observeRecentlyViewed(limit)

    override suspend fun toggleRestaurantFavorite(ownerKey: String, restaurantId: String) {
        val exists = customerLocalDao.isRestaurantFavorite(restaurantId, ownerKey) > 0
        if (exists) {
            customerLocalDao.deleteFavoriteForOwner(restaurantId, ownerKey)
        } else {
            customerLocalDao.insertFavorite(
                FavoriteEntity(
                    restaurantId = restaurantId,
                    userId = ownerKey,
                    addedAtEpochMs = timeProvider.nowEpochMs(),
                    ownerKey = ownerKey
                )
            )
        }
    }

    override suspend fun toggleFoodFavorite(ownerKey: String, restaurantId: String, foodId: String) {
        val current = customerLocalDao.observeFavoriteFoodIdsByOwner(ownerKey).firstOrNull().orEmpty()
        if (foodId in current) {
            customerLocalDao.deleteFavoriteFoodForOwner(foodId, ownerKey)
        } else {
            customerLocalDao.insertFavoriteFood(
                FavoriteFoodEntity(
                    foodId = foodId,
                    restaurantId = restaurantId,
                    ownerKey = ownerKey,
                    addedAtEpochMs = timeProvider.nowEpochMs()
                )
            )
        }
    }

    override suspend fun recordRecentlyViewed(item: FoodItemEntity) {
        customerLocalDao.upsertRecentlyViewed(
            RecentlyViewedEntity(
                foodId = item.foodId,
                restaurantId = item.restaurantId,
                foodName = item.name,
                price = item.price,
                imageKey = item.imageKey,
                isVeg = item.isVeg,
                viewedAtEpochMs = timeProvider.nowEpochMs()
            )
        )
    }

    override suspend fun clearRecentlyViewed() {
        customerLocalDao.clearRecentlyViewed()
    }
}
