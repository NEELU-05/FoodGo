package com.foodgo.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.foodgo.app.data.local.dao.CartDao
import com.foodgo.app.data.local.dao.CouponDao
import com.foodgo.app.data.local.dao.CustomerLocalDao
import com.foodgo.app.data.local.dao.FoodItemDao
import com.foodgo.app.data.local.dao.RestaurantDao
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.CategoryEntity
import com.foodgo.app.data.local.entity.CouponEntity
import com.foodgo.app.data.local.entity.FavoriteEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RecentlyViewedEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.local.entity.UserPrefsEntity

@Database(
    entities = [
        RestaurantEntity::class,
        CategoryEntity::class,
        FoodItemEntity::class,
        CouponEntity::class,
        CartItemEntity::class,
        RecentlyViewedEntity::class,
        FavoriteEntity::class,
        UserPrefsEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FoodGoDatabase : RoomDatabase() {
    abstract fun userPrefsDao(): UserPrefsDao
    abstract fun restaurantDao(): RestaurantDao
    abstract fun foodItemDao(): FoodItemDao
    abstract fun couponDao(): CouponDao
    abstract fun cartDao(): CartDao
    abstract fun customerLocalDao(): CustomerLocalDao
}
