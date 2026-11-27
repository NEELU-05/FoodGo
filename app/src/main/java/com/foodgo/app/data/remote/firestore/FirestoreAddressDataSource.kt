package com.foodgo.app.data.remote.firestore

import com.foodgo.app.data.local.entity.SavedAddressEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreAddressDataSource @Inject constructor(
    private val firestore: FirebaseFirestore?
) {
    val isAvailable: Boolean get() = firestore != null

    suspend fun fetchUserAddresses(userId: String): List<SavedAddressEntity> {
        val db = firestore ?: return emptyList()
        val snap = db.collection(FirestoreCollections.ADDRESSES)
            .whereEqualTo("userId", userId)
            .get()
            .await()
        return snap.documents.mapNotNull { it.toSavedAddressEntity(userId) }
    }

    suspend fun upsertAddress(address: SavedAddressEntity) {
        val db = requireNotNull(firestore) { "Firestore is not configured" }
        val payload = hashMapOf<String, Any>(
            "addressId" to address.addressId,
            "userId" to address.userId,
            "label" to address.label,
            "recipientName" to address.recipientName,
            "phone" to address.phone,
            "addressLine1" to address.addressLine1,
            "city" to address.city,
            "state" to address.state,
            "pinCode" to address.pinCode,
            "isDefault" to address.isDefault,
            "updatedAt" to address.updatedAt
        )
        address.addressLine2?.takeIf { it.isNotBlank() }?.let { payload["addressLine2"] = it }
        address.landmark?.takeIf { it.isNotBlank() }?.let { payload["landmark"] = it }

        db.collection(FirestoreCollections.ADDRESSES)
            .document(address.addressId)
            .set(payload)
            .await()
    }

    suspend fun setDefaultAddress(userId: String, defaultAddressId: String, updatedAt: Long) {
        val db = requireNotNull(firestore) { "Firestore is not configured" }
        val snap = db.collection(FirestoreCollections.ADDRESSES)
            .whereEqualTo("userId", userId)
            .get()
            .await()
        val batch = db.batch()
        snap.documents.forEach { doc ->
            val isTarget = doc.id == defaultAddressId
            batch.update(
                doc.reference,
                mapOf(
                    "isDefault" to isTarget,
                    "updatedAt" to updatedAt
                )
            )
        }
        batch.commit().await()
    }

    suspend fun deleteAddress(addressId: String) {
        val db = requireNotNull(firestore) { "Firestore is not configured" }
        db.collection(FirestoreCollections.ADDRESSES)
            .document(addressId)
            .delete()
            .await()
    }

    private fun DocumentSnapshot.toSavedAddressEntity(fallbackUserId: String): SavedAddressEntity? {
        val line1 = getString("addressLine1") ?: return null
        val pin = getString("pinCode") ?: return null
        return SavedAddressEntity(
            addressId = getString("addressId") ?: id,
            userId = getString("userId") ?: fallbackUserId,
            label = getString("label") ?: "Home",
            recipientName = getString("recipientName").orEmpty(),
            phone = getString("phone").orEmpty(),
            addressLine1 = line1,
            addressLine2 = getString("addressLine2"),
            landmark = getString("landmark"),
            city = getString("city") ?: "Siliguri",
            state = getString("state") ?: "West Bengal",
            pinCode = pin,
            isDefault = getBoolean("isDefault") ?: false,
            updatedAt = getLong("updatedAt") ?: 0L,
            syncState = "SYNCED"
        )
    }
}
