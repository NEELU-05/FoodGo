package com.foodgo.app.di

import android.content.Context
import androidx.room.Room
import com.foodgo.app.data.local.FoodGoDatabase
import com.foodgo.app.data.local.dao.CartDao
import com.foodgo.app.data.local.dao.CouponDao
import com.foodgo.app.data.local.dao.CustomerLocalDao
import com.foodgo.app.data.local.dao.FoodItemDao
import com.foodgo.app.data.local.dao.NotificationDao
import com.foodgo.app.data.local.dao.OrderDao
import com.foodgo.app.data.local.dao.RestaurantDao
import com.foodgo.app.data.local.dao.SavedAddressDao
import com.foodgo.app.data.local.dao.UserPrefsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideFoodGoDatabase(@ApplicationContext context: Context): FoodGoDatabase {
        return Room.databaseBuilder(
            context,
            FoodGoDatabase::class.java,
            "foodgo.db"
        ).build()
    }

    @Provides
    @Singleton
    fun provideUserPrefsDao(database: FoodGoDatabase): UserPrefsDao = database.userPrefsDao()

    @Provides
    @Singleton
    fun provideRestaurantDao(database: FoodGoDatabase): RestaurantDao = database.restaurantDao()

    @Provides
    @Singleton
    fun provideFoodItemDao(database: FoodGoDatabase): FoodItemDao = database.foodItemDao()

    @Provides
    @Singleton
    fun provideCouponDao(database: FoodGoDatabase): CouponDao = database.couponDao()

    @Provides
    @Singleton
    fun provideCartDao(database: FoodGoDatabase): CartDao = database.cartDao()

    @Provides
    @Singleton
    fun provideCustomerLocalDao(database: FoodGoDatabase): CustomerLocalDao = database.customerLocalDao()

    @Provides
    @Singleton
    fun provideSavedAddressDao(database: FoodGoDatabase): SavedAddressDao = database.savedAddressDao()

    @Provides
    @Singleton
    fun provideOrderDao(database: FoodGoDatabase): OrderDao = database.orderDao()

    @Provides
    @Singleton
    fun provideNotificationDao(database: FoodGoDatabase): NotificationDao = database.notificationDao()
}
