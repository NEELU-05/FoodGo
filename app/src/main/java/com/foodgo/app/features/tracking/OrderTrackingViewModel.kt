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
    val actionMessage: String? = null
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
        OrderTrackingUiState(
            order = order,
            items = items,
            status = status,
            steps = timeline,
            canCancel = canCancel,
            reviewEligibility = checkReviewEligibility(order),
            isBusy = busy,
            actionMessage = msg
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
                is AppResult.Success -> _message.value = "Updated status to ${res.data.wireValue}."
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
