package com.foodgo.app.features.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.domain.CheckoutBreakdown
import com.foodgo.app.core.domain.CheckoutCalculator
import com.foodgo.app.core.domain.CouponValidationResult
import com.foodgo.app.core.domain.LineItemInput
import com.foodgo.app.core.util.TimeProvider
import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.domain.model.AppSession
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.CartRepository
import com.foodgo.app.domain.repository.CouponRepository
import com.foodgo.app.domain.repository.toCouponSpec
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CartUiState(
    val items: List<CartItemEntity> = emptyList(),
    val restaurantName: String? = null,
    val couponInput: String = "",
    val couponMessage: String? = null,
    val couponError: String? = null,
    val breakdown: CheckoutBreakdown = CheckoutBreakdown(0.0, 0.0, 0.0, 0.0, 0.0),
    val isAuthenticated: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CartViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val cartRepository: CartRepository,
    private val couponRepository: CouponRepository,
    private val timeProvider: TimeProvider
) : ViewModel() {

    private val _couponInput = MutableStateFlow("")
    private val _couponMessage = MutableStateFlow<String?>(null)
    private val _couponError = MutableStateFlow<String?>(null)

    private val cartItemsFlow = authRepository.observeSession().flatMapLatest { session ->
        cartRepository.observeCart(session.ownerKey)
    }

    val uiState: StateFlow<CartUiState> = combine(
        authRepository.observeSession(),
        cartItemsFlow,
        couponRepository.observeActiveCoupons(),
        couponRepository.appliedCouponCode,
        _couponInput,
        _couponMessage,
        _couponError
    ) { vals ->
        val session = vals[0] as AppSession
        @Suppress("UNCHECKED_CAST")
        val items = vals[1] as List<CartItemEntity>
        @Suppress("UNCHECKED_CAST")
        val coupons = vals[2] as List<com.foodgo.app.data.local.entity.CouponEntity>
        val appliedCode = vals[3] as String?
        val input = vals[4] as String
        val msg = vals[5] as String?
        val err = vals[6] as String?

        val lineInputs = items.map {
            LineItemInput(it.foodId, it.foodName, it.priceSnapshot, it.quantity)
        }
        val couponSpec = appliedCode?.let { code ->
            coupons.firstOrNull { it.code.equals(code, true) }?.toCouponSpec()
        }
        val breakdown = CheckoutCalculator.calculate(lineInputs, couponSpec, timeProvider.nowEpochMs())

        CartUiState(
            items = items,
            restaurantName = items.firstOrNull()?.restaurantName,
            couponInput = input.ifBlank { appliedCode.orEmpty() },
            couponMessage = msg ?: appliedCode?.let { "Coupon $it applied" },
            couponError = err,
            breakdown = breakdown,
            isAuthenticated = session.isAuthenticated
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CartUiState())

    fun onCouponInputChanged(value: String) {
        _couponInput.value = value
        _couponError.value = null
    }

    fun applyCoupon() {
        val code = _couponInput.value.trim().uppercase()
        if (code.isEmpty()) {
            _couponError.value = "Enter a coupon code to apply."
            return
        }
        val subtotal = uiState.value.breakdown.subtotal
        viewModelScope.launch {
            when (val res = couponRepository.validateAndApplyCoupon(code, subtotal)) {
                is CouponValidationResult.Valid -> {
                    _couponError.value = null
                    _couponMessage.value = "Applied ${res.couponCode} cleanly."
                }
                is CouponValidationResult.Invalid -> {
                    _couponMessage.value = null
                    _couponError.value = res.message
                }
            }
        }
    }

    fun removeCoupon() {
        couponRepository.clearAppliedCoupon()
        _couponInput.value = ""
        _couponMessage.value = null
        _couponError.value = null
    }

    fun updateQuantity(foodId: String, newQty: Int) {
        val owner = authRepository.currentOwnerKey()
        viewModelScope.launch {
            cartRepository.updateQuantity(owner, foodId, newQty)
        }
    }

    fun clearCart() {
        val owner = authRepository.currentOwnerKey()
        viewModelScope.launch {
            cartRepository.clearCart(owner)
            couponRepository.clearAppliedCoupon()
        }
    }
}
