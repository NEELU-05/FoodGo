package com.foodgo.app.data.remote.auth

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class FirebaseAuthDataSource @Inject constructor(
    private val firebaseAuth: FirebaseAuth?,
    @param:Named("firebaseConfigured") val isConfigured: Boolean
) {
    fun currentFirebaseUser(): FirebaseUser? = firebaseAuth?.currentUser

    fun observeFirebaseUsers(): Flow<FirebaseUser?> = callbackFlow {
        val auth = firebaseAuth
        if (auth == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { stateAuth ->
            trySend(stateAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun createUserWithEmail(name: String, email: String, password: String): FirebaseUser {
        val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not configured" }
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = requireNotNull(result.user) { "Firebase registration returned null user" }
        runCatching {
            val req = userProfileChangeRequest { displayName = name.trim() }
            user.updateProfile(req).await()
        }
        return user
    }

    suspend fun signInWithEmail(email: String, password: String): FirebaseUser {
        val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not configured" }
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        return requireNotNull(result.user) { "Firebase sign-in returned null user" }
    }

    suspend fun sendPasswordResetEmail(email: String) {
        val auth = requireNotNull(firebaseAuth) { "Firebase Auth is not configured" }
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun reauthenticateCurrentUser(currentPassword: String) {
        val user = currentFirebaseUser() ?: error("No signed-in Firebase session.")
        val email = user.email ?: error("Account email is unavailable.")
        val credential = EmailAuthProvider.getCredential(email, currentPassword)
        user.reauthenticate(credential).await()
    }

    suspend fun deleteCurrentUserAccount() {
        val user = currentFirebaseUser() ?: error("No signed-in Firebase session.")
        user.delete().await()
    }

    fun signOut() {
        firebaseAuth?.signOut()
    }

    fun mapAuthError(throwable: Throwable): String {
        return when (throwable) {
            is FirebaseAuthUserCollisionException ->
                "An account already exists with this email address. Sign in instead."
            is FirebaseAuthInvalidCredentialsException ->
                "Email or password does not match our records. Verify your credentials or tap 'Reset Password' to recover your account."
            is FirebaseAuthInvalidUserException ->
                "No customer account found for this email address."
            is FirebaseAuthException ->
                throwable.localizedMessage ?: "Authentication failed. Check your connection and try again."
            else ->
                throwable.localizedMessage ?: "Authentication request failed. Please try again."
        }
    }
}
