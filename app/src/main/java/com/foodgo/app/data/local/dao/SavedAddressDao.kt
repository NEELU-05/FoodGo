package com.foodgo.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.foodgo.app.data.local.entity.SavedAddressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedAddressDao {
    @Query("SELECT * FROM saved_addresses WHERE userId = :userId ORDER BY isDefault DESC, updatedAt DESC")
    fun observeAddressesForUser(userId: String): Flow<List<SavedAddressEntity>>

    @Query("SELECT * FROM saved_addresses WHERE userId = :userId ORDER BY isDefault DESC, updatedAt DESC")
    suspend fun getAddressesForUser(userId: String): List<SavedAddressEntity>

    @Query("SELECT * FROM saved_addresses WHERE addressId = :addressId LIMIT 1")
    suspend fun getById(addressId: String): SavedAddressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(address: SavedAddressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(addresses: List<SavedAddressEntity>)

    @Query("UPDATE saved_addresses SET isDefault = 0 WHERE userId = :userId")
    suspend fun clearDefaultsForUser(userId: String)

    @Query("UPDATE saved_addresses SET isDefault = 1, updatedAt = :updatedAt WHERE addressId = :addressId AND userId = :userId")
    suspend fun markDefault(addressId: String, userId: String, updatedAt: Long)

    @Transaction
    suspend fun setDefaultAddress(userId: String, addressId: String, updatedAt: Long) {
        clearDefaultsForUser(userId)
        markDefault(addressId, userId, updatedAt)
    }

    @Query("DELETE FROM saved_addresses WHERE addressId = :addressId AND userId = :userId")
    suspend fun deleteById(addressId: String, userId: String)

    @Query("DELETE FROM saved_addresses WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}
