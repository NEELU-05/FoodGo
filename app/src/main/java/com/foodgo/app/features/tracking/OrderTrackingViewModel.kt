package com.foodgo.app.features.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.domain.ActorRole
import com.foodgo.app.core.domain.OrderStateMachine
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.data.local.entity.OrderItemSnapshotEntity
import com.foodgo.app.data.repository.DemoOrderLifecycleSimulator
import com.foodgo.app.domain.model.OrderTimelineStepUi
import com.foodgo.app.domain.model.ReviewEligibility
import com.foodgo.app.domain.repository.OrderRepository
import com.foodgo.app.domain.usecase.CheckReviewEligibilityUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OrderTrackingUiState(
    val order: OrderEntity? = null,
    val items: List<OrderItemSnapshotEntity> = emptyList(),
    val status: OrderStatus? = null,
    val steps: List<OrderTimelineStepUi> = emptyList(),
    val canCancel: Boolean = false,
    val reviewEligibility: ReviewEligibility = ReviewEligibility(false),
    val isBusy: Boolean = false,
    val actionMessage: String? = null,
    val targetProgress: Float = 0.05f,
    val distanceText: String = "3.5 km",
    val etaMinutes: Int = 30,
    val riderName: String = "Rahul Verma",
    val riderVehicle: String = "Hero Electric Optima (WB 74 AB 3921)",
    val riderPhone: String = "+91 98765 43210",
    val riderRating: String = "4.9 ★",
    val deliveryOtp: String = "4821"
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OrderTrackingViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
    private val simulator: DemoOrderLifecycleSimulator,
    private val checkReviewEligibility: CheckReviewEligibilityUseCase
) : ViewModel() {

    private val _orderId = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)
    private val _message = MutableStateFlow<String?>(null)

    private val orderFlow = _orderId.flatMapLatest { id ->
        if (id == null) flowOf(null) else orderRepository.observeOrder(id)
    }
    private val itemsFlow = _orderId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else orderRepository.observeOrderItems(id)
    }

    val uiState: StateFlow<OrderTrackingUiState> = combine(
        orderFlow,
        itemsFlow,
        _isBusy,
        _message
    ) { order, items, busy, msg ->
        val status = order?.let { OrderStatus.fromWireValue(it.status) }
        val timeline = buildTimeline(status)
        val canCancel = status != null && OrderStateMachine.canTransition(
            from = status,
            to = OrderStatus.CANCELLED,
            actor = ActorRole.CUSTOMER
        )

        val progress = when (status) {
            OrderStatus.ORDER_PLACED,
            OrderStatus.RESTAURANT_ACCEPTED,
            OrderStatus.PREPARING,
            OrderStatus.READY_FOR_PICKUP -> 0.0f
            OrderStatus.PICKED_UP -> 0.50f
            OrderStatus.OUT_FOR_DELIVERY -> 0.88f
            OrderStatus.DELIVERED -> 1.0f
            else -> 0.0f
        }
        val distance = when (status) {
            OrderStatus.ORDER_PLACED, OrderStatus.RESTAURANT_ACCEPTED -> "3.5 km"
            OrderStatus.PREPARING -> "3.1 km"
            OrderStatus.READY_FOR_PICKUP -> "2.4 km"
            OrderStatus.PICKED_UP -> "1.8 km"
            OrderStatus.OUT_FOR_DELIVERY -> "650 m"
            OrderStatus.DELIVERED -> "Arrived"
            else -> "--"
        }
        val eta = when (status) {
            OrderStatus.ORDER_PLACED -> 32
            OrderStatus.RESTAURANT_ACCEPTED -> 28
            OrderStatus.PREPARING -> 20
            OrderStatus.READY_FOR_PICKUP -> 15
            OrderStatus.PICKED_UP -> 10
            OrderStatus.OUT_FOR_DELIVERY -> 4
            OrderStatus.DELIVERED -> 0
            else -> 0
        }

        val orderKey = order?.orderId ?: "FoodGoSiliguri"
        val hash = kotlin.math.abs(orderKey.hashCode())
        val riderNames = listOf("Rahul Verma", "Bikram Das", "Amit Roy", "Subhash Paul", "Karan Chettri")
        val riderVehicles = listOf(
            "Hero Electric Optima (WB 74 AB 3921)",
            "Honda Activa 6G (WB 74 K 8219)",
            "TVS Jupiter (WB 74 M 1024)",
            "Bajaj Chetak EV (WB 74 E 5512)"
        )
        val selectedRider = riderNames[hash % riderNames.size]
        val selectedVehicle = riderVehicles[(hash / riderNames.size) % riderVehicles.size]
        val otpCode = String.format("%04d", (hash % 9000) + 1000)

        OrderTrackingUiState(
            order = order,
            items = items,
            status = status,
            steps = timeline,
            canCancel = canCancel,
            reviewEligibility = checkReviewEligibility(order),
            isBusy = busy,
            actionMessage = msg,
            targetProgress = progress,
            distanceText = distance,
            etaMinutes = eta,
            riderName = selectedRider,
            riderVehicle = selectedVehicle,
            riderPhone = "+91 98765 43210",
            riderRating = "4.9 ★",
            deliveryOtp = otpCode
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderTrackingUiState())

    fun load(orderId: String) {
        if (_orderId.value == orderId) return
        _orderId.value = orderId
        viewModelScope.launch {
            val existing = orderRepository.getOrder(orderId)
            val status = existing?.let { OrderStatus.fromWireValue(it.status) }
            if (status != null && !OrderStateMachine.isTerminal(status)) {
                simulator.ensureRunning(orderId)
            }
        }
    }

    fun advanceDemoStepNow() {
        val id = _orderId.value ?: return
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _message.value = null
            when (val res = simulator.advanceStepImmediately(id)) {
                is AppResult.Success -> _message.value = "Live status updated: ${res.data.wireValue}."
                is AppResult.Error -> _message.value = res.message
                AppResult.FirebaseNotConfigured -> Unit
            }
            _isBusy.value = false
        }
    }

    fun hotReloadSimulation() {
        val id = _orderId.value ?: return
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _message.value = null
            when (val res = orderRepository.resetOrderForSimulation(id)) {
                is AppResult.Success -> {
                    simulator.restart(id)
                    _message.value = "⚡ Hot Reloaded: Order reset to Order Placed!"
                }
                is AppResult.Error -> _message.value = res.message
                AppResult.FirebaseNotConfigured -> Unit
            }
            _isBusy.value = false
        }
    }

    fun cancelOrder(reason: String) {
        val id = _orderId.value ?: return
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = orderRepository.cancelOrder(id, reason)) {
                is AppResult.Success -> _message.value = "Order cancelled."
                is AppResult.Error -> _message.value = res.message
                AppResult.FirebaseNotConfigured -> Unit
            }
            _isBusy.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    companion object {
        fun buildTimeline(currentStatus: OrderStatus?): List<OrderTimelineStepUi> {
            val activeIndex = OrderStateMachine.ACTIVE_PROGRESSION.indexOf(currentStatus)
            val captions = mapOf(
                OrderStatus.ORDER_PLACED to "Order sent to the restaurant",
                OrderStatus.RESTAURANT_ACCEPTED to "Kitchen confirmed your order",
                OrderStatus.PREPARING to "Freshly cooking your dishes",
                OrderStatus.READY_FOR_PICKUP to "Packed and waiting for partner",
                OrderStatus.PICKED_UP to "Delivery partner picked up parcel",
                OrderStatus.OUT_FOR_DELIVERY to "Rider is heading to your Siliguri address",
                OrderStatus.DELIVERED to "Handed over safely. Enjoy your meal!"
            )
            return OrderStateMachine.ACTIVE_PROGRESSION.mapIndexed { idx, stepStatus ->
                OrderTimelineStepUi(
                    status = stepStatus,
                    title = stepStatus.wireValue,
                    subtitle = captions[stepStatus].orEmpty(),
                    isCompleted = activeIndex >= idx && activeIndex >= 0,
                    isCurrent = activeIndex == idx
                )
            }
        }
    }
}
