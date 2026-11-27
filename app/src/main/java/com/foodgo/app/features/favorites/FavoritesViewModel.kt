package com.foodgo.app.features.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.FavoriteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FavoritesUiState(
    val favoriteRestaurants: List<RestaurantEntity> = emptyList(),
    val favoriteFoods: List<FoodItemEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    catalogRepository: CatalogRepository,
    private val authRepository: AuthRepository,
    private val favoriteRepository: FavoriteRepository
) : ViewModel() {

    private val sessionFlow = authRepository.observeSession()

    private val favRestIdsFlow = sessionFlow.flatMapLatest { session ->
        favoriteRepository.observeFavoriteRestaurantIds(session.ownerKey)
    }

    private val favFoodIdsFlow = sessionFlow.flatMapLatest { session ->
        favoriteRepository.observeFavoriteFoodIds(session.ownerKey)
    }

    val uiState: StateFlow<FavoritesUiState> = combine(
        favRestIdsFlow,
        favFoodIdsFlow,
        catalogRepository.observeRestaurants(),
        catalogRepository.observeAllFoodItems()
    ) { restIds, foodIds, restaurants, foods ->
        val restSet = restIds.toSet()
        val foodSet = foodIds.toSet()
        FavoritesUiState(
            favoriteRestaurants = restaurants.filter { it.restaurantId in restSet },
            favoriteFoods = foods.filter { it.foodId in foodSet }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoritesUiState())

    fun removeRestaurantFavorite(restaurantId: String) {
        val owner = authRepository.currentOwnerKey()
        viewModelScope.launch {
            favoriteRepository.toggleRestaurantFavorite(owner, restaurantId)
        }
    }

    fun removeFoodFavorite(restaurantId: String, foodId: String) {
        val owner = authRepository.currentOwnerKey()
        viewModelScope.launch {
            favoriteRepository.toggleFoodFavorite(owner, restaurantId, foodId)
        }
    }
}
