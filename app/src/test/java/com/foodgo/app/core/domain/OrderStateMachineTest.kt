package com.foodgo.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderStateMachineTest {

    @Test
    fun `simulator advances cleanly through exact 7-step progression`() {
        val expectedChain = listOf(
            OrderStatus.ORDER_PLACED,
            OrderStatus.RESTAURANT_ACCEPTED,
            OrderStatus.PREPARING,
            OrderStatus.READY_FOR_PICKUP,
            OrderStatus.PICKED_UP,
            OrderStatus.OUT_FOR_DELIVERY,
            OrderStatus.DELIVERED
        )

        for (i in 0 until expectedChain.lastIndex) {
            val from = expectedChain[i]
            val to = expectedChain[i + 1]
            assertEquals(to, OrderStateMachine.nextSimulatorStep(from))
            assertTrue(
                "Expected SIMULATOR transition $from -> $to to be valid",
                OrderStateMachine.canTransition(from, to, ActorRole.SIMULATOR)
            )
        }
        assertNull(OrderStateMachine.nextSimulatorStep(OrderStatus.DELIVERED))
    }

    @Test
    fun `customer can cancel only from ORDER_PLACED`() {
        assertTrue(
            OrderStateMachine.canTransition(
                OrderStatus.ORDER_PLACED,
                OrderStatus.CANCELLED,
                ActorRole.CUSTOMER
            )
        )
        assertFalse(
            OrderStateMachine.canTransition(
                OrderStatus.RESTAURANT_ACCEPTED,
                OrderStatus.CANCELLED,
                ActorRole.CUSTOMER
            )
        )
        assertFalse(
            OrderStateMachine.canTransition(
                OrderStatus.PREPARING,
                OrderStatus.CANCELLED,
                ActorRole.CUSTOMER
            )
        )
        assertFalse(
            OrderStateMachine.canTransition(
                OrderStatus.ORDER_PLACED,
                OrderStatus.RESTAURANT_ACCEPTED,
                ActorRole.CUSTOMER
            )
        )
    }

    @Test
    fun `restaurant and delivery actor guards enforce role boundaries`() {
        assertTrue(
            OrderStateMachine.canTransition(
                OrderStatus.ORDER_PLACED,
                OrderStatus.RESTAURANT_ACCEPTED,
                ActorRole.RESTAURANT
            )
        )
        assertTrue(
            OrderStateMachine.canTransition(
                OrderStatus.ORDER_PLACED,
                OrderStatus.REJECTED,
                ActorRole.RESTAURANT
            )
        )
        assertTrue(
            OrderStateMachine.canTransition(
                OrderStatus.RESTAURANT_ACCEPTED,
                OrderStatus.PREPARING,
                ActorRole.RESTAURANT
            )
        )
        assertTrue(
            OrderStateMachine.canTransition(
                OrderStatus.PREPARING,
                OrderStatus.READY_FOR_PICKUP,
                ActorRole.RESTAURANT
            )
        )
        assertFalse(
            OrderStateMachine.canTransition(
                OrderStatus.READY_FOR_PICKUP,
                OrderStatus.PICKED_UP,
                ActorRole.RESTAURANT
            )
        )

        assertTrue(
            OrderStateMachine.canTransition(
                OrderStatus.READY_FOR_PICKUP,
                OrderStatus.PICKED_UP,
                ActorRole.DELIVERY
            )
        )
        assertTrue(
            OrderStateMachine.canTransition(
                OrderStatus.PICKED_UP,
                OrderStatus.OUT_FOR_DELIVERY,
                ActorRole.DELIVERY
            )
        )
        assertTrue(
            OrderStateMachine.canTransition(
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED,
                ActorRole.DELIVERY
            )
        )
        assertFalse(
            OrderStateMachine.canTransition(
                OrderStatus.ORDER_PLACED,
                OrderStatus.RESTAURANT_ACCEPTED,
                ActorRole.DELIVERY
            )
        )
    }

    @Test
    fun `rejects skipping steps and backward transitions`() {
        assertFalse(
            OrderStateMachine.canTransition(
                OrderStatus.ORDER_PLACED,
                OrderStatus.PREPARING,
                ActorRole.RESTAURANT
            )
        )
        assertFalse(
            OrderStateMachine.canTransition(
                OrderStatus.ORDER_PLACED,
                OrderStatus.DELIVERED,
                ActorRole.SIMULATOR
            )
        )
        assertFalse(
            OrderStateMachine.canTransition(
                OrderStatus.PREPARING,
                OrderStatus.RESTAURANT_ACCEPTED,
                ActorRole.RESTAURANT
            )
        )
        assertFalse(
            OrderStateMachine.canTransition(
                OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.PICKED_UP,
                ActorRole.DELIVERY
            )
        )
    }

    @Test
    fun `payment failed and terminal states cannot transition to any state`() {
        val terminalStates = listOf(
            OrderStatus.PAYMENT_FAILED,
            OrderStatus.DELIVERED,
            OrderStatus.CANCELLED,
            OrderStatus.REJECTED
        )

        for (terminal in terminalStates) {
            assertNull(OrderStateMachine.nextSimulatorStep(terminal))
            assertTrue(OrderStateMachine.isTerminal(terminal))
            for (target in OrderStatus.entries) {
                for (actor in ActorRole.entries) {
                    assertFalse(
                        "Terminal $terminal must not transition to $target by $actor",
                        OrderStateMachine.canTransition(terminal, target, actor)
                    )
                }
            }
        }
    }

    @Test
    fun `review eligibility is true exclusively for DELIVERED`() {
        assertTrue(OrderStateMachine.isEligibleForReview(OrderStatus.DELIVERED))
        OrderStatus.entries
            .filter { it != OrderStatus.DELIVERED }
            .forEach { status ->
                assertFalse(
                    "Status $status must not be eligible for review",
                    OrderStateMachine.isEligibleForReview(status)
                )
            }
    }
}
