package com.foodgo.app.core.domain

/**
 * Canonical order lifecycle statuses matching Firestore `Orders.status` wire values.
 */
enum class OrderStatus(val wireValue: String) {
    ORDER_PLACED("Order Placed"),
    RESTAURANT_ACCEPTED("Restaurant Accepted"),
    PREPARING("Preparing"),
    READY_FOR_PICKUP("Ready for Pickup"),
    PICKED_UP("Picked Up"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled"),
    REJECTED("Rejected"),
    PAYMENT_FAILED("Payment Failed");

    companion object {
        private val byWire = entries.associateBy { it.wireValue }

        fun fromWireValue(value: String?): OrderStatus? = byWire[value]
    }
}

/**
 * Actors permitted to request order status transitions.
 */
enum class ActorRole {
    CUSTOMER,
    RESTAURANT,
    DELIVERY,
    SIMULATOR
}

enum class PaymentMethod {
    COD,
    DEMO
}

enum class PaymentStatus {
    PENDING,
    DEMO_PAID,
    DEMO_FAILED,
    COD_COLLECTED
}

enum class CouponDiscountType {
    PERCENT,
    FLAT,
    FREE_DELIVERY;

    companion object {
        fun fromString(value: String?): CouponDiscountType? =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
    }
}

data class LineItemInput(
    val foodId: String,
    val name: String,
    val unitPrice: Double,
    val quantity: Int
)

data class CouponSpec(
    val code: String,
    val discountType: CouponDiscountType,
    val discountValue: Double,
    val minOrderAmount: Double = 0.0,
    val maxDiscount: Double = 0.0,
    val expiryEpochMs: Long,
    val usageLimit: Int = 0,
    val usedCount: Int = 0,
    val isActive: Boolean = true
)

enum class CouponInvalidReason {
    INACTIVE,
    EXPIRED,
    USAGE_LIMIT_REACHED,
    MIN_ORDER_NOT_MET,
    INVALID_DISCOUNT_CONFIG
}

sealed class CouponValidationResult {
    data class Valid(
        val couponCode: String,
        val discountAmount: Double,
        val freeDelivery: Boolean
    ) : CouponValidationResult()

    data class Invalid(
        val reason: CouponInvalidReason,
        val message: String
    ) : CouponValidationResult()
}

data class CheckoutBreakdown(
    val subtotal: Double,
    val discount: Double,
    val deliveryFee: Double,
    val tax: Double,
    val total: Double,
    val appliedCouponCode: String? = null,
    val couponValidationResult: CouponValidationResult? = null
)
