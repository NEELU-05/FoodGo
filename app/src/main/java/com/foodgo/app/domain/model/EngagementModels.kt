package com.foodgo.app.domain.model

import com.foodgo.app.core.domain.OrderStatus

data class ReviewItem(
    val reviewId: String,
    val orderId: String,
    val restaurantId: String,
    val userId: String,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val createdAtEpochMs: Long
)

data class ReviewEligibility(
    val isEligible: Boolean,
    val reason: String? = null
)

enum class ComplaintCategory(val label: String) {
    LATE_DELIVERY("Late delivery"),
    INCORRECT_ORDER("Incorrect order"),
    MISSING_ITEM("Missing item"),
    FOOD_QUALITY("Food quality"),
    PAYMENT_ISSUE("Payment issue"),
    OTHER("Other")
}

data class ComplaintItem(
    val complaintId: String,
    val userId: String,
    val orderId: String?,
    val category: String,
    val description: String,
    val status: String,
    val createdAtEpochMs: Long
)

enum class ThemeModeOption(val wireValue: String, val label: String) {
    SYSTEM("SYSTEM", "System Default"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromWire(value: String?): ThemeModeOption =
            entries.firstOrNull { it.wireValue == value } ?: SYSTEM
    }
}

data class OrderTimelineStepUi(
    val status: OrderStatus,
    val title: String,
    val subtitle: String,
    val isCompleted: Boolean,
    val isCurrent: Boolean
)
