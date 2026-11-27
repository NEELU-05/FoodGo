package com.foodgo.app.core.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Pure-Kotlin INR currency formatter with deterministic BigDecimal formatting and ₹ prefix.
 */
object CurrencyFormatter {

    fun format(amount: Double): String {
        if (!amount.isFinite()) return "₹0"
        val scaled = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP)
        val isNegative = scaled < BigDecimal.ZERO
        val absScaled = scaled.abs()
        val formattedNumber = if (absScaled.stripTrailingZeros().scale() <= 0) {
            absScaled.toBigInteger().toString()
        } else {
            absScaled.toPlainString()
        }
        return if (isNegative) "-₹$formattedNumber" else "₹$formattedNumber"
    }

    fun formatPaise(paise: Long): String = format(paise / 100.0)
}
