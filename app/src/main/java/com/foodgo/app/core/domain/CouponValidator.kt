package com.foodgo.app.core.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pure-Kotlin promotional coupon validator using BigDecimal HALF_UP currency math.
 */
object CouponValidator {

    private val HUNDRED = BigDecimal("100")

    fun validate(
        coupon: CouponSpec,
        subtotal: Double,
        nowEpochMs: Long
    ): CouponValidationResult {
        if (!coupon.isActive) {
            return CouponValidationResult.Invalid(
                reason = CouponInvalidReason.INACTIVE,
                message = "Coupon ${coupon.code} is not active"
            )
        }
        if (nowEpochMs > coupon.expiryEpochMs) {
            return CouponValidationResult.Invalid(
                reason = CouponInvalidReason.EXPIRED,
                message = "Coupon ${coupon.code} has expired"
            )
        }
        if (coupon.usedCount >= coupon.usageLimit) {
            return CouponValidationResult.Invalid(
                reason = CouponInvalidReason.USAGE_LIMIT_REACHED,
                message = "Coupon ${coupon.code} usage limit reached"
            )
        }
        if (coupon.discountValue < 0.0 || !coupon.discountValue.isFinite()) {
            return CouponValidationResult.Invalid(
                reason = CouponInvalidReason.INVALID_DISCOUNT_CONFIG,
                message = "Coupon ${coupon.code} has an invalid discount value"
            )
        }

        val subtotalBd = toCurrencyDecimal(subtotal).max(BigDecimal.ZERO)
        val minOrderBd = toCurrencyDecimal(coupon.minOrderAmount).max(BigDecimal.ZERO)
        if (subtotalBd < minOrderBd) {
            return CouponValidationResult.Invalid(
                reason = CouponInvalidReason.MIN_ORDER_NOT_MET,
                message = "Minimum order of ${CurrencyFormatter.format(coupon.minOrderAmount)} required"
            )
        }

        return when (coupon.discountType) {
            CouponDiscountType.FREE_DELIVERY -> CouponValidationResult.Valid(
                couponCode = coupon.code,
                discountAmount = 0.0,
                freeDelivery = true
            )

            CouponDiscountType.PERCENT -> {
                val pct = BigDecimal.valueOf(coupon.discountValue)
                var discountBd = subtotalBd
                    .multiply(pct)
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP)

                if (coupon.maxDiscount > 0.0) {
                    discountBd = discountBd.min(toCurrencyDecimal(coupon.maxDiscount))
                }
                discountBd = discountBd.min(subtotalBd).max(BigDecimal.ZERO)

                CouponValidationResult.Valid(
                    couponCode = coupon.code,
                    discountAmount = discountBd.toDouble(),
                    freeDelivery = false
                )
            }

            CouponDiscountType.FLAT -> {
                var discountBd = toCurrencyDecimal(coupon.discountValue)
                if (coupon.maxDiscount > 0.0) {
                    discountBd = discountBd.min(toCurrencyDecimal(coupon.maxDiscount))
                }
                discountBd = discountBd.min(subtotalBd).max(BigDecimal.ZERO)

                CouponValidationResult.Valid(
                    couponCode = coupon.code,
                    discountAmount = discountBd.toDouble(),
                    freeDelivery = false
                )
            }
        }
    }

    private fun toCurrencyDecimal(amount: Double): BigDecimal =
        if (amount.isFinite()) {
            BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }
}
