package com.foodgo.app.features.restaurant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.foodgo.app.core.navigation.ProtectedDestination
import com.foodgo.app.core.ui.components.RestaurantSummaryCard
import com.foodgo.app.domain.model.AvailabilityFilter
import com.foodgo.app.domain.model.RestaurantSortOption

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RestaurantListScreen(
    initialCuisine: String?,
    isAuthenticated: Boolean,
    onNavigateBack: () -> Unit,
    onOpenRestaurantDetails: (String) -> Unit,
    onRequireAuth: (ProtectedDestination) -> Unit,
    viewModel: RestaurantListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialCuisine) {
        viewModel.applyInitialCuisine(initialCuisine)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.filter.selectedCuisine ?: "All Siliguri Restaurants (${state.restaurants.size})",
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
                    IconButton(onClick = { showFilterSheet = true }) {
                        Icon(
                            imageVector = Icons.Filled.FilterList,
                            contentDescription = "Open restaurant filters"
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
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = state.filter.availability == AvailabilityFilter.OPEN_NOW,
                        onClick = {
                            val next = if (state.filter.availability == AvailabilityFilter.OPEN_NOW) {
                                AvailabilityFilter.ALL
                            } else {
                                AvailabilityFilter.OPEN_NOW
                            }
                            viewModel.setAvailability(next)
                        },
                        label = { Text("Open Now") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter.availability == AvailabilityFilter.CLOSED,
                        onClick = {
                            val next = if (state.filter.availability == AvailabilityFilter.CLOSED) {
                                AvailabilityFilter.ALL
                            } else {
                                AvailabilityFilter.CLOSED
                            }
                            viewModel.setAvailability(next)
                        },
                        label = { Text("Closed") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter.minRating >= 4.0,
                        onClick = { viewModel.setMinRating(4.0) },
                        label = { Text("4.0+ Rated") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter.vegOnly,
                        onClick = viewModel::toggleVegOnly,
                        label = { Text("Pure Veg") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter.maxCostForTwo == 400,
                        onClick = { viewModel.setMaxCost(400) },
                        label = { Text("Under ₹400") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.filterByPinEnabled,
                        onClick = viewModel::toggleFilterByPin,
                        label = { Text("PIN ${state.activePinCode}") }
                    )
                }
            }

            if (state.restaurants.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "No restaurants match your current filters",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "Reset filters or switch your Siliguri availability criteria to see all 50 Zomato restaurants.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Button(onClick = viewModel::clearFilters) {
                        Text("Reset Restaurant Filters")
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(state.restaurants, key = { it.restaurantId }) { restaurant ->
                        RestaurantSummaryCard(
                            restaurant = restaurant,
                            isFavorite = restaurant.restaurantId in state.favoriteIds,
                            onClick = { onOpenRestaurantDetails(restaurant.restaurantId) },
                            onToggleFavorite = {
                                if (isAuthenticated) {
                                    viewModel.toggleFavorite(restaurant.restaurantId)
                                } else {
                                    onRequireAuth(ProtectedDestination.FAVORITES)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Sort Restaurants", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.filter.sortOption == RestaurantSortOption.RATING_HIGH_TO_LOW,
                        onClick = { viewModel.setSortOption(RestaurantSortOption.RATING_HIGH_TO_LOW) },
                        label = { Text("Top Rated") }
                    )
                    FilterChip(
                        selected = state.filter.sortOption == RestaurantSortOption.COST_LOW_TO_HIGH,
                        onClick = { viewModel.setSortOption(RestaurantSortOption.COST_LOW_TO_HIGH) },
                        label = { Text("Cost: Low to High") }
                    )
                    FilterChip(
                        selected = state.filter.sortOption == RestaurantSortOption.NAME_A_TO_Z,
                        onClick = { viewModel.setSortOption(RestaurantSortOption.NAME_A_TO_Z) },
                        label = { Text("A - Z") }
                    )
                }

                Text("Filter by Cuisine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.allCuisines.take(15).forEach { cuisine ->
                        FilterChip(
                            selected = state.filter.selectedCuisine == cuisine,
                            onClick = { viewModel.setCuisine(cuisine) },
                            label = { Text(cuisine) }
                        )
                    }
                }

                TextButton(onClick = {
                    viewModel.clearFilters()
                    showFilterSheet = false
                }) {
                    Text("Clear All Filters")
                }
                Button(
                    onClick = { showFilterSheet = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply Restaurant Filters")
                }
            }
        }
    }
}
