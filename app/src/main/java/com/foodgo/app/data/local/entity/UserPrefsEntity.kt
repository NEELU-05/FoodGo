package com.foodgo.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_prefs")
data class UserPrefsEntity(
    @PrimaryKey
    val id: Int = 1,
    val activeCity: String = "Siliguri",
    val activePinCode: String = "734001",
    val vegOnlyFilter: Boolean = false,
    val notificationsEnabled: Boolean = true
)
