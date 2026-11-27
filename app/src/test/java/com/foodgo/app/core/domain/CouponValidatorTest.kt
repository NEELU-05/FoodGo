package com.foodgo.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CouponValidatorTest {

    private val nowMs = 1_750_000_000_000L

    private fun baseCoupon(
        code: String = "WELCOME50",
        discountType: CouponDiscountType = CouponDiscountType.PERCENT,
        discountValue: Double = 50.0,
        minOrderAmount: Double = 199.0,
        maxDiscount: Double = 100.0,
        expiryEpochMs: Long = nowMs + 86_400_000L,
        usageLimit: Int = 100,
        usedCount: Int = 10,
        isActive: Boolean = true
    ) = CouponSpec(
        code = code,
        discountType = discountType,
        discountValue = discountValue,
        minOrderAmount = minOrderAmount,
        maxDiscount = maxDiscount,
        expiryEpochMs = expiryEpochMs,
        usageLimit = usageLimit,
        usedCount = usedCount,
        isActive = isActive
    )

    @Test
    fun `rejects inactive coupon`() {
        val result = CouponValidator.validate(
            coupon = baseCoupon(isActive = false),
            subtotal = 500.0,
            nowEpochMs = nowMs
        )
        assertTrue(result is CouponValidationResult.Invalid)
        assertEquals(CouponInvalidReason.INACTIVE, (result as CouponValidationResult.Invalid).reason)
    }

    @Test
    fun `rejects expired coupon when now exceeds expiry and allows exact expiry boundary`() {
        val expired = CouponValidator.validate(
            coupon = baseCoupon(expiryEpochMs = nowMs - 1L),
            subtotal = 500.0,
            nowEpochMs = nowMs
        )
        assertTrue(expired is CouponValidationResult.Invalid)
        assertEquals(CouponInvalidReason.EXPIRED, (expired as CouponValidationResult.Invalid).reason)

        val exactBoundary = CouponValidator.validate(
            coupon = baseCoupon(expiryEpochMs = nowMs),
            subtotal = 500.0,
            nowEpochMs = nowMs
        )
        assertTrue(exactBoundary is CouponValidationResult.Valid)
    }

    @Test
    fun `rejects usage exhausted coupon when usedCount equals or exceeds usageLimit`() {
        val atLimit = CouponValidator.validate(
            coupon = baseCoupon(usageLimit = 5, usedCount = 5),
            subtotal = 500.0,
            nowEpochMs = nowMs
        )
        assertTrue(atLimit is CouponValidationResult.Invalid)
        assertEquals(
            CouponInvalidReason.USAGE_LIMIT_REACHED,
            (atLimit as CouponValidationResult.Invalid).reason
        )
    }

    @Test
    fun `rejects coupon below minOrderAmount and accepts exact minOrderAmount`() {
        val belowMin = CouponValidator.validate(
            coupon = baseCoupon(minOrderAmount = 199.0),
            subtotal = 198.99,
            nowEpochMs = nowMs
        )
        assertTrue(belowMin is CouponValidationResult.Invalid)
        assertEquals(
            CouponInvalidReason.MIN_ORDER_NOT_MET,
            (belowMin as CouponValidationResult.Invalid).reason
        )

        val exactMin = CouponValidator.validate(
            coupon = baseCoupon(minOrderAmount = 199.0),
            subtotal = 199.0,
            nowEpochMs = nowMs
        )
        assertTrue(exactMin is CouponValidationResult.Valid)
        assertEquals(99.5, (exactMin as CouponValidationResult.Valid).discountAmount, 0.001)
    }

    @Test
    fun `computes PERCENT capped at maxDiscount, FLAT capped at subtotal, and FREE_DELIVERY`() {
        val percentCapped = CouponValidator.validate(
            coupon = baseCoupon(
                code = "WELCOME50",
                discountType = CouponDiscountType.PERCENT,
                discountValue = 50.0,
                maxDiscount = 100.0,
                minOrderAmount = 199.0
            ),
            subtotal = 400.0,
            nowEpochMs = nowMs
        ) as CouponValidationResult.Valid
        assertEquals(100.0, percentCapped.discountAmount, 0.001)
        assertEquals(false, percentCapped.freeDelivery)

        val flatCappedAtSubtotal = CouponValidator.validate(
            coupon = baseCoupon(
                code = "FLAT150",
                discountType = CouponDiscountType.FLAT,
                discountValue = 150.0,
                maxDiscount = 150.0,
                minOrderAmount = 100.0
            ),
            subtotal = 120.0,
            nowEpochMs = nowMs
        ) as CouponValidationResult.Valid
        assertEquals(120.0, flatCappedAtSubtotal.discountAmount, 0.001)
        assertEquals(false, flatCappedAtSubtotal.freeDelivery)

        val freeDel = CouponValidator.validate(
            coupon = baseCoupon(
                code = "FREEDEL",
                discountType = CouponDiscountType.FREE_DELIVERY,
                discountValue = 29.0,
                maxDiscount = 29.0,
                minOrderAmount = 149.0
            ),
            subtotal = 250.0,
            nowEpochMs = nowMs
        ) as CouponValidationResult.Valid
        assertEquals(0.0, freeDel.discountAmount, 0.001)
        assertEquals(true, freeDel.freeDelivery)
    }
}
