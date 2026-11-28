package com.foodgo.app.data.repository

import com.foodgo.app.core.domain.ActorRole
import com.foodgo.app.core.domain.OrderStateMachine
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.domain.PaymentMethod
import com.foodgo.app.core.domain.PaymentStatus
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.dao.CartDao
import com.foodgo.app.data.local.dao.OrderDao
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.data.local.entity.OrderItemSnapshotEntity
import com.foodgo.app.data.remote.firestore.FirestoreOrderDataSource
import com.foodgo.app.domain.repository.CouponRepository
import com.foodgo.app.domain.repository.OrderRepository
import com.foodgo.app.domain.repository.PlaceOrderRequest
import com.foodgo.app.domain.repository.PlacedOrderOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OrderRepositoryImpl @Inject constructor(
    private val orderDao: OrderDao,
    private val cartDao: CartDao,
    private val couponRepository: CouponRepository,
    private val remoteDataSource: FirestoreOrderDataSource,
    private val timeProvider: TimeProvider
) : OrderRepository {

    override fun observeCustomerOrders(customerId: String): Flow<List<OrderEntity>> =
        orderDao.observeOrdersForCustomer(customerId)

    override fun observeOrder(orderId: String): Flow<OrderEntity?> =
        orderDao.observeOrderById(orderId)

    override fun observeOrderItems(orderId: String): Flow<List<OrderItemSnapshotEntity>> =
        orderDao.observeOrderItems(orderId)

    override suspend fun getOrder(orderId: String): OrderEntity? =
        orderDao.getOrderById(orderId)

    override suspend fun placeOrder(request: PlaceOrderRequest): AppResult<PlacedOrderOutcome> {
        val now = timeProvider.nowEpochMs()
        val orderId = "FG_${now.toString().takeLast(6)}_${UUID.randomUUID().toString().take(6).uppercase()}"
        val paymentId = "PAY_${UUID.randomUUID().toString().take(10).uppercase()}"

        val addressSummary = request.address?.let {
            buildString {
                append(it.label).append(": ").append(it.addressLine1)
                it.landmark?.takeIf { lm -> lm.isNotBlank() }?.let { lm -> append(" (Near $lm)") }
                append(", ").append(it.city).append(" - ").append(it.pinCode)
            }
        } ?: "${request.fallbackCity} - ${request.fallbackPinCode}"

        val pinCode = request.address?.pinCode ?: request.fallbackPinCode
        val recipient = request.address?.recipientName?.takeIf { it.isNotBlank() } ?: request.recipientName

        val orderEntity = OrderEntity(
            orderId = orderId,
            customerId = request.customerId,
            restaurantId = request.restaurant.restaurantId,
            restaurantName = request.restaurant.name,
            status = request.orderStatus.wireValue,
            paymentMethod = request.paymentMethod.name,
            paymentStatus = request.paymentStatus.name,
            subtotalPaise = toPaise(request.breakdown.subtotal),
            discountPaise = toPaise(request.breakdown.discount),
            deliveryFeePaise = toPaise(request.breakdown.deliveryFee),
            taxPaise = toPaise(request.breakdown.tax),
            totalPaise = toPaise(request.breakdown.total),
            couponCode = request.breakdown.appliedCouponCode,
            recipientName = recipient,
            deliveryAddressSummary = addressSummary,
            deliveryPinCode = pinCode,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            nextTransitionAtEpochMs = if (request.orderStatus == OrderStatus.ORDER_PLACED) {
                now + 10_000L
            } else {
                null
            },
            cancellationReason = null,
            demoFlag = request.demoFlag,
            hasReview = false,
            syncState = if (remoteDataSource.isAvailable) "PENDING" else "LOCAL_ONLY"
        )

        val itemSnapshots = request.items.mapIndexed { idx, cartItem ->
            val unitPrice = request.livePricesByFoodId[cartItem.foodId] ?: cartItem.priceSnapshot
            val unitPaise = toPaise(unitPrice)
            val lineTotalPaise = unitPaise * cartItem.quantity
            OrderItemSnapshotEntity(
                itemSnapshotId = "${orderId}_ITEM_${idx + 1}",
                orderId = orderId,
                foodItemId = cartItem.foodId,
                foodNameSnapshot = cartItem.foodName,
                imageAssetKey = cartItem.imageKey,
                unitPricePaise = unitPaise,
                quantity = cartItem.quantity,
                lineTotalPaise = lineTotalPaise,
                isVeg = cartItem.isVeg
            )
        }

        if (remoteDataSource.isAvailable) {
            try {
                remoteDataSource.writeOrderBatch(orderEntity.copy(syncState = "SYNCED"), itemSnapshots, paymentId)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                return AppResult.Error(e.message ?: "Failed to confirm order in Cloud Firestore.")
            }
        }

        val finalOrder = orderEntity.copy(
            syncState = if (remoteDataSource.isAvailable) "SYNCED" else "LOCAL_ONLY"
        )
        orderDao.insertOrderWithSnapshots(finalOrder, itemSnapshots)

        if (request.orderStatus == OrderStatus.ORDER_PLACED) {
            cartDao.clearCartForOwner(request.customerId)
            couponRepository.clearAppliedCoupon()
        }

        return AppResult.Success(PlacedOrderOutcome(order = finalOrder, items = itemSnapshots))
    }

    override suspend fun syncOrdersFromRemote(customerId: String): AppResult<Unit> {
        if (!remoteDataSource.isAvailable) return AppResult.FirebaseNotConfigured
        return try {
            val remoteOrders = remoteDataSource.fetchCustomerOrders(customerId)
            if (remoteOrders.isNotEmpty()) {
                orderDao.upsertOrders(remoteOrders)
            }
            AppResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AppResult.Error(e.message ?: "Failed to sync order history.")
        }
    }

    override suspend fun advanceOrderBySimulator(
        orderId: String,
        nextStepDelayMs: Long?
    ): AppResult<OrderStatus> {
        val currentOrder = orderDao.getOrderById(orderId)
            ?: return AppResult.Error("Order not found.")
        val currentStatus = OrderStatus.fromWireValue(currentOrder.status)
            ?: return AppResult.Error("Unknown order status: ${currentOrder.status}")

        val nextStatus = OrderStateMachine.nextSimulatorStep(currentStatus)
            ?: return AppResult.Error("Order is already in terminal state ${currentStatus.wireValue}.")

        if (!OrderStateMachine.canTransition(currentStatus, nextStatus, ActorRole.SIMULATOR)) {
            return AppResult.Error("Illegal state transition from ${currentStatus.wireValue} to ${nextStatus.wireValue}.")
        }

        val nextPaymentStatus = if (
            nextStatus == OrderStatus.DELIVERED &&
            currentOrder.paymentMethod == PaymentMethod.COD.name
        ) {
            PaymentStatus.COD_COLLECTED
        } else {
            runCatching { PaymentStatus.valueOf(currentOrder.paymentStatus) }
                .getOrDefault(PaymentStatus.PENDING)
        }

        val now = timeProvider.nowEpochMs()
        val nextAt = if (OrderStateMachine.isTerminal(nextStatus) || nextStepDelayMs == null) {
            null
        } else {
            now + nextStepDelayMs
        }

        if (remoteDataSource.isAvailable) {
            runCatching {
                remoteDataSource.updateOrderStatus(
                    orderId = orderId,
                    newStatus = nextStatus,
                    newPaymentStatus = nextPaymentStatus,
                    paymentMethod = currentOrder.paymentMethod,
                    updatedAtEpochMs = now,
                    nextTransitionAtEpochMs = nextAt,
                    cancellationReason = null
                )
            }
        }

        orderDao.updateOrderProgress(
            orderId = orderId,
            status = nextStatus.wireValue,
            paymentStatus = nextPaymentStatus.name,
            updatedAt = now,
            nextTransitionAt = nextAt,
            cancellationReason = currentOrder.cancellationReason
        )
        return AppResult.Success(nextStatus)
    }

    override suspend fun resetOrderForSimulation(orderId: String): AppResult<OrderStatus> {
        val currentOrder = orderDao.getOrderById(orderId)
            ?: return AppResult.Error("Order not found.")
        val now = timeProvider.nowEpochMs()
        val initialPaymentStatus = if (currentOrder.paymentMethod == PaymentMethod.COD.name) {
            PaymentStatus.PENDING
        } else {
            runCatching { PaymentStatus.valueOf(currentOrder.paymentStatus) }.getOrDefault(PaymentStatus.DEMO_PAID)
        }

        if (remoteDataSource.isAvailable) {
            runCatching {
                remoteDataSource.updateOrderStatus(
                    orderId = orderId,
                    newStatus = OrderStatus.ORDER_PLACED,
                    newPaymentStatus = initialPaymentStatus,
                    paymentMethod = currentOrder.paymentMethod,
                    updatedAtEpochMs = now,
                    nextTransitionAtEpochMs = now + 10_000L,
                    cancellationReason = null
                )
            }
        }

        orderDao.updateOrderProgress(
            orderId = orderId,
            status = OrderStatus.ORDER_PLACED.wireValue,
            paymentStatus = initialPaymentStatus.name,
            updatedAt = now,
            nextTransitionAt = now + 10_000L,
            cancellationReason = null
        )
        return AppResult.Success(OrderStatus.ORDER_PLACED)
    }

    override suspend fun cancelOrder(orderId: String, reason: String): AppResult<Unit> {
        val currentOrder = orderDao.getOrderById(orderId)
            ?: return AppResult.Error("Order not found.")
        val currentStatus = OrderStatus.fromWireValue(currentOrder.status)
            ?: return AppResult.Error("Invalid order status.")

        if (!OrderStateMachine.canTransition(currentStatus, OrderStatus.CANCELLED, ActorRole.CUSTOMER)) {
            return AppResult.Error("Only 'Order Placed' orders can be cancelled.")
        }

        val now = timeProvider.nowEpochMs()
        val cleanReason = reason.trim().ifBlank { "Cancelled by customer" }
        val paymentStatus = runCatching { PaymentStatus.valueOf(currentOrder.paymentStatus) }
            .getOrDefault(PaymentStatus.PENDING)

        if (remoteDataSource.isAvailable) {
            runCatching {
                remoteDataSource.updateOrderStatus(
                    orderId = orderId,
                    newStatus = OrderStatus.CANCELLED,
                    newPaymentStatus = paymentStatus,
                    paymentMethod = currentOrder.paymentMethod,
                    updatedAtEpochMs = now,
                    nextTransitionAtEpochMs = null,
                    cancellationReason = cleanReason
                )
            }
        }

        orderDao.updateOrderProgress(
            orderId = orderId,
            status = OrderStatus.CANCELLED.wireValue,
            paymentStatus = paymentStatus.name,
            updatedAt = now,
            nextTransitionAt = null,
            cancellationReason = cleanReason
        )
        return AppResult.Success(Unit)
    }

    private fun toPaise(rupees: Double): Long =
        BigDecimal.valueOf(rupees).multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
}
