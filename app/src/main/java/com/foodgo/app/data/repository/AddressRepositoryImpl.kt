package com.foodgo.app.data.repository

import com.foodgo.app.core.util.AppResult
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.dao.SavedAddressDao
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.local.entity.SavedAddressEntity
import com.foodgo.app.data.local.entity.UserPrefsEntity
import com.foodgo.app.data.remote.firestore.FirestoreAddressDataSource
import com.foodgo.app.domain.repository.AddressRepository
import com.foodgo.app.domain.repository.SaveAddressRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AddressRepositoryImpl @Inject constructor(
    private val savedAddressDao: SavedAddressDao,
    private val userPrefsDao: UserPrefsDao,
    private val remoteDataSource: FirestoreAddressDataSource,
    private val timeProvider: TimeProvider
) : AddressRepository {

    override fun observePrefs(): Flow<UserPrefsEntity?> = userPrefsDao.observePrefs()

    override fun observeAddresses(userId: String): Flow<List<SavedAddressEntity>> =
        savedAddressDao.observeAddressesForUser(userId)

    override suspend fun getAddressById(addressId: String): SavedAddressEntity? =
        savedAddressDao.getById(addressId)

    override suspend fun confirmOnboardingLocation(
        city: String,
        pinCode: String,
        selectedAddressId: String?
    ) {
        val current = userPrefsDao.getPrefs()
        val trimmedCity = city.trim().ifBlank { "Siliguri" }
        val trimmedPin = pinCode.trim()
        if (current == null) {
            userPrefsDao.upsert(
                UserPrefsEntity(
                    activeCity = trimmedCity,
                    activePinCode = trimmedPin,
                    hasConfirmedLocation = true,
                    activeAddressId = selectedAddressId
                )
            )
        } else {
            userPrefsDao.updateLocation(
                city = trimmedCity,
                pinCode = trimmedPin,
                confirmed = true,
                activeAddressId = selectedAddressId
            )
        }
    }

    override suspend fun syncFromRemote(userId: String): AppResult<Unit> {
        if (!remoteDataSource.isAvailable) {
            return AppResult.FirebaseNotConfigured
        }
        return try {
            val remoteList = remoteDataSource.fetchUserAddresses(userId)
            if (remoteList.isNotEmpty()) {
                savedAddressDao.upsertAll(remoteList)
                val active = remoteList.firstOrNull { it.isDefault } ?: remoteList.first()
                confirmOnboardingLocation(active.city, active.pinCode, active.addressId)
            }
            AppResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to sync delivery addresses.")
        }
    }

    override suspend fun saveAddress(
        userId: String,
        request: SaveAddressRequest
    ): AppResult<SavedAddressEntity> {
        val now = timeProvider.nowEpochMs()
        val existingList = savedAddressDao.getAddressesForUser(userId)
        val addressId = request.addressId ?: "addr_${UUID.randomUUID().toString().take(12)}"
        val shouldBeDefault = request.makeDefault || existingList.isEmpty()

        val initialEntity = SavedAddressEntity(
            addressId = addressId,
            userId = userId,
            label = request.label.trim().ifBlank { "Home" },
            recipientName = request.recipientName.trim(),
            phone = request.phone.trim(),
            addressLine1 = request.addressLine1.trim(),
            addressLine2 = request.addressLine2?.trim()?.takeIf { it.isNotEmpty() },
            landmark = request.landmark?.trim()?.takeIf { it.isNotEmpty() },
            city = request.city.trim(),
            state = request.state.trim().ifBlank { "West Bengal" },
            pinCode = request.pinCode.trim(),
            isDefault = shouldBeDefault,
            updatedAt = now,
            syncState = if (remoteDataSource.isAvailable) "PENDING" else "LOCAL_ONLY"
        )

        savedAddressDao.upsert(initialEntity)
        if (shouldBeDefault) {
            savedAddressDao.setDefaultAddress(userId, addressId, now)
            confirmOnboardingLocation(initialEntity.city, initialEntity.pinCode, addressId)
        }

        if (!remoteDataSource.isAvailable) {
            return AppResult.Success(initialEntity)
        }

        return try {
            remoteDataSource.upsertAddress(initialEntity.copy(syncState = "SYNCED"))
            if (shouldBeDefault) {
                remoteDataSource.setDefaultAddress(userId, addressId, now)
            }
            val synced = initialEntity.copy(syncState = "SYNCED")
            savedAddressDao.upsert(synced)
            AppResult.Success(synced)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            // Retain saved Room record cleanly even if remote sync fails
            AppResult.Success(initialEntity)
        }
    }

    override suspend fun deleteAddress(userId: String, addressId: String): AppResult<Unit> {
        val prefs = userPrefsDao.getPrefs()
        val wasActive = prefs?.activeAddressId == addressId

        savedAddressDao.deleteById(addressId, userId)
        val remaining = savedAddressDao.getAddressesForUser(userId)

        if (wasActive || remaining.none { it.isDefault }) {
            val nextDefault = remaining.firstOrNull()
            if (nextDefault != null) {
                val now = timeProvider.nowEpochMs()
                savedAddressDao.setDefaultAddress(userId, nextDefault.addressId, now)
                confirmOnboardingLocation(nextDefault.city, nextDefault.pinCode, nextDefault.addressId)
                if (remoteDataSource.isAvailable) {
                    runCatching {
                        remoteDataSource.setDefaultAddress(userId, nextDefault.addressId, now)
                    }
                }
            } else {
                confirmOnboardingLocation("Siliguri", "734001", null)
            }
        }

        if (remoteDataSource.isAvailable) {
            runCatching { remoteDataSource.deleteAddress(addressId) }
        }
        return AppResult.Success(Unit)
    }

    override suspend fun setDefaultAddress(userId: String, addressId: String): AppResult<Unit> {
        val target = savedAddressDao.getById(addressId)
            ?: return AppResult.Error("Delivery address not found.")
        val now = timeProvider.nowEpochMs()
        savedAddressDao.setDefaultAddress(userId, addressId, now)
        confirmOnboardingLocation(target.city, target.pinCode, addressId)

        if (remoteDataSource.isAvailable) {
            runCatching { remoteDataSource.setDefaultAddress(userId, addressId, now) }
        }
        return AppResult.Success(Unit)
    }
}
