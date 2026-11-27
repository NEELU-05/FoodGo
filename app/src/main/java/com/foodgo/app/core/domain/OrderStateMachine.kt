package com.foodgo.app.core.domain

/**
 * Pure-Kotlin order lifecycle state machine enforcing the 7-step forward progression,
 * role-based transition guards, terminal states, and review eligibility.
 */
object OrderStateMachine {

    val ACTIVE_PROGRESSION: List<OrderStatus> = listOf(
        OrderStatus.ORDER_PLACED,
        OrderStatus.RESTAURANT_ACCEPTED,
        OrderStatus.PREPARING,
        OrderStatus.READY_FOR_PICKUP,
        OrderStatus.PICKED_UP,
        OrderStatus.OUT_FOR_DELIVERY,
        OrderStatus.DELIVERED
    )

    private val TERMINAL_STATES: Set<OrderStatus> = setOf(
        OrderStatus.DELIVERED,
        OrderStatus.CANCELLED,
        OrderStatus.REJECTED,
        OrderStatus.PAYMENT_FAILED
    )

    private val NEXT_ACTIVE_STEP: Map<OrderStatus, OrderStatus> =
        ACTIVE_PROGRESSION.zipWithNext().toMap()

    fun isTerminal(status: OrderStatus): Boolean = status in TERMINAL_STATES

    fun isEligibleForReview(status: OrderStatus): Boolean = status == OrderStatus.DELIVERED

    fun nextSimulatorStep(current: OrderStatus): OrderStatus? {
        if (isTerminal(current)) return null
        return NEXT_ACTIVE_STEP[current]
    }

    fun canTransition(from: OrderStatus, to: OrderStatus, actor: ActorRole): Boolean {
        if (from == OrderStatus.PAYMENT_FAILED || isTerminal(from) || from == to) {
            return false
        }

        return when (actor) {
            ActorRole.CUSTOMER ->
                from == OrderStatus.ORDER_PLACED && to == OrderStatus.CANCELLED

            ActorRole.RESTAURANT -> when (from) {
                OrderStatus.ORDER_PLACED ->
                    to == OrderStatus.RESTAURANT_ACCEPTED || to == OrderStatus.REJECTED
                OrderStatus.RESTAURANT_ACCEPTED -> to == OrderStatus.PREPARING
                OrderStatus.PREPARING -> to == OrderStatus.READY_FOR_PICKUP
                else -> false
            }

            ActorRole.DELIVERY -> when (from) {
                OrderStatus.READY_FOR_PICKUP -> to == OrderStatus.PICKED_UP
                OrderStatus.PICKED_UP -> to == OrderStatus.OUT_FOR_DELIVERY
                OrderStatus.OUT_FOR_DELIVERY -> to == OrderStatus.DELIVERED
                else -> false
            }

            ActorRole.SIMULATOR -> nextSimulatorStep(from) == to
        }
    }
}
