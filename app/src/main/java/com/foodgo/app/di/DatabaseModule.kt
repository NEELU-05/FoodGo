package com.foodgo.app.di

import android.content.Context
import androidx.room.Room
import com.foodgo.app.data.local.FoodGoDatabase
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
    fun provideUserPrefsDao(database: FoodGoDatabase): UserPrefsDao {
        return database.userPrefsDao()
    }
}
