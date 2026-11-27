package com.foodgo.app.features.location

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.foodgo.app.core.ui.theme.SaffronContainer
import com.foodgo.app.core.ui.theme.SaffronSecondary
import com.foodgo.app.core.ui.theme.VegContainer
import com.foodgo.app.core.ui.theme.VegEmerald
import com.foodgo.app.data.local.entity.SavedAddressEntity
import com.foodgo.app.domain.model.ServiceabilitySummary
import com.foodgo.app.domain.validation.AddressValidator
import com.foodgo.app.domain.validation.ServiceabilityValidator

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LocationSelectionScreen(
    isOnboarding: Boolean,
    onNavigateBack: () -> Unit,
    onConfirmed: () -> Unit,
    onManageSavedAddresses: () -> Unit,
    viewModel: LocationSelectionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                LocationNavEvent.Confirmed -> onConfirmed()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isOnboarding) "Choose Delivery Location" else "Select Delivery Area",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                navigationIcon = {
                    if (!isOnboarding) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Navigate back"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ServiceabilityBannerCard(summary = state.serviceability)

            if (state.savedAddresses.isNotEmpty()) {
                Text(
                    text = "Saved Delivery Addresses",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                state.savedAddresses.forEach { addr ->
                    val selected = state.activeAddressId == addr.addressId ||
                        (state.activeAddressId == null && addr.isDefault)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.selectSavedAddress(addr) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { viewModel.selectSavedAddress(addr) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${addr.label} • ${addr.recipientName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${addr.addressLine1}, ${addr.city} - ${addr.pinCode}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Quick Select Siliguri PIN Codes (734001–734015)",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                state.availablePinCodes.forEach { pin ->
                    FilterChip(
                        selected = state.selectedPinCode == pin && state.selectedCity.equals("Siliguri", true),
                        onClick = { viewModel.selectSiliguriPin(pin) },
                        label = { Text(pin) }
                    )
                }
            }

            OutlinedTextField(
                value = state.selectedCity,
                onValueChange = viewModel::onCityChanged,
                label = { Text("Delivery City") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.selectedPinCode,
                onValueChange = viewModel::onPinCodeChanged,
                label = { Text("6-Digit PIN Code") },
                isError = !state.serviceability.isPinSyntaxValid,
                supportingText = if (!state.serviceability.isPinSyntaxValid) {
                    { Text("Enter a valid 6-digit PIN code.") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (state.isSignedIn) {
                OutlinedButton(
                    onClick = onManageSavedAddresses,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Manage Saved Addresses")
                }
            }

            Button(
                onClick = viewModel::confirmLocation,
                enabled = state.serviceability.isPinSyntaxValid && !state.isConfirming,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (state.isConfirming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Confirm Delivery Area")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressListScreen(
    onNavigateBack: () -> Unit,
    onAddAddress: () -> Unit,
    onEditAddress: (String) -> Unit,
    viewModel: AddressViewModel = hiltViewModel()
) {
    val addresses by viewModel.addresses.collectAsState()
    val restaurants by viewModel.restaurants.collectAsState()
    var pendingDeleteAddress by remember { mutableStateOf<SavedAddressEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Saved Delivery Addresses",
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
                actions = {
                    IconButton(onClick = onAddAddress) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add new delivery address"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { innerPadding ->
        if (addresses.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No saved delivery addresses yet",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Add a Siliguri street address and 6-digit PIN code (734001–734015) to verify restaurant delivery coverage before checkout.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onAddAddress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Add Delivery Address")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(addresses, key = { it.addressId }) { addr ->
                    val serviceability = ServiceabilityValidator.evaluateServiceability(
                        addr.city,
                        addr.pinCode,
                        restaurants
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.selectActiveAddress(addr.addressId) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = addr.isDefault,
                                    onClick = { viewModel.selectActiveAddress(addr.addressId) }
                                )
                                Text(
                                    text = addr.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (addr.isDefault) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text("Active")
                                    }
                                }
                                IconButton(onClick = { onEditAddress(addr.addressId) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit ${addr.label} delivery address"
                                    )
                                }
                                IconButton(onClick = { pendingDeleteAddress = addr }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete ${addr.label} delivery address",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Text(
                                text = "${addr.recipientName} • ${addr.phone}",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = buildString {
                                    append(addr.addressLine1)
                                    addr.addressLine2?.let { append(", $it") }
                                    addr.landmark?.let { append(" (Near $it)") }
                                    append("\n${addr.city}, ${addr.state} - ${addr.pinCode}")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (serviceability.isServiceable) {
                                    "${serviceability.openRestaurantCount} Open Restaurants in ${addr.pinCode}"
                                } else {
                                    "Outside Siliguri Service Area (${addr.pinCode})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (serviceability.isServiceable) VegEmerald else SaffronSecondary
                            )
                        }
                    }
                }
                item {
                    Button(
                        onClick = onAddAddress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Add Delivery Address")
                    }
                }
            }
        }
    }

    pendingDeleteAddress?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAddress = null },
            title = { Text("Confirm Address Deletion") },
            text = {
                Text("Remove '${target.label}' (${target.addressLine1}, ${target.pinCode}) from your saved delivery addresses? You can add it again anytime.")
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAddress = null }) {
                    Text("Keep Delivery Address")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAddress(target.addressId)
                        pendingDeleteAddress = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Confirm Address Deletion")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddressFormScreen(
    addressId: String?,
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: AddressViewModel = hiltViewModel()
) {
    val state by viewModel.formState.collectAsState()

    LaunchedEffect(addressId) {
        viewModel.loadForEdit(addressId)
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                AddressNavEvent.Saved -> onSaved()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (addressId == null) "Add Delivery Address" else "Edit Delivery Address",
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Address Label", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AddressValidator.LABELS.forEach { label ->
                    FilterChip(
                        selected = state.label == label,
                        onClick = { viewModel.onLabelSelected(label) },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = state.recipientName,
                onValueChange = viewModel::onRecipientNameChanged,
                label = { Text("Recipient Name") },
                isError = state.recipientNameError != null,
                supportingText = state.recipientNameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.phone,
                onValueChange = viewModel::onPhoneChanged,
                label = { Text("Mobile Number") },
                isError = state.phoneError != null,
                supportingText = state.phoneError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.addressLine1,
                onValueChange = viewModel::onAddressLine1Changed,
                label = { Text("House / Flat / Street Line") },
                isError = state.addressLine1Error != null,
                supportingText = state.addressLine1Error?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.landmark,
                onValueChange = viewModel::onLandmarkChanged,
                label = { Text("Landmark (Optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.city,
                    onValueChange = viewModel::onCityChanged,
                    label = { Text("City") },
                    isError = state.cityError != null,
                    supportingText = state.cityError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.pinCode,
                    onValueChange = viewModel::onPinCodeChanged,
                    label = { Text("PIN Code") },
                    isError = state.pinCodeError != null,
                    supportingText = state.pinCodeError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ServiceabilityValidator.SILIGURI_PIN_CODES.take(6).forEach { pin ->
                    FilterChip(
                        selected = state.pinCode == pin && state.city.equals("Siliguri", true),
                        onClick = { viewModel.selectQuickSiliguriPin(pin) },
                        label = { Text(pin) }
                    )
                }
            }

            ServiceabilityBannerCard(summary = state.serviceability)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = state.makeDefault,
                    onCheckedChange = viewModel::onMakeDefaultChanged
                )
                Text("Set as default delivery address", style = MaterialTheme.typography.bodyLarge)
            }

            state.generalError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = viewModel::saveAddress,
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Save Delivery Address")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ServiceabilityBannerCard(summary: ServiceabilitySummary) {
    val bgColor = if (summary.isServiceable) VegContainer else SaffronContainer
    val iconColor = if (summary.isServiceable) VegEmerald else SaffronSecondary
    val icon = if (summary.isServiceable) Icons.Filled.CheckCircle else Icons.Filled.Warning

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconColor)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${summary.city} • PIN ${summary.pinCode.ifBlank { "------" }}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = summary.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
