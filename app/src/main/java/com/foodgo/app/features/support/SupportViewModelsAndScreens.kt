package com.foodgo.app.features.support

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.core.util.AppResult
import com.foodgo.app.data.local.entity.OrderEntity
import com.foodgo.app.domain.model.ComplaintCategory
import com.foodgo.app.domain.model.ComplaintItem
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.ComplaintRepository
import com.foodgo.app.domain.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SupportUiState(
    val complaints: List<ComplaintItem> = emptyList(),
    val selectedOrderId: String? = null,
    val selectedCategory: ComplaintCategory = ComplaintCategory.LATE_DELIVERY,
    val description: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val submittedSuccess: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SupportViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val complaintRepository: ComplaintRepository,
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupportUiState())
    val uiState: StateFlow<SupportUiState> = _uiState.asStateFlow()

    val recentOrders: StateFlow<List<OrderEntity>> = authRepository.observeSession()
        .flatMapLatest { session ->
            val uid = session.user?.userId
            if (uid == null) flowOf(emptyList()) else orderRepository.observeCustomerOrders(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refreshComplaints()
    }

    fun refreshComplaints() {
        val uid = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            when (val res = complaintRepository.fetchComplaints(uid)) {
                is AppResult.Success -> _uiState.update { it.copy(complaints = res.data) }
                else -> Unit
            }
        }
    }

    fun selectCategory(category: ComplaintCategory) {
        _uiState.update { it.copy(selectedCategory = category, errorMessage = null) }
    }

    fun selectOrder(orderId: String?) {
        _uiState.update { it.copy(selectedOrderId = orderId) }
    }

    fun updateDescription(text: String) {
        _uiState.update { it.copy(description = text, errorMessage = null) }
    }

    fun submitComplaint() {
        val uid = authRepository.currentUserId()
        if (uid == null) {
            _uiState.update { it.copy(errorMessage = "Sign in to raise a support complaint.") }
            return
        }
        val state = _uiState.value
        if (state.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (
                val res = complaintRepository.submitComplaint(
                    userId = uid,
                    orderId = state.selectedOrderId,
                    category = state.selectedCategory,
                    description = state.description
                )
            ) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submittedSuccess = true,
                        description = "",
                        complaints = listOf(res.data) + it.complaints
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.message)
                }
                AppResult.FirebaseNotConfigured -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = "Firebase is unavailable.")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSupportScreen(
    onNavigateBack: () -> Unit,
    onRaiseComplaint: () -> Unit,
    viewModel: SupportViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Help & Support",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Frequently Asked Questions",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            FaqCard(
                question = "Where does FoodGo deliver?",
                answer = "FoodGo delivers across Siliguri (PIN codes 734001 through 734015) with real Zomato-sourced restaurants."
            )
            FaqCard(
                question = "When can I cancel an order?",
                answer = "Orders can be cancelled while the status is Order Placed before the restaurant accepts it."
            )
            FaqCard(
                question = "Are card payments real?",
                answer = "No. FoodGo uses Cash on Delivery or a Demo Payment simulation only—zero real money is charged."
            )

            Button(
                onClick = onRaiseComplaint,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text("Raise a Complaint")
            }

            Text(
                text = "Your Support Tickets",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            if (state.complaints.isEmpty()) {
                Text(
                    text = "No submitted tickets yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.complaints.forEach { ticket ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(ticket.category, style = MaterialTheme.typography.titleSmall)
                                AssistChip(onClick = {}, label = { Text(ticket.status) })
                            }
                            ticket.orderId?.let { oid ->
                                Text(
                                    text = "Order #$oid",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(ticket.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubmitComplaintScreen(
    onNavigateBack: () -> Unit,
    viewModel: SupportViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val orders by viewModel.recentOrders.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Raise a Complaint",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.submittedSuccess) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Complaint recorded. Thank you for letting us know.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Text("Issue Category", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ComplaintCategory.entries.forEach { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { viewModel.selectCategory(category) },
                        label = { Text(category.label) }
                    )
                }
            }

            if (orders.isNotEmpty()) {
                Text("Related Order (optional)", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.selectedOrderId == null,
                        onClick = { viewModel.selectOrder(null) },
                        label = { Text("None") }
                    )
                    orders.take(5).forEach { order ->
                        FilterChip(
                            selected = state.selectedOrderId == order.orderId,
                            onClick = { viewModel.selectOrder(order.orderId) },
                            label = { Text(order.restaurantName) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::updateDescription,
                label = { Text("Describe what happened (min 10 chars)") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            state.errorMessage?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = viewModel::submitComplaint,
                enabled = !state.isSubmitting,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Submit Ticket")
                }
            }
        }
    }
}

@Composable
private fun FaqCard(question: String, answer: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(question, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(answer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
