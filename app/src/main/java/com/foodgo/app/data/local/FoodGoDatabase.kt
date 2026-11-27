package com.foodgo.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.local.entity.UserPrefsEntity

@Database(
    entities = [UserPrefsEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FoodGoDatabase : RoomDatabase() {
    abstract fun userPrefsDao(): UserPrefsDao
}
