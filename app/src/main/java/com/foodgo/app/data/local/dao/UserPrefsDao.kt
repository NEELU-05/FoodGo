package com.foodgo.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.foodgo.app.data.local.entity.UserPrefsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserPrefsDao {
    @Query("SELECT * FROM user_prefs WHERE id = 1")
    fun observePrefs(): Flow<UserPrefsEntity?>

    @Query("SELECT * FROM user_prefs WHERE id = 1")
    suspend fun getPrefs(): UserPrefsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(prefs: UserPrefsEntity)

    @Query(
        "UPDATE user_prefs SET activeCity = :city, activePinCode = :pinCode, " +
            "hasConfirmedLocation = :confirmed, activeAddressId = :activeAddressId WHERE id = 1"
    )
    suspend fun updateLocation(
        city: String,
        pinCode: String,
        confirmed: Boolean,
        activeAddressId: String?
    )

    @Query("UPDATE user_prefs SET notificationsEnabled = :enabled WHERE id = 1")
    suspend fun updateNotificationsEnabled(enabled: Boolean)

    @Query("UPDATE user_prefs SET themeMode = :themeMode WHERE id = 1")
    suspend fun updateThemeMode(themeMode: String)

    @Query("UPDATE user_prefs SET activeAddressId = NULL WHERE id = 1")
    suspend fun clearActiveAddress()
}
