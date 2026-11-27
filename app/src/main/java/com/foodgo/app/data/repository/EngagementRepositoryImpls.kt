package com.foodgo.app.data.repository

import com.foodgo.app.core.util.AppResult
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.dao.NotificationDao
import com.foodgo.app.data.local.dao.OrderDao
import com.foodgo.app.data.local.entity.NotificationEntity
import com.foodgo.app.data.remote.firestore.FirestoreComplaintDataSource
import com.foodgo.app.data.remote.firestore.FirestoreNotificationDataSource
import com.foodgo.app.data.remote.firestore.FirestoreReviewDataSource
import com.foodgo.app.domain.model.ComplaintCategory
import com.foodgo.app.domain.model.ComplaintItem
import com.foodgo.app.domain.model.ReviewItem
import com.foodgo.app.domain.repository.ComplaintRepository
import com.foodgo.app.domain.repository.NotificationRepository
import com.foodgo.app.domain.repository.ReviewRepository
import com.foodgo.app.domain.usecase.CheckReviewEligibilityUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReviewRepositoryImpl @Inject constructor(
    private val orderDao: OrderDao,
    private val checkReviewEligibility: CheckReviewEligibilityUseCase,
    private val remoteDataSource: FirestoreReviewDataSource,
    private val timeProvider: TimeProvider
) : ReviewRepository {

    private val localFallbackReviews = MutableStateFlow<List<ReviewItem>>(emptyList())

    override suspend fun fetchRestaurantReviews(restaurantId: String): AppResult<List<ReviewItem>> {
        val localForRestaurant = localFallbackReviews.value.filter { it.restaurantId == restaurantId }
        if (!remoteDataSource.isAvailable) {
            return AppResult.Success(localForRestaurant)
        }
        return try {
            val remote = remoteDataSource.fetchRestaurantReviews(restaurantId)
            val merged = (remote + localForRestaurant)
                .distinctBy { it.reviewId }
                .sortedByDescending { it.createdAtEpochMs }
            AppResult.Success(merged)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppResult.Success(localForRestaurant)
        }
    }

    override suspend fun submitReview(
        orderId: String,
        restaurantId: String,
        userId: String,
        authorName: String,
        rating: Int,
        comment: String
    ): AppResult<ReviewItem> {
        if (rating !in 1..5) {
            return AppResult.Error("Please select a star rating between 1 and 5.")
        }
        val order = orderDao.getOrderById(orderId)
        val eligibility = checkReviewEligibility(order)
        if (!eligibility.isEligible) {
            return AppResult.Error(eligibility.reason ?: "Order is not eligible for review.")
        }

        val review = ReviewItem(
            reviewId = "REV_${UUID.randomUUID().toString().take(10).uppercase()}",
            orderId = orderId,
            restaurantId = restaurantId,
            userId = userId,
            authorName = authorName.ifBlank { "FoodGo Customer" },
            rating = rating,
            comment = comment.trim(),
            createdAtEpochMs = timeProvider.nowEpochMs()
        )

        if (remoteDataSource.isAvailable) {
            try {
                remoteDataSource.createReview(review)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                return AppResult.Error(t.message ?: "Unable to submit review to Firestore.")
            }
        }

        orderDao.markOrderReviewed(orderId)
        localFallbackReviews.value = listOf(review) + localFallbackReviews.value
        return AppResult.Success(review)
    }
}

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val notificationDao: NotificationDao,
    private val remoteDataSource: FirestoreNotificationDataSource,
    private val timeProvider: TimeProvider
) : NotificationRepository {

    override fun observeNotifications(userId: String): Flow<List<NotificationEntity>> =
        notificationDao.observeNotificationsForUser(userId)

    override fun observeUnreadCount(userId: String): Flow<Int> =
        notificationDao.observeUnreadCount(userId)

    override suspend fun createOrderNotification(
        userId: String,
        orderId: String?,
        title: String,
        message: String,
        notificationType: String
    ): AppResult<NotificationEntity> {
        val notification = NotificationEntity(
            notificationId = "NTF_${UUID.randomUUID().toString().take(10).uppercase()}",
            userId = userId,
            orderId = orderId,
            title = title,
            message = message,
            notificationType = notificationType,
            isRead = false,
            createdAtEpochMs = timeProvider.nowEpochMs()
        )
        notificationDao.upsert(notification)
        if (remoteDataSource.isAvailable) {
            runCatching { remoteDataSource.upsertNotification(notification) }
        }
        return AppResult.Success(notification)
    }

    override suspend fun syncFromRemote(userId: String): AppResult<Unit> {
        if (!remoteDataSource.isAvailable) return AppResult.FirebaseNotConfigured
        return try {
            val remote = remoteDataSource.fetchNotificationsForUser(userId)
            if (remote.isNotEmpty()) {
                notificationDao.upsertAll(remote)
            }
            AppResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppResult.Error(t.message ?: "Failed to sync notifications.")
        }
    }

    override suspend fun markAsRead(notificationId: String): AppResult<Unit> {
        notificationDao.markAsRead(notificationId)
        if (remoteDataSource.isAvailable) {
            runCatching { remoteDataSource.markAsRead(notificationId) }
        }
        return AppResult.Success(Unit)
    }

    override suspend fun markAllAsRead(userId: String): AppResult<Unit> {
        notificationDao.markAllAsRead(userId)
        return AppResult.Success(Unit)
    }
}

@Singleton
class ComplaintRepositoryImpl @Inject constructor(
    private val remoteDataSource: FirestoreComplaintDataSource,
    private val timeProvider: TimeProvider
) : ComplaintRepository {

    private val sessionComplaints = MutableStateFlow<List<ComplaintItem>>(emptyList())

    override suspend fun fetchComplaints(userId: String): AppResult<List<ComplaintItem>> {
        val local = sessionComplaints.value.filter { it.userId == userId }
        if (!remoteDataSource.isAvailable) return AppResult.Success(local)
        return try {
            val remote = remoteDataSource.fetchComplaints(userId)
            val merged = (remote + local).distinctBy { it.complaintId }
                .sortedByDescending { it.createdAtEpochMs }
            AppResult.Success(merged)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppResult.Success(local)
        }
    }

    override suspend fun submitComplaint(
        userId: String,
        orderId: String?,
        category: ComplaintCategory,
        description: String
    ): AppResult<ComplaintItem> {
        val cleanDescription = description.trim()
        if (cleanDescription.length < 10) {
            return AppResult.Error("Please describe your issue in at least 10 characters.")
        }
        val item = ComplaintItem(
            complaintId = "CMP_${UUID.randomUUID().toString().take(10).uppercase()}",
            userId = userId,
            orderId = orderId?.takeIf { it.isNotBlank() },
            category = category.label,
            description = cleanDescription,
            status = "Submitted",
            createdAtEpochMs = timeProvider.nowEpochMs()
        )
        if (remoteDataSource.isAvailable) {
            try {
                remoteDataSource.createComplaint(item)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                return AppResult.Error(t.message ?: "Unable to submit complaint.")
            }
        }
        sessionComplaints.value = listOf(item) + sessionComplaints.value
        return AppResult.Success(item)
    }
}
