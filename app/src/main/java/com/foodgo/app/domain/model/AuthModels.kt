package com.foodgo.app.domain.model

data class CustomerUser(
    val userId: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: String = "CUSTOMER",
    val status: String = "ACTIVE",
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

data class AppSession(
    val isInitialized: Boolean = false,
    val user: CustomerUser? = null,
    val isFirebaseConfigured: Boolean = false
) {
    val isAuthenticated: Boolean get() = user != null
    val ownerKey: String get() = user?.userId ?: GUEST_OWNER_KEY

    companion object {
        const val GUEST_OWNER_KEY = "guest"
    }
}

data class ServiceabilitySummary(
    val city: String,
    val pinCode: String,
    val isPinSyntaxValid: Boolean,
    val isServiceable: Boolean,
    val openRestaurantCount: Int,
    val totalRestaurantCount: Int,
    val statusMessage: String
)

object AccountDeletionPolicy {
    const val RETENTION_NOTICE =
        "Deleting your FoodGo account permanently erases your profile, saved delivery addresses, " +
            "cart items, and notifications from Cloud Firestore and this device. Historical Order, " +
            "OrderItems, and Payment audit records cannot be deleted client-side under FoodGo " +
            "security policy."
}
