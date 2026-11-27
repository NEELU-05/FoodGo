package com.foodgo.app.features.food

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.foodgo.app.core.assets.FoodAssetRegistry
import com.foodgo.app.core.domain.CurrencyFormatter
import com.foodgo.app.core.navigation.ProtectedDestination
import com.foodgo.app.core.ui.components.RestaurantConflictDialog
import com.foodgo.app.core.ui.components.VegNonVegBadge
import com.foodgo.app.data.remote.FirestoreCollections

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailsScreen(
    restaurantId: String,
    foodId: String,
    isAuthenticated: Boolean,
    onNavigateBack: () -> Unit,
    onOpenCart: () -> Unit,
    onRequireAuth: (ProtectedDestination) -> Unit,
    viewModel: FoodDetailsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(restaurantId, foodId) {
        viewModel.load(restaurantId, foodId)
    }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val food = state.foodItem
    val restaurant = state.restaurant
    val canOrder = food?.availability == true && restaurant?.status == FirestoreCollections.STATUS_ACTIVE

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = food?.name ?: "Dish Details",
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
                    IconButton(onClick = {
                        if (isAuthenticated) {
                            viewModel.toggleFavorite()
                        } else {
                            onRequireAuth(ProtectedDestination.FAVORITES)
                        }
                    }) {
                        Icon(
                            imageVector = if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Toggle dish favorite",
                            tint = if (state.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { innerPadding ->
        if (food != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Image(
                    painter = painterResource(id = FoodAssetRegistry.resolve(food.imageKey)),
                    contentDescription = food.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VegNonVegBadge(isVeg = food.isVeg)
                    Text(
                        text = if (food.isVeg) "Vegetarian" else "Non-Vegetarian",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Text(
                    text = food.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
                )

                restaurant?.let {
                    Text(
                        text = "From ${it.name} (${it.locality})",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = CurrencyFormatter.format(food.price),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = food.description.ifBlank { "Freshly prepared dish from ${restaurant?.name ?: "FoodGo kitchen"}." },
                    style = MaterialTheme.typography.bodyLarge
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Quantity", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = viewModel::decrementQuantity) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                    }
                    Text(
                        text = state.quantity.toString(),
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = viewModel::incrementQuantity) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                    }
                }

                Button(
                    onClick = viewModel::addToCart,
                    enabled = canOrder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    val itemTotal = CurrencyFormatter.format(food.price * state.quantity)
                    Text(if (canOrder) "Add to Cart ($itemTotal)" else "Currently Unavailable")
                }

                OutlinedButton(
                    onClick = onOpenCart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Open Shopping Cart")
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    state.conflictPrompt?.let { conflict ->
        RestaurantConflictDialog(
            conflict = conflict,
            onKeepExisting = viewModel::dismissConflict,
            onReplaceCart = { viewModel.confirmReplaceCart(conflict.pendingAdd) }
        )
    }
}
