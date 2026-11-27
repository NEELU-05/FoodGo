package com.foodgo.app.domain.repository

import com.foodgo.app.core.util.AppResult
import com.foodgo.app.domain.model.AppSession
import com.foodgo.app.domain.model.CustomerUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun observeSession(): Flow<AppSession>
    fun currentOwnerKey(): String
    fun currentUserId(): String?
    fun isFirebaseConfigured(): Boolean

    suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String
    ): AppResult<CustomerUser>

    suspend fun login(email: String, password: String): AppResult<CustomerUser>
    suspend fun resetPassword(email: String): AppResult<Unit>
    suspend fun logout()
    suspend fun updateProfile(name: String, phone: String): AppResult<CustomerUser>
    suspend fun reauthenticateAndDeleteAccount(currentPassword: String): AppResult<Unit>
    suspend fun refreshCurrentProfile(): AppResult<CustomerUser>
}
