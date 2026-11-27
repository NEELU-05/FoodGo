package com.foodgo.app.domain.repository

import com.foodgo.app.core.util.AppResult
import com.foodgo.app.data.local.entity.NotificationEntity
import com.foodgo.app.domain.model.ComplaintCategory
import com.foodgo.app.domain.model.ComplaintItem
import com.foodgo.app.domain.model.ReviewItem
import kotlinx.coroutines.flow.Flow

interface ReviewRepository {
    suspend fun fetchRestaurantReviews(restaurantId: String): AppResult<List<ReviewItem>>
    suspend fun submitReview(
        orderId: String,
        restaurantId: String,
        userId: String,
        authorName: String,
        rating: Int,
        comment: String
    ): AppResult<ReviewItem>
}

interface NotificationRepository {
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>
    fun observeUnreadCount(userId: String): Flow<Int>

    suspend fun createOrderNotification(
        userId: String,
        orderId: String?,
        title: String,
        message: String,
        notificationType: String
    ): AppResult<NotificationEntity>

    suspend fun syncFromRemote(userId: String): AppResult<Unit>
    suspend fun markAsRead(notificationId: String): AppResult<Unit>
    suspend fun markAllAsRead(userId: String): AppResult<Unit>
}

interface ComplaintRepository {
    suspend fun fetchComplaints(userId: String): AppResult<List<ComplaintItem>>
    suspend fun submitComplaint(
        userId: String,
        orderId: String?,
        category: ComplaintCategory,
        description: String
    ): AppResult<ComplaintItem>
}
