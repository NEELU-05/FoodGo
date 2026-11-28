package com.foodgo.app.data.repository

import com.foodgo.app.core.domain.OrderStateMachine
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.notification.LocalNotificationManager
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.domain.repository.NotificationRepository
import com.foodgo.app.domain.repository.OrderRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DemoOrderLifecycleSimulator @Inject constructor(
    private val orderRepository: OrderRepository,
    private val notificationRepository: NotificationRepository,
    private val localNotificationManager: LocalNotificationManager,
    private val timeProvider: TimeProvider
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activeJobs = mutableMapOf<String, Job>()

    fun ensureRunning(orderId: String) {
        synchronized(activeJobs) {
            if (activeJobs[orderId]?.isActive == true) return
            activeJobs[orderId] = scope.launch {
                runLoop(orderId)
            }
        }
    }

    fun restart(orderId: String) {
        synchronized(activeJobs) {
            activeJobs[orderId]?.cancel()
            activeJobs[orderId] = scope.launch {
                runLoop(orderId)
            }
        }
    }

    suspend fun advanceStepImmediately(orderId: String): AppResult<OrderStatus> {
        val currentOrder = orderRepository.getOrder(orderId)
            ?: return AppResult.Error("Order not found.")
        val currentStatus = OrderStatus.fromWireValue(currentOrder.status)
        if (currentStatus == null || OrderStateMachine.isTerminal(currentStatus)) {
            return AppResult.Success(currentStatus ?: OrderStatus.DELIVERED)
        }

        val nextPreview = OrderStateMachine.nextSimulatorStep(currentStatus)
        val nextDelay = if (nextPreview == null || OrderStateMachine.isTerminal(nextPreview)) {
            null
        } else {
            STEP_INTERVAL_MS
        }

        val result = orderRepository.advanceOrderBySimulator(orderId, nextDelay)
        if (result is AppResult.Success) {
            emitStatusNotification(
                userId = currentOrder.customerId,
                orderId = orderId,
                restaurantName = currentOrder.restaurantName,
                newStatus = result.data
            )
        }
        return result
    }

    private suspend fun runLoop(orderId: String) {
        try {
            while (true) {
                val order = orderRepository.getOrder(orderId) ?: break
                val status = OrderStatus.fromWireValue(order.status) ?: break
                if (OrderStateMachine.isTerminal(status)) break

                val now = timeProvider.nowEpochMs()
                val targetTime = order.nextTransitionAtEpochMs ?: (now + STEP_INTERVAL_MS)
                val waitMs = (targetTime - now).coerceAtLeast(1_000L)
                delay(waitMs)

                val refreshed = orderRepository.getOrder(orderId) ?: break
                val refreshedStatus = OrderStatus.fromWireValue(refreshed.status) ?: break
                if (OrderStateMachine.isTerminal(refreshedStatus)) break

                val outcome = advanceStepImmediately(orderId)
                if (outcome !is AppResult.Success || OrderStateMachine.isTerminal(outcome.data)) {
                    break
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            synchronized(activeJobs) {
                activeJobs.remove(orderId)
            }
        }
    }

    private suspend fun emitStatusNotification(
        userId: String,
        orderId: String,
        restaurantName: String,
        newStatus: OrderStatus
    ) {
        val title = when (newStatus) {
            OrderStatus.RESTAURANT_ACCEPTED -> "$restaurantName accepted your order"
            OrderStatus.PREPARING -> "Your food is being prepared"
            OrderStatus.READY_FOR_PICKUP -> "Order ready for pickup"
            OrderStatus.PICKED_UP -> "Delivery partner picked up your order"
            OrderStatus.OUT_FOR_DELIVERY -> "Order is out for delivery"
            OrderStatus.DELIVERED -> "Order delivered! Enjoy your meal"
            else -> "Order update: ${newStatus.wireValue}"
        }
        val message = "Demo Tracking for #$orderId ($restaurantName): Status updated to ${newStatus.wireValue}."
        notificationRepository.createOrderNotification(
            userId = userId,
            orderId = orderId,
            title = title,
            message = message,
            notificationType = "ORDER_STATUS"
        )
        localNotificationManager.showOrderStatusNotification(
            orderId = orderId,
            title = title,
            message = message
        )
    }

    companion object {
        const val STEP_INTERVAL_MS = 10_000L
    }
}
