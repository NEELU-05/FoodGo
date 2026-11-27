package com.foodgo.app.data.remote.firestore

import com.foodgo.app.data.local.entity.NotificationEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.domain.model.ComplaintItem
import com.foodgo.app.domain.model.ReviewItem
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreReviewDataSource @Inject constructor(
    private val firestore: FirebaseFirestore?
) {
    val isAvailable: Boolean get() = firestore != null

    suspend fun fetchRestaurantReviews(restaurantId: String): List<ReviewItem> {
        val db = firestore ?: return emptyList()
        val snap = db.collection(FirestoreCollections.REVIEWS)
            .whereEqualTo("restaurantId", restaurantId)
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            val reviewId = doc.getString("reviewId") ?: doc.id
            val orderId = doc.getString("orderId") ?: return@mapNotNull null
            val userId = doc.getString("userId") ?: return@mapNotNull null
            ReviewItem(
                reviewId = reviewId,
                orderId = orderId,
                restaurantId = doc.getString("restaurantId") ?: restaurantId,
                userId = userId,
                authorName = doc.getString("authorName") ?: "FoodGo Customer",
                rating = (doc.getLong("rating") ?: 5L).toInt().coerceIn(1, 5),
                comment = doc.getString("comment") ?: "",
                createdAtEpochMs = doc.getLong("createdAt") ?: 0L
            )
        }.sortedByDescending { it.createdAtEpochMs }
    }

    suspend fun createReview(review: ReviewItem) {
        val db = firestore ?: return
        val payload = mapOf(
            "reviewId" to review.reviewId,
            "orderId" to review.orderId,
            "restaurantId" to review.restaurantId,
            "userId" to review.userId,
            "authorName" to review.authorName,
            "rating" to review.rating,
            "comment" to review.comment,
            "createdAt" to review.createdAtEpochMs
        )
        db.collection(FirestoreCollections.REVIEWS)
            .document(review.reviewId)
            .set(payload)
            .await()
    }
}

@Singleton
class FirestoreNotificationDataSource @Inject constructor(
    private val firestore: FirebaseFirestore?
) {
    val isAvailable: Boolean get() = firestore != null

    suspend fun upsertNotification(notification: NotificationEntity) {
        val db = firestore ?: return
        val payload = mapOf(
            "notificationId" to notification.notificationId,
            "userId" to notification.userId,
            "orderId" to notification.orderId,
            "title" to notification.title,
            "message" to notification.message,
            "type" to notification.notificationType,
            "readStatus" to notification.isRead,
            "createdAt" to notification.createdAtEpochMs
        )
        db.collection(FirestoreCollections.NOTIFICATIONS)
            .document(notification.notificationId)
            .set(payload)
            .await()
    }

    suspend fun markAsRead(notificationId: String) {
        val db = firestore ?: return
        db.collection(FirestoreCollections.NOTIFICATIONS)
            .document(notificationId)
            .update("readStatus", true)
            .await()
    }

    suspend fun fetchNotificationsForUser(userId: String): List<NotificationEntity> {
        val db = firestore ?: return emptyList()
        val snap = db.collection(FirestoreCollections.NOTIFICATIONS)
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            NotificationEntity(
                notificationId = doc.getString("notificationId") ?: doc.id,
                userId = doc.getString("userId") ?: userId,
                orderId = doc.getString("orderId"),
                title = doc.getString("title") ?: return@mapNotNull null,
                message = doc.getString("message") ?: "",
                notificationType = doc.getString("type") ?: "ORDER_STATUS",
                isRead = doc.getBoolean("readStatus") ?: false,
                createdAtEpochMs = doc.getLong("createdAt") ?: 0L
            )
        }
    }
}

@Singleton
class FirestoreComplaintDataSource @Inject constructor(
    private val firestore: FirebaseFirestore?
) {
    val isAvailable: Boolean get() = firestore != null

    suspend fun createComplaint(complaint: ComplaintItem) {
        val db = firestore ?: return
        val payload = mapOf(
            "complaintId" to complaint.complaintId,
            "userId" to complaint.userId,
            "orderId" to complaint.orderId,
            "category" to complaint.category,
            "description" to complaint.description,
            "status" to complaint.status,
            "createdAt" to complaint.createdAtEpochMs
        )
        db.collection(FirestoreCollections.COMPLAINTS)
            .document(complaint.complaintId)
            .set(payload)
            .await()
    }

    suspend fun fetchComplaints(userId: String): List<ComplaintItem> {
        val db = firestore ?: return emptyList()
        val snap = db.collection(FirestoreCollections.COMPLAINTS)
            .whereEqualTo("userId", userId)
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            ComplaintItem(
                complaintId = doc.getString("complaintId") ?: doc.id,
                userId = doc.getString("userId") ?: userId,
                orderId = doc.getString("orderId"),
                category = doc.getString("category") ?: "Other",
                description = doc.getString("description") ?: "",
                status = doc.getString("status") ?: "Submitted",
                createdAtEpochMs = doc.getLong("createdAt") ?: 0L
            )
        }.sortedByDescending { it.createdAtEpochMs }
    }
}
