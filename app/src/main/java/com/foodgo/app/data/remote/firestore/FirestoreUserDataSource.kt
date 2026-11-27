package com.foodgo.app.data.remote.firestore

import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.domain.model.CustomerUser
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreUserDataSource @Inject constructor(
    private val firestore: FirebaseFirestore?
) {
    val isAvailable: Boolean get() = firestore != null

    suspend fun createCustomerProfile(user: CustomerUser) {
        val db = requireNotNull(firestore) { "Firestore is not configured" }
        val payload = mapOf(
            "userId" to user.userId,
            "name" to user.name,
            "email" to user.email,
            "phone" to user.phone,
            "role" to FirestoreCollections.ROLE_CUSTOMER,
            "status" to FirestoreCollections.STATUS_ACTIVE,
            "createdAtEpochMs" to user.createdAtEpochMs,
            "updatedAtEpochMs" to user.updatedAtEpochMs
        )
        db.collection(FirestoreCollections.USERS)
            .document(user.userId)
            .set(payload)
            .await()
    }

    suspend fun getCustomerProfile(uid: String): CustomerUser? {
        val db = firestore ?: return null
        val snapshot = db.collection(FirestoreCollections.USERS)
            .document(uid)
            .get()
            .await()
        if (!snapshot.exists()) return null
        return snapshot.toCustomerUser(uid)
    }

    suspend fun updateCustomerProfile(uid: String, name: String, phone: String, updatedAtEpochMs: Long) {
        val db = requireNotNull(firestore) { "Firestore is not configured" }
        val docRef = db.collection(FirestoreCollections.USERS).document(uid)
        // Partial update ONLY — firestore.rules forbids touching 'role' or 'status'
        docRef.update(
            mapOf(
                "name" to name.trim(),
                "phone" to phone.trim(),
                "updatedAtEpochMs" to updatedAtEpochMs
            )
        ).await()
    }

    /**
     * Deletes permitted customer-owned documents BEFORE FirebaseUser.delete() so request.auth remains valid.
     * Deliberately leaves Orders / OrderItems / Payments untouched (`allow delete: if false` in firestore.rules).
     */
    suspend fun deletePermittedCustomerData(uid: String) {
        val db = firestore ?: return
        deleteWhereUserIdEquals(db, FirestoreCollections.ADDRESSES, uid)
        deleteWhereUserIdEquals(db, FirestoreCollections.NOTIFICATIONS, uid)
        deleteWhereUserIdEquals(db, FirestoreCollections.CART_ITEMS, uid)
        deleteCartAndSubcollection(db, uid)
        db.collection(FirestoreCollections.USERS).document(uid).delete().await()
    }

    private suspend fun deleteWhereUserIdEquals(
        db: FirebaseFirestore,
        collectionName: String,
        uid: String
    ) {
        val snap = db.collection(collectionName)
            .whereEqualTo("userId", uid)
            .limit(450L)
            .get()
            .await()
        if (snap.isEmpty) return
        commitDeleteRefs(db, snap.documents.map { it.reference })
    }

    private suspend fun deleteCartAndSubcollection(db: FirebaseFirestore, uid: String) {
        val cartRef = db.collection(FirestoreCollections.CARTS).document(uid)
        val itemsSnap = cartRef.collection("items").limit(450L).get().await()
        val refs = buildList {
            itemsSnap.documents.forEach { add(it.reference) }
            add(cartRef)
        }
        commitDeleteRefs(db, refs)
    }

    private suspend fun commitDeleteRefs(db: FirebaseFirestore, refs: List<DocumentReference>) {
        refs.chunked(450).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }

    private fun DocumentSnapshot.toCustomerUser(uid: String): CustomerUser {
        return CustomerUser(
            userId = getString("userId") ?: uid,
            name = getString("name").orEmpty(),
            email = getString("email").orEmpty(),
            phone = getString("phone").orEmpty(),
            role = getString("role") ?: FirestoreCollections.ROLE_CUSTOMER,
            status = getString("status") ?: FirestoreCollections.STATUS_ACTIVE,
            createdAtEpochMs = getLong("createdAtEpochMs") ?: 0L,
            updatedAtEpochMs = getLong("updatedAtEpochMs") ?: 0L
        )
    }
}
