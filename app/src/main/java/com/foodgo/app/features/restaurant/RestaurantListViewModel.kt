package com.foodgo.app.features.restaurant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.domain.model.AvailabilityFilter
import com.foodgo.app.domain.model.RestaurantFilter
import com.foodgo.app.domain.model.RestaurantSortOption
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.FavoriteRepository
import com.foodgo.app.domain.usecase.FilterRestaurantsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RestaurantListUiState(
    val restaurants: List<RestaurantEntity> = emptyList(),
    val allCuisines: List<String> = emptyList(),
    val filter: RestaurantFilter = RestaurantFilter(),
    val favoriteIds: Set<String> = emptySet(),
    val activePinCode: String = "734001",
    val filterByPinEnabled: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RestaurantListViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val userPrefsDao: UserPrefsDao,
    private val authRepository: AuthRepository,
    private val favoriteRepository: FavoriteRepository,
    private val filterRestaurantsUseCase: FilterRestaurantsUseCase
) : ViewModel() {

    private val _filter = MutableStateFlow(RestaurantFilter())
    private val _filterByPin = MutableStateFlow(false)

    private val favoriteIdsFlow = authRepository.observeSession().flatMapLatest { session ->
        favoriteRepository.observeFavoriteRestaurantIds(session.ownerKey)
    }

    val uiState: StateFlow<RestaurantListUiState> = combine(
        catalogRepository.observeRestaurants(),
        userPrefsDao.observePrefs(),
        favoriteIdsFlow,
        _filter,
        _filterByPin
    ) { allRestaurants, prefs, favIds, currentFilter, filterByPin ->
        val pin = prefs?.activePinCode ?: "734001"
        val effectiveFilter = currentFilter.copy(
            pinCodeFilter = if (filterByPin) pin else null
        )
        val filtered = filterRestaurantsUseCase(allRestaurants, effectiveFilter)
        val cuisines = allRestaurants
            .flatMap { it.cuisinesCsv.split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        RestaurantListUiState(
            restaurants = filtered,
            allCuisines = cuisines,
            filter = currentFilter,
            favoriteIds = favIds.toSet(),
            activePinCode = pin,
            filterByPinEnabled = filterByPin
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RestaurantListUiState())

    fun applyInitialCuisine(cuisine: String?) {
        if (!cuisine.isNullOrBlank()) {
            _filter.update { it.copy(selectedCuisine = cuisine) }
        }
    }

    fun setAvailability(availability: AvailabilityFilter) {
        _filter.update { it.copy(availability = availability) }
    }

    fun setCuisine(cuisine: String?) {
        _filter.update { it.copy(selectedCuisine = if (it.selectedCuisine == cuisine) null else cuisine) }
    }

    fun setMinRating(minRating: Double) {
        _filter.update { it.copy(minRating = if (it.minRating == minRating) 0.0 else minRating) }
    }

    fun setMaxCost(maxCost: Int?) {
        _filter.update { it.copy(maxCostForTwo = if (it.maxCostForTwo == maxCost) null else maxCost) }
    }

    fun toggleVegOnly() {
        _filter.update { it.copy(vegOnly = !it.vegOnly) }
    }

    fun toggleFilterByPin() {
        _filterByPin.update { !it }
    }

    fun setSortOption(option: RestaurantSortOption) {
        _filter.update { it.copy(sortOption = option) }
    }

    fun clearFilters() {
        _filter.value = RestaurantFilter()
        _filterByPin.value = false
    }

    fun toggleFavorite(restaurantId: String) {
        val owner = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            favoriteRepository.toggleRestaurantFavorite(owner, restaurantId)
        }
    }
}
