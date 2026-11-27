package com.foodgo.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_prefs")
data class UserPrefsEntity(
    @PrimaryKey
    val id: Int = 1,
    val activeCity: String = "Siliguri",
    val activePinCode: String = "734001",
    val vegOnlyFilter: Boolean = false,
    val notificationsEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val hasConfirmedLocation: Boolean = false,
    @ColumnInfo(defaultValue = "NULL")
    val activeAddressId: String? = null,
    @ColumnInfo(defaultValue = "'SYSTEM'")
    val themeMode: String = "SYSTEM"
)
