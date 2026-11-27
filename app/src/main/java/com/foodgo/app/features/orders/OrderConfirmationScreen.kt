package com.foodgo.app.features.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.domain.CurrencyFormatter
import com.foodgo.app.core.domain.OrderStatus
import com.foodgo.app.core.ui.theme.VegEmerald
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.data.repository.DemoOrderLifecycleSimulator
import com.foodgo.app.domain.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OrderConfirmationViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
    private val simulator: DemoOrderLifecycleSimulator
) : ViewModel() {
    private val _orderId = MutableStateFlow<String?>(null)

    val order: StateFlow<OrderEntity?> = _orderId
        .flatMapLatest { id -> if (id == null) flowOf(null) else orderRepository.observeOrder(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun load(orderId: String) {
        if (_orderId.value == orderId) return
        _orderId.value = orderId
        viewModelScope.launch {
            val existing = orderRepository.getOrder(orderId)
            if (existing?.status == OrderStatus.ORDER_PLACED.wireValue) {
                simulator.ensureRunning(orderId)
            }
        }
    }
}

@Composable
fun OrderConfirmationScreen(
    orderId: String,
    paymentFailed: Boolean,
    onTrackOrder: (String) -> Unit,
    onRetryCheckout: () -> Unit,
    onContinueShopping: () -> Unit,
    viewModel: OrderConfirmationViewModel = hiltViewModel()
) {
    androidx.compose.runtime.LaunchedEffect(orderId) {
        viewModel.load(orderId)
    }
    val order by viewModel.order.collectAsState()

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (paymentFailed) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (paymentFailed) MaterialTheme.colorScheme.error else VegEmerald,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (paymentFailed) "Demo Payment Failed" else "Order Confirmed!",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (paymentFailed) {
                    "Your simulated demo payment failed. The unpaid attempt has been recorded in Order History and excluded from active kitchen progression."
                } else {
                    "Your order has been sent with immutable price snapshots and is ready for live tracking."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))

            order?.let { ord ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Order ID: ${ord.orderId}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Restaurant: ${ord.restaurantName}", style = MaterialTheme.typography.bodyLarge)
                        Text("Status: ${ord.status} (${ord.paymentMethod} / ${ord.paymentStatus})", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Total: ${CurrencyFormatter.format(ord.totalPaise / 100.0)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            if (paymentFailed) {
                Button(
                    onClick = onRetryCheckout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Retry Payment")
                }
            } else {
                Button(
                    onClick = { onTrackOrder(orderId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Track Order")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onContinueShopping,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Continue Shopping")
            }
        }
    }
}
