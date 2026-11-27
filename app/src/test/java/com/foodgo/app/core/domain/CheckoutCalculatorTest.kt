package com.foodgo.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CheckoutCalculatorTest {

    private val nowMs = 1_750_000_000_000L

    @Test
    fun `calculates standard delivery fee and 5 percent GST without coupon below 499`() {
        val items = listOf(
            LineItemInput(foodId = "f1", name = "Chicken Biryani", unitPrice = 240.0, quantity = 1),
            LineItemInput(foodId = "f2", name = "Raita", unitPrice = 60.0, quantity = 1)
        )

        val breakdown = CheckoutCalculator.calculate(items = items, coupon = null, nowEpochMs = nowMs)

        assertEquals(300.0, breakdown.subtotal, 0.001)
        assertEquals(0.0, breakdown.discount, 0.001)
        assertEquals(29.0, breakdown.deliveryFee, 0.001)
        assertEquals(15.0, breakdown.tax, 0.001)
        assertEquals(344.0, breakdown.total, 0.001)
        assertNull(breakdown.appliedCouponCode)
    }

    @Test
    fun `waives delivery fee at exact 499 threshold after discount`() {
        val exactThresholdItems = listOf(
            LineItemInput(foodId = "f1", name = "Thali", unitPrice = 499.0, quantity = 1)
        )
        val freeBreakdown = CheckoutCalculator.calculate(exactThresholdItems, coupon = null, nowEpochMs = nowMs)
        assertEquals(0.0, freeBreakdown.deliveryFee, 0.001)
        assertEquals(24.95, freeBreakdown.tax, 0.001)
        assertEquals(523.95, freeBreakdown.total, 0.001)

        // Subtotal 549 with flat Rs. 75 off -> taxable subtotal 474 (< 499), so delivery fee applies
        val coupon = CouponSpec(
            code = "FLAT75",
            discountType = CouponDiscountType.FLAT,
            discountValue = 75.0,
            minOrderAmount = 349.0,
            maxDiscount = 75.0,
            expiryEpochMs = nowMs + 10_000L,
            usageLimit = 100,
            usedCount = 1,
            isActive = true
        )
        val discountedBelowThreshold = CheckoutCalculator.calculate(
            items = listOf(LineItemInput("f2", "Combo", 549.0, 1)),
            coupon = coupon,
            nowEpochMs = nowMs
        )
        assertEquals(549.0, discountedBelowThreshold.subtotal, 0.001)
        assertEquals(75.0, discountedBelowThreshold.discount, 0.001)
        assertEquals(29.0, discountedBelowThreshold.deliveryFee, 0.001)
        assertEquals(23.7, discountedBelowThreshold.tax, 0.001)
        assertEquals(526.7, discountedBelowThreshold.total, 0.001)
        assertEquals("FLAT75", discountedBelowThreshold.appliedCouponCode)
    }

    @Test
    fun `waives delivery fee with FREE_DELIVERY coupon below 499`() {
        val coupon = CouponSpec(
            code = "FREEDEL",
            discountType = CouponDiscountType.FREE_DELIVERY,
            discountValue = 29.0,
            minOrderAmount = 149.0,
            maxDiscount = 29.0,
            expiryEpochMs = nowMs + 10_000L,
            usageLimit = 100,
            usedCount = 1,
            isActive = true
        )
        val breakdown = CheckoutCalculator.calculate(
            items = listOf(LineItemInput("f1", "Momos", 200.0, 1)),
            coupon = coupon,
            nowEpochMs = nowMs
        )

        assertEquals(200.0, breakdown.subtotal, 0.001)
        assertEquals(0.0, breakdown.discount, 0.001)
        assertEquals(0.0, breakdown.deliveryFee, 0.001)
        assertEquals(10.0, breakdown.tax, 0.001)
        assertEquals(210.0, breakdown.total, 0.001)
        assertEquals("FREEDEL", breakdown.appliedCouponCode)
    }

    @Test
    fun `avoids floating point drift and caps total non-negative when discount equals subtotal`() {
        val items = listOf(
            LineItemInput("f1", "Tea", 19.99, 3),
            LineItemInput("f2", "Bun", 40.03, 1)
        )
        // 59.97 + 40.03 = 100.00 exactly
        val fullDiscountCoupon = CouponSpec(
            code = "FULL100",
            discountType = CouponDiscountType.FLAT,
            discountValue = 200.0,
            minOrderAmount = 50.0,
            maxDiscount = 200.0,
            expiryEpochMs = nowMs + 10_000L,
            usageLimit = 10,
            usedCount = 0,
            isActive = true
        )

        val breakdown = CheckoutCalculator.calculate(items, fullDiscountCoupon, nowMs)
        assertEquals(100.0, breakdown.subtotal, 0.0001)
        assertEquals(100.0, breakdown.discount, 0.0001)
        assertEquals(29.0, breakdown.deliveryFee, 0.0001)
        assertEquals(0.0, breakdown.tax, 0.0001)
        assertEquals(29.0, breakdown.total, 0.0001)
    }

    @Test
    fun `currency formatter formats whole and decimal INR cleanly`() {
        assertEquals("₹249", CurrencyFormatter.format(249.0))
        assertEquals("₹249.50", CurrencyFormatter.format(249.5))
        assertEquals("₹0", CurrencyFormatter.format(0.0))
        assertEquals("₹1299.05", CurrencyFormatter.format(1299.05))
    }
}
