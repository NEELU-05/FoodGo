package com.foodgo.app.features.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.domain.ActorRole
import com.foodgo.app.core.domain.OrderStateMachine
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.data.local.entity.OrderItemSnapshotEntity
import com.foodgo.app.domain.model.ReviewEligibility
import com.foodgo.app.domain.repository.AuthRepository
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

enum class OrderHistoryFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DELIVERED("Delivered"),
    OTHER("Closed / Failed")
}

data class OrderHistoryUiState(
    val orders: List<OrderEntity> = emptyList(),
    val selectedFilter: OrderHistoryFilter = OrderHistoryFilter.ALL,
    val isSyncing: Boolean = false,
    val message: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OrderHistoryViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(OrderHistoryFilter.ALL)
    private val _syncing = MutableStateFlow(false)
    private val _message = MutableStateFlow<String?>(null)

    private val ordersFlow = authRepository.observeSession().flatMapLatest { session ->
        val uid = session.user?.userId
        if (uid == null) flowOf(emptyList()) else orderRepository.observeCustomerOrders(uid)
    }

    val uiState: StateFlow<OrderHistoryUiState> = combine(
        ordersFlow,
        _filter,
        _syncing,
        _message
    ) { orders, filter, syncing, msg ->
        val filtered = when (filter) {
            OrderHistoryFilter.ALL -> orders
            OrderHistoryFilter.ACTIVE -> orders.filter {
                val st = OrderStatus.fromWireValue(it.status)
                st != null && !OrderStateMachine.isTerminal(st)
            }
            OrderHistoryFilter.DELIVERED -> orders.filter {
                OrderStatus.fromWireValue(it.status) == OrderStatus.DELIVERED
            }
            OrderHistoryFilter.OTHER -> orders.filter {
                val st = OrderStatus.fromWireValue(it.status)
                st == OrderStatus.CANCELLED || st == OrderStatus.REJECTED || st == OrderStatus.PAYMENT_FAILED
            }
        }
        OrderHistoryUiState(
            orders = filtered,
            selectedFilter = filter,
            isSyncing = syncing,
            message = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderHistoryUiState())

    init {
        refreshFromRemote()
    }

    fun setFilter(filter: OrderHistoryFilter) {
        _filter.value = filter
    }

    fun refreshFromRemote() {
        val uid = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            _syncing.value = true
            when (val res = orderRepository.syncOrdersFromRemote(uid)) {
                is AppResult.Error -> _message.value = res.message
                else -> Unit
            }
            _syncing.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}

data class OrderDetailsUiState(
    val order: OrderEntity? = null,
    val items: List<OrderItemSnapshotEntity> = emptyList(),
    val canTrack: Boolean = false,
    val canCancel: Boolean = false,
    val reviewEligibility: ReviewEligibility = ReviewEligibility(false),
    val isWorking: Boolean = false,
    val message: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OrderDetailsViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
    private val checkReviewEligibility: CheckReviewEligibilityUseCase
) : ViewModel() {

    private val _orderId = MutableStateFlow<String?>(null)
    private val _isWorking = MutableStateFlow(false)
    private val _message = MutableStateFlow<String?>(null)

    private val orderFlow = _orderId.flatMapLatest { id ->
        if (id == null) flowOf(null) else orderRepository.observeOrder(id)
    }
    private val itemsFlow = _orderId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else orderRepository.observeOrderItems(id)
    }

    val uiState: StateFlow<OrderDetailsUiState> = combine(
        orderFlow,
        itemsFlow,
        _isWorking,
        _message
    ) { order, items, working, msg ->
        val status = order?.let { OrderStatus.fromWireValue(it.status) }
        val canTrack = status != null && !OrderStateMachine.isTerminal(status)
        val canCancel = status != null && OrderStateMachine.canTransition(
            from = status,
            to = OrderStatus.CANCELLED,
            actor = ActorRole.CUSTOMER
        )
        OrderDetailsUiState(
            order = order,
            items = items,
            canTrack = canTrack,
            canCancel = canCancel,
            reviewEligibility = checkReviewEligibility(order),
            isWorking = working,
            message = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderDetailsUiState())

    fun load(orderId: String) {
        _orderId.value = orderId
    }

    fun cancelOrder(reason: String) {
        val id = _orderId.value ?: return
        viewModelScope.launch {
            _isWorking.value = true
            when (val res = orderRepository.cancelOrder(id, reason)) {
                is AppResult.Success -> _message.value = "Order cancelled successfully."
                is AppResult.Error -> _message.value = res.message
                AppResult.FirebaseNotConfigured -> Unit
            }
            _isWorking.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
