package com.foodgo.app.core.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pure-Kotlin INR checkout breakdown calculator using BigDecimal HALF_UP precision.
 */
object CheckoutCalculator {

    const val STANDARD_DELIVERY_FEE = 29.0
    const val FREE_DELIVERY_THRESHOLD = 499.0
    const val GST_RATE = 0.05

    private val deliveryFeeBd = BigDecimal.valueOf(STANDARD_DELIVERY_FEE).setScale(2, RoundingMode.HALF_UP)
    private val freeThresholdBd = BigDecimal.valueOf(FREE_DELIVERY_THRESHOLD).setScale(2, RoundingMode.HALF_UP)
    private val gstRateBd = BigDecimal.valueOf(GST_RATE)
    private val zeroBd = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

    fun calculate(
        items: List<LineItemInput>,
        coupon: CouponSpec?,
        nowEpochMs: Long
    ): CheckoutBreakdown {
        val subtotalBd = items.fold(zeroBd) { acc, item ->
            if (item.quantity <= 0 || item.unitPrice <= 0.0 || !item.unitPrice.isFinite()) {
                acc
            } else {
                val lineTotal = BigDecimal.valueOf(item.unitPrice)
                    .multiply(BigDecimal.valueOf(item.quantity.toLong()))
                    .setScale(2, RoundingMode.HALF_UP)
                acc.add(lineTotal)
            }
        }.setScale(2, RoundingMode.HALF_UP)

        if (subtotalBd <= zeroBd) {
            return CheckoutBreakdown(
                subtotal = 0.0,
                discount = 0.0,
                deliveryFee = 0.0,
                tax = 0.0,
                total = 0.0,
                appliedCouponCode = null,
                couponValidationResult = null
            )
        }

        val couponResult = coupon?.let {
            CouponValidator.validate(it, subtotalBd.toDouble(), nowEpochMs)
        }

        val (discountBd, freeDelivery, appliedCode) = when (couponResult) {
            is CouponValidationResult.Valid -> Triple(
                BigDecimal.valueOf(couponResult.discountAmount).setScale(2, RoundingMode.HALF_UP).min(subtotalBd),
                couponResult.freeDelivery,
                couponResult.couponCode
            )
            else -> Triple(zeroBd, false, null)
        }

        val taxableSubtotal = subtotalBd.subtract(discountBd).max(zeroBd)
        val deliveryFee = if (freeDelivery || taxableSubtotal >= freeThresholdBd) {
            zeroBd
        } else {
            deliveryFeeBd
        }
        val tax = taxableSubtotal.multiply(gstRateBd).setScale(2, RoundingMode.HALF_UP)
        val total = taxableSubtotal.add(deliveryFee).add(tax).max(zeroBd).setScale(2, RoundingMode.HALF_UP)

        return CheckoutBreakdown(
            subtotal = subtotalBd.toDouble(),
            discount = discountBd.toDouble(),
            deliveryFee = deliveryFee.toDouble(),
            tax = tax.toDouble(),
            total = total.toDouble(),
            appliedCouponCode = appliedCode,
            couponValidationResult = couponResult
        )
    }
}
