package com.foodgo.app.features.offers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.domain.CouponValidationResult
import com.foodgo.app.core.domain.CurrencyFormatter
import com.foodgo.app.data.local.entity.CouponEntity
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.CartRepository
import com.foodgo.app.domain.repository.CouponRepository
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

data class OffersUiState(
    val coupons: List<CouponEntity> = emptyList(),
    val appliedCode: String? = null,
    val cartSubtotal: Double = 0.0,
    val message: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OffersViewModel @Inject constructor(
    private val couponRepository: CouponRepository,
    authRepository: AuthRepository,
    cartRepository: CartRepository
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)

    private val cartFlow = authRepository.observeSession().flatMapLatest { session ->
        cartRepository.observeCart(session.ownerKey)
    }

    val uiState: StateFlow<OffersUiState> = combine(
        couponRepository.observeActiveCoupons(),
        couponRepository.appliedCouponCode,
        cartFlow,
        _message
    ) { coupons, applied, cartItems, msg ->
        OffersUiState(
            coupons = coupons,
            appliedCode = applied,
            cartSubtotal = cartItems.sumOf { it.priceSnapshot * it.quantity },
            message = msg
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OffersUiState())

    init {
        viewModelScope.launch {
            couponRepository.syncRemoteCouponsIfSignedIn()
        }
    }

    fun applyCoupon(code: String) {
        viewModelScope.launch {
            val subtotal = uiState.value.cartSubtotal
            when (val res = couponRepository.validateAndApplyCoupon(code, subtotal)) {
                is CouponValidationResult.Valid -> _message.value = "Applied ${res.couponCode} to cart."
                is CouponValidationResult.Invalid -> _message.value = res.message
            }
        }
    }

    fun clearCoupon() {
        couponRepository.clearAppliedCoupon()
        _message.value = "Coupon removed."
    }

    fun clearMessage() {
        _message.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OffersScreen(
    onNavigateBack: () -> Unit,
    viewModel: OffersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Offers & Coupons",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.coupons, key = { it.couponId }) { coupon ->
                val isApplied = state.appliedCode.equals(coupon.code, true)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = coupon.code,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (isApplied) {
                                OutlinedButton(onClick = viewModel::clearCoupon) {
                                    Text("Remove Offer")
                                }
                            } else {
                                Button(onClick = { viewModel.applyCoupon(coupon.code) }) {
                                    Text("Apply Offer")
                                }
                            }
                        }
                        Text(coupon.description, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Min order: ${CurrencyFormatter.format(coupon.minOrderAmount)} • Max discount: ${CurrencyFormatter.format(coupon.maxDiscount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
