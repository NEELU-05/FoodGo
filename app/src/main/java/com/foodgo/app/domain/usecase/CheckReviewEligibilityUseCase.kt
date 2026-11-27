package com.foodgo.app.domain.usecase

import com.foodgo.app.core.domain.OrderStateMachine
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.domain.model.ReviewEligibility
import javax.inject.Inject

class CheckReviewEligibilityUseCase @Inject constructor() {
    operator fun invoke(order: OrderEntity?): ReviewEligibility {
        if (order == null) {
            return ReviewEligibility(isEligible = false, reason = "Order not found.")
        }
        val status = OrderStatus.fromWireValue(order.status)
        if (status == null || !OrderStateMachine.isEligibleForReview(status)) {
            return ReviewEligibility(
                isEligible = false,
                reason = "Reviews are enabled only after an order is Delivered."
            )
        }
        if (order.hasReview) {
            return ReviewEligibility(
                isEligible = false,
                reason = "You have already submitted a review for this order."
            )
        }
        return ReviewEligibility(isEligible = true, reason = null)
    }
}
