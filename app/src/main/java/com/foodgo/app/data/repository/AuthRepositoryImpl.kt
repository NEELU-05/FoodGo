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

    private val cachedProfile = MutableStateFlow<CustomerUser?>(null)

    override fun observeSession(): Flow<AppSession> {
        return combine(
            authDataSource.observeFirebaseUsers(),
            cachedProfile
        ) { firebaseUser, profile ->
            if (firebaseUser == null) {
                AppSession(
                    isInitialized = true,
                    user = null,
                    isFirebaseConfigured = authDataSource.isConfigured
                )
            } else {
                val resolved = if (profile != null && profile.userId == firebaseUser.uid) {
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
                AppSession(
                    isInitialized = true,
                    user = resolved,
                    isFirebaseConfigured = authDataSource.isConfigured
                )
            }
        }.onStart {
            val existing = authDataSource.currentFirebaseUser()
            if (existing != null) {
                runCatching { userDataSource.getCustomerProfile(existing.uid) }
                    .getOrNull()
                    ?.let { cachedProfile.value = it }
            }
        }
    }

    override fun currentOwnerKey(): String =
        authDataSource.currentFirebaseUser()?.uid ?: AppSession.GUEST_OWNER_KEY

    override fun currentUserId(): String? = authDataSource.currentFirebaseUser()?.uid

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
        val outgoingUid = authDataSource.currentFirebaseUser()?.uid
        authDataSource.signOut()
        cachedProfile.value = null
        if (outgoingUid != null) {
            clearUserScopedRoomState(outgoingUid)
        }
    }

    override suspend fun updateProfile(name: String, phone: String): AppResult<CustomerUser> {
        if (!authDataSource.isConfigured || !userDataSource.isAvailable) {
            return AppResult.FirebaseNotConfigured
        }
        val firebaseUser = authDataSource.currentFirebaseUser()
            ?: return AppResult.Error("Sign in to update your customer profile.")

        val trimmedName = name.trim()
        val normalizedPhone = PhoneValidator.normalize(phone)
        val now = timeProvider.nowEpochMs()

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
        if (!authDataSource.isConfigured || !userDataSource.isAvailable) {
            return AppResult.FirebaseNotConfigured
        }
        val firebaseUser = authDataSource.currentFirebaseUser()
            ?: return AppResult.Error("No signed-in customer session.")
        val uid = firebaseUser.uid

        return try {
            authDataSource.reauthenticateCurrentUser(currentPassword)
            // Delete permitted Firestore records BEFORE deleting Auth user
            userDataSource.deletePermittedCustomerData(uid)
            authDataSource.deleteCurrentUserAccount()
            cachedProfile.value = null
            clearUserScopedRoomState(uid)
            AppResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Error(authDataSource.mapAuthError(e))
        }
    }

    override suspend fun refreshCurrentProfile(): AppResult<CustomerUser> {
        if (!authDataSource.isConfigured) {
            return AppResult.FirebaseNotConfigured
        }
        val firebaseUser = authDataSource.currentFirebaseUser()
            ?: return AppResult.Error("Not signed in.")
        return try {
            val profile = fetchOrCreateProfile(
                uid = firebaseUser.uid,
                name = firebaseUser.displayName.orEmpty(),
                email = firebaseUser.email.orEmpty()
            )
            cachedProfile.value = profile
            AppResult.Success(profile)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Error(authDataSource.mapAuthError(e))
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
