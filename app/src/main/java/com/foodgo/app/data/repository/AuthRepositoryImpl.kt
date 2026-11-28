package com.foodgo.app.data.repository

import com.foodgo.app.core.util.AppResult
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.dao.CartDao
import com.foodgo.app.data.local.dao.CustomerLocalDao
import com.foodgo.app.data.local.dao.NotificationDao
import com.foodgo.app.data.local.dao.OrderDao
import com.foodgo.app.data.local.dao.SavedAddressDao
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.data.remote.auth.FirebaseAuthDataSource
import com.foodgo.app.data.remote.firestore.FirestoreUserDataSource
import com.foodgo.app.domain.model.AppSession
import com.foodgo.app.domain.model.CustomerUser
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.validation.PhoneValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authDataSource: FirebaseAuthDataSource,
    private val userDataSource: FirestoreUserDataSource,
    private val savedAddressDao: SavedAddressDao,
    private val cartDao: CartDao,
    private val customerLocalDao: CustomerLocalDao,
    private val orderDao: OrderDao,
    private val notificationDao: NotificationDao,
    private val userPrefsDao: UserPrefsDao,
    private val timeProvider: TimeProvider
) : AuthRepository {

    companion object {
        val DEFAULT_LOCAL_USER = CustomerUser(
            userId = "local_customer",
            name = "FoodGo Foodie",
            email = "foodie@foodgo.app",
            phone = "+91 9876543210",
            role = FirestoreCollections.ROLE_CUSTOMER,
            status = FirestoreCollections.STATUS_ACTIVE
        )
    }

    private val cachedProfile = MutableStateFlow<CustomerUser?>(DEFAULT_LOCAL_USER)

    override fun observeSession(): Flow<AppSession> {
        return combine(
            authDataSource.observeFirebaseUsers(),
            cachedProfile
        ) { firebaseUser, profile ->
            val resolved = if (firebaseUser != null) {
                if (profile != null && profile.userId == firebaseUser.uid) {
                    profile
                } else {
                    CustomerUser(
                        userId = firebaseUser.uid,
                        name = firebaseUser.displayName.orEmpty().ifBlank { "FoodGo Customer" },
                        email = firebaseUser.email.orEmpty(),
                        phone = firebaseUser.phoneNumber.orEmpty(),
                        role = FirestoreCollections.ROLE_CUSTOMER,
                        status = FirestoreCollections.STATUS_ACTIVE
                    )
                }
            } else {
                profile ?: DEFAULT_LOCAL_USER
            }
            AppSession(
                isInitialized = true,
                user = resolved,
                isFirebaseConfigured = authDataSource.isConfigured
            )
        }.onStart {
            val existing = authDataSource.currentFirebaseUser()
            if (existing != null) {
                runCatching { userDataSource.getCustomerProfile(existing.uid) }
                    .getOrNull()
                    ?.let { cachedProfile.value = it }
            } else if (cachedProfile.value == null) {
                cachedProfile.value = DEFAULT_LOCAL_USER
            }
        }
    }

    override fun currentOwnerKey(): String =
        authDataSource.currentFirebaseUser()?.uid ?: cachedProfile.value?.userId ?: DEFAULT_LOCAL_USER.userId

    override fun currentUserId(): String? =
        authDataSource.currentFirebaseUser()?.uid ?: cachedProfile.value?.userId ?: DEFAULT_LOCAL_USER.userId

    override fun isFirebaseConfigured(): Boolean = authDataSource.isConfigured

    override suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String
    ): AppResult<CustomerUser> {
        if (!authDataSource.isConfigured || !userDataSource.isAvailable) {
            return AppResult.FirebaseNotConfigured
        }
        val normalizedPhone = PhoneValidator.normalize(phone)
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()

        return try {
            val firebaseUser = authDataSource.createUserWithEmail(trimmedName, trimmedEmail, password)
            val now = timeProvider.nowEpochMs()
            val customer = CustomerUser(
                userId = firebaseUser.uid,
                name = trimmedName,
                email = trimmedEmail,
                phone = normalizedPhone,
                role = FirestoreCollections.ROLE_CUSTOMER,
                status = FirestoreCollections.STATUS_ACTIVE,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
            try {
                userDataSource.createCustomerProfile(customer)
            } catch (firestoreError: Exception) {
                // Roll back orphan auth user if Firestore Users/{uid} creation fails
                runCatching { firebaseUser.delete() }
                throw firestoreError
            }
            cachedProfile.value = customer
            AppResult.Success(customer)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Error(authDataSource.mapAuthError(e))
        }
    }

    override suspend fun login(email: String, password: String): AppResult<CustomerUser> {
        if (!authDataSource.isConfigured) {
            return AppResult.FirebaseNotConfigured
        }
        return try {
            val firebaseUser = authDataSource.signInWithEmail(email.trim(), password)
            val profile = fetchOrCreateProfile(
                uid = firebaseUser.uid,
                name = firebaseUser.displayName.orEmpty(),
                email = firebaseUser.email ?: email.trim()
            )
            cachedProfile.value = profile
            AppResult.Success(profile)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Error(authDataSource.mapAuthError(e))
        }
    }

    override suspend fun resetPassword(email: String): AppResult<Unit> {
        if (!authDataSource.isConfigured) {
            return AppResult.FirebaseNotConfigured
        }
        return try {
            authDataSource.sendPasswordResetEmail(email.trim())
            AppResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Error(authDataSource.mapAuthError(e))
        }
    }

    override suspend fun logout() {
        val outgoingUid = authDataSource.currentFirebaseUser()?.uid ?: DEFAULT_LOCAL_USER.userId
        authDataSource.signOut()
        cachedProfile.value = DEFAULT_LOCAL_USER
        clearUserScopedRoomState(outgoingUid)
    }

    override suspend fun updateProfile(name: String, phone: String): AppResult<CustomerUser> {
        val firebaseUser = authDataSource.currentFirebaseUser()
        val trimmedName = name.trim()
        val normalizedPhone = runCatching { PhoneValidator.normalize(phone) }.getOrDefault(phone.trim())
        val now = timeProvider.nowEpochMs()

        if (firebaseUser == null || !authDataSource.isConfigured || !userDataSource.isAvailable) {
            val current = cachedProfile.value ?: DEFAULT_LOCAL_USER
            val updated = current.copy(
                name = trimmedName.ifBlank { current.name },
                phone = normalizedPhone.ifBlank { current.phone },
                updatedAtEpochMs = now
            )
            cachedProfile.value = updated
            return AppResult.Success(updated)
        }

        return try {
            val existing = userDataSource.getCustomerProfile(firebaseUser.uid)
            val updated = if (existing == null) {
                val created = CustomerUser(
                    userId = firebaseUser.uid,
                    name = trimmedName,
                    email = firebaseUser.email.orEmpty(),
                    phone = normalizedPhone,
                    role = FirestoreCollections.ROLE_CUSTOMER,
                    status = FirestoreCollections.STATUS_ACTIVE,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now
                )
                userDataSource.createCustomerProfile(created)
                created
            } else {
                userDataSource.updateCustomerProfile(
                    uid = firebaseUser.uid,
                    name = trimmedName,
                    phone = normalizedPhone,
                    updatedAtEpochMs = now
                )
                existing.copy(
                    name = trimmedName,
                    phone = normalizedPhone,
                    updatedAtEpochMs = now
                )
            }
            cachedProfile.value = updated
            AppResult.Success(updated)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Error(authDataSource.mapAuthError(e))
        }
    }

    override suspend fun reauthenticateAndDeleteAccount(currentPassword: String): AppResult<Unit> {
        val outgoingUid = authDataSource.currentFirebaseUser()?.uid ?: DEFAULT_LOCAL_USER.userId
        val firebaseUser = authDataSource.currentFirebaseUser()
        if (firebaseUser != null) {
            val reauthResult = authDataSource.reauthenticateCurrentUser(currentPassword)
            if (reauthResult is AppResult.Error) return reauthResult
            if (userDataSource.isAvailable) {
                runCatching { userDataSource.deletePermittedCustomerData(outgoingUid) }
            }
            authDataSource.deleteCurrentUserAccount()
        }
        cachedProfile.value = DEFAULT_LOCAL_USER
        clearUserScopedRoomState(outgoingUid)
        return AppResult.Success(Unit)
    }

    override suspend fun refreshCurrentProfile(): AppResult<CustomerUser> {
        val currentUid = authDataSource.currentFirebaseUser()?.uid
        if (currentUid == null || !userDataSource.isAvailable) {
            return AppResult.Success(cachedProfile.value ?: DEFAULT_LOCAL_USER)
        }
        return try {
            val profile = fetchOrCreateProfile(
                uid = currentUid,
                name = authDataSource.currentFirebaseUser()?.displayName.orEmpty(),
                email = authDataSource.currentFirebaseUser()?.email.orEmpty()
            )
            cachedProfile.value = profile
            AppResult.Success(profile)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Success(cachedProfile.value ?: DEFAULT_LOCAL_USER)
        }
    }

    private suspend fun fetchOrCreateProfile(
        uid: String,
        name: String,
        email: String
    ): CustomerUser {
        if (!userDataSource.isAvailable) {
            return CustomerUser(
                userId = uid,
                name = name.ifBlank { "FoodGo Customer" },
                email = email,
                phone = ""
            )
        }
        val existing = userDataSource.getCustomerProfile(uid)
        if (existing != null) return existing

        val now = timeProvider.nowEpochMs()
        val created = CustomerUser(
            userId = uid,
            name = name.ifBlank { "FoodGo Customer" },
            email = email,
            phone = "",
            role = FirestoreCollections.ROLE_CUSTOMER,
            status = FirestoreCollections.STATUS_ACTIVE,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        runCatching { userDataSource.createCustomerProfile(created) }
        return created
    }

    private suspend fun clearUserScopedRoomState(uid: String) {
        savedAddressDao.deleteAllForUser(uid)
        cartDao.clearCartForOwner(uid)
        customerLocalDao.clearFavoritesForOwner(uid)
        customerLocalDao.clearFavoriteFoodsForOwner(uid)
        notificationDao.clearForUser(uid)
        orderDao.clearLocalOrdersForCustomer(uid)
        userPrefsDao.clearActiveAddress()
    }
}
