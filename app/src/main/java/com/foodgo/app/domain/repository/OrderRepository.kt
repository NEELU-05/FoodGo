package com.foodgo.app.domain.repository

import com.foodgo.app.core.domain.CheckoutBreakdown
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.domain.PaymentMethod
import com.foodgo.app.core.domain.PaymentStatus
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.data.local.entity.OrderItemSnapshotEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.local.entity.SavedAddressEntity
import kotlinx.coroutines.flow.Flow

data class PlaceOrderRequest(
    val customerId: String,
    val restaurant: RestaurantEntity,
    val items: List<CartItemEntity>,
    val livePricesByFoodId: Map<String, Double>,
    val breakdown: CheckoutBreakdown,
    val address: SavedAddressEntity?,
    val fallbackCity: String,
    val fallbackPinCode: String,
    val recipientName: String,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus,
    val orderStatus: OrderStatus,
    val demoFlag: Boolean
)

data class PlacedOrderOutcome(
    val order: OrderEntity,
    val items: List<OrderItemSnapshotEntity>
)

interface OrderRepository {
    fun observeCustomerOrders(customerId: String): Flow<List<OrderEntity>>
    fun observeOrder(orderId: String): Flow<OrderEntity?>
    fun observeOrderItems(orderId: String): Flow<List<OrderItemSnapshotEntity>>

    suspend fun getOrder(orderId: String): OrderEntity?
    suspend fun placeOrder(request: PlaceOrderRequest): AppResult<PlacedOrderOutcome>
    suspend fun syncOrdersFromRemote(customerId: String): AppResult<Unit>
    suspend fun advanceOrderBySimulator(orderId: String, nextStepDelayMs: Long?): AppResult<OrderStatus>
    suspend fun resetOrderForSimulation(orderId: String): AppResult<OrderStatus>
    suspend fun cancelOrder(orderId: String, reason: String): AppResult<Unit>
}
