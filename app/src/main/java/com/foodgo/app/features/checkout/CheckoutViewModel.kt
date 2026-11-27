package com.foodgo.app.features.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.domain.PaymentMethod
import com.foodgo.app.core.domain.PaymentStatus
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.SavedAddressEntity
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.domain.model.AppSession
import com.foodgo.app.domain.repository.AddressRepository
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.CartRepository
import com.foodgo.app.domain.repository.CouponRepository
import com.foodgo.app.domain.repository.OrderRepository
import com.foodgo.app.domain.repository.PlaceOrderRequest
import com.foodgo.app.domain.usecase.CheckoutRevalidationReport
import com.foodgo.app.domain.usecase.RevalidateCheckoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CheckoutUiState(
    val activeAddress: SavedAddressEntity? = null,
    val activeCity: String = "Siliguri",
    val activePinCode: String = "734001",
    val revalidation: CheckoutRevalidationReport? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.COD,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

sealed interface CheckoutNavEvent {
    data class OpenDemoPayment(
        val orderId: String,
        val restaurantName: String,
        val totalAmount: Double
    ) : CheckoutNavEvent

    data class OpenOrderConfirmation(
        val orderId: String,
        val paymentFailed: Boolean
    ) : CheckoutNavEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val cartRepository: CartRepository,
    private val catalogRepository: CatalogRepository,
    private val addressRepository: AddressRepository,
    private val couponRepository: CouponRepository,
    private val orderRepository: OrderRepository,
    private val revalidateCheckoutUseCase: RevalidateCheckoutUseCase,
    private val timeProvider: TimeProvider
) : ViewModel() {

    private val _paymentMethod = MutableStateFlow(PaymentMethod.COD)
    private val _isSubmitting = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)
    private var latestSnapshotCart: List<CartItemEntity> = emptyList()
    private var latestLivePrices: Map<String, Double> = emptyMap()
    private var latestCustomerName: String = "Customer"

    private val _events = Channel<CheckoutNavEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val sessionFlow = authRepository.observeSession()
    private val cartFlow = sessionFlow.flatMapLatest { s -> cartRepository.observeCart(s.ownerKey) }
    private val addrFlow = sessionFlow.flatMapLatest { s ->
        val uid = s.user?.userId
        if (uid != null) addressRepository.observeAddresses(uid) else flowOf(emptyList())
    }

    val uiState: StateFlow<CheckoutUiState> = combine(
        sessionFlow,
        cartFlow,
        catalogRepository.observeRestaurants(),
        catalogRepository.observeAllFoodItems(),
        addrFlow,
        addressRepository.observePrefs(),
        couponRepository.observeActiveCoupons(),
        couponRepository.appliedCouponCode,
        _paymentMethod,
        _isSubmitting,
        _error
    ) { vals ->
        val session = vals[0] as AppSession
        @Suppress("UNCHECKED_CAST")
        val cartItems = vals[1] as List<CartItemEntity>
        @Suppress("UNCHECKED_CAST")
        val restaurants = vals[2] as List<com.foodgo.app.data.local.entity.RestaurantEntity>
        @Suppress("UNCHECKED_CAST")
        val foodItems = vals[3] as List<com.foodgo.app.data.local.entity.FoodItemEntity>
        @Suppress("UNCHECKED_CAST")
        val addresses = vals[4] as List<SavedAddressEntity>
        val prefs = vals[5] as? com.foodgo.app.data.local.entity.UserPrefsEntity
        @Suppress("UNCHECKED_CAST")
        val coupons = vals[6] as List<com.foodgo.app.data.local.entity.CouponEntity>
        val appliedCode = vals[7] as String?
        val paymentMethod = vals[8] as PaymentMethod
        val submitting = vals[9] as Boolean
        val err = vals[10] as String?

        val activeAddress = addresses.firstOrNull { it.addressId == prefs?.activeAddressId }
            ?: addresses.firstOrNull { it.isDefault }
        val city = activeAddress?.city ?: prefs?.activeCity ?: "Siliguri"
        val pin = activeAddress?.pinCode ?: prefs?.activePinCode ?: "734001"
        val foodMap = foodItems.associateBy { it.foodId }

        latestSnapshotCart = cartItems
        latestLivePrices = foodMap.mapValues { it.value.price }
        latestCustomerName = session.user?.name ?: "FoodGo Customer"

        val report = revalidateCheckoutUseCase(
            cartItems = cartItems,
            restaurantsById = restaurants.associateBy { it.restaurantId },
            foodItemsById = foodMap,
            deliveryCity = city,
            deliveryPinCode = pin,
            couponEntity = appliedCode?.let { c -> coupons.firstOrNull { it.code.equals(c, true) } },
            nowEpochMs = timeProvider.nowEpochMs()
        )

        CheckoutUiState(
            activeAddress = activeAddress,
            activeCity = city,
            activePinCode = pin,
            revalidation = report,
            paymentMethod = paymentMethod,
            isSubmitting = submitting,
            errorMessage = err
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CheckoutUiState())

    fun selectPaymentMethod(method: PaymentMethod) {
        _paymentMethod.value = method
        _error.value = null
    }

    fun placeOrderOrStartDemoPayment() {
        val state = uiState.value
        if (state.isSubmitting) return
        val uid = authRepository.currentUserId()
        if (uid == null) {
            _error.value = "Sign in to place an order."
            return
        }
        val report = state.revalidation
        if (report == null || !report.isReadyToPlaceOrder || report.restaurant == null) {
            _error.value = report?.blockingErrors?.firstOrNull() ?: "Order cannot be placed right now."
            return
        }

        if (state.paymentMethod == PaymentMethod.DEMO) {
            viewModelScope.launch {
                _events.send(
                    CheckoutNavEvent.OpenDemoPayment(
                        orderId = "pending",
                        restaurantName = report.restaurant.name,
                        totalAmount = report.breakdown.total
                    )
                )
            }
            return
        }

        submitOrderNow(
            uid = uid,
            state = state,
            report = report,
            paymentMethod = PaymentMethod.COD,
            paymentStatus = PaymentStatus.PENDING,
            orderStatus = OrderStatus.ORDER_PLACED,
            demoFlag = false
        )
    }

    fun submitDemoOutcome(success: Boolean) {
        val state = uiState.value
        if (state.isSubmitting) return
        val uid = authRepository.currentUserId() ?: return
        val report = state.revalidation ?: return
        if (!report.isReadyToPlaceOrder || report.restaurant == null) {
            _error.value = report.blockingErrors.firstOrNull() ?: "Order items became unavailable."
            return
        }

        if (success) {
            submitOrderNow(
                uid = uid,
                state = state,
                report = report,
                paymentMethod = PaymentMethod.DEMO,
                paymentStatus = PaymentStatus.DEMO_PAID,
                orderStatus = OrderStatus.ORDER_PLACED,
                demoFlag = true
            )
        } else {
            submitOrderNow(
                uid = uid,
                state = state,
                report = report,
                paymentMethod = PaymentMethod.DEMO,
                paymentStatus = PaymentStatus.DEMO_FAILED,
                orderStatus = OrderStatus.PAYMENT_FAILED,
                demoFlag = true
            )
        }
    }

    private fun submitOrderNow(
        uid: String,
        state: CheckoutUiState,
        report: CheckoutRevalidationReport,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus,
        orderStatus: OrderStatus,
        demoFlag: Boolean
    ) {
        val restaurant = report.restaurant ?: return
        viewModelScope.launch {
            _isSubmitting.value = true
            _error.value = null
            val res = orderRepository.placeOrder(
                PlaceOrderRequest(
                    customerId = uid,
                    restaurant = restaurant,
                    items = latestSnapshotCart,
                    livePricesByFoodId = latestLivePrices,
                    breakdown = report.breakdown,
                    address = state.activeAddress,
                    fallbackCity = state.activeCity,
                    fallbackPinCode = state.activePinCode,
                    recipientName = latestCustomerName,
                    paymentMethod = paymentMethod,
                    paymentStatus = paymentStatus,
                    orderStatus = orderStatus,
                    demoFlag = demoFlag
                )
            )
            _isSubmitting.value = false
            when (res) {
                is AppResult.Success -> {
                    _events.send(
                        CheckoutNavEvent.OpenOrderConfirmation(
                            orderId = res.data.order.orderId,
                            paymentFailed = res.data.order.status == OrderStatus.PAYMENT_FAILED.wireValue
                        )
                    )
                }
                AppResult.FirebaseNotConfigured -> {
                    _error.value = "Firebase is not configured."
                }
                is AppResult.Error -> {
                    _error.value = res.message
                }
            }
        }
    }
}
