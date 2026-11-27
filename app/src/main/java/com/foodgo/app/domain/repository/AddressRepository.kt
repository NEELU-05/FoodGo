package com.foodgo.app.domain.repository

import com.foodgo.app.core.util.AppResult
import com.foodgo.app.data.local.entity.SavedAddressEntity
import com.foodgo.app.data.local.entity.UserPrefsEntity
import kotlinx.coroutines.flow.Flow

data class SaveAddressRequest(
    val addressId: String? = null,
    val label: String,
    val recipientName: String,
    val phone: String,
    val addressLine1: String,
    val addressLine2: String? = null,
    val landmark: String? = null,
    val city: String,
    val state: String = "West Bengal",
    val pinCode: String,
    val makeDefault: Boolean = false
)

interface AddressRepository {
    fun observePrefs(): Flow<UserPrefsEntity?>
    fun observeAddresses(userId: String): Flow<List<SavedAddressEntity>>
    suspend fun getAddressById(addressId: String): SavedAddressEntity?
    suspend fun confirmOnboardingLocation(
        city: String,
        pinCode: String,
        selectedAddressId: String? = null
    )
    suspend fun syncFromRemote(userId: String): AppResult<Unit>
    suspend fun saveAddress(userId: String, request: SaveAddressRequest): AppResult<SavedAddressEntity>
    suspend fun deleteAddress(userId: String, addressId: String): AppResult<Unit>
    suspend fun setDefaultAddress(userId: String, addressId: String): AppResult<Unit>
}
