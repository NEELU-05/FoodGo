package com.foodgo.app.features.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.domain.repository.AddToCartResult
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.CartRepository
import com.foodgo.app.domain.repository.FavoriteRepository
import com.foodgo.app.domain.repository.PendingCartAdd
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FoodDetailsUiState(
    val restaurant: RestaurantEntity? = null,
    val foodItem: FoodItemEntity? = null,
    val isFavorite: Boolean = false,
    val quantity: Int = 1,
    val conflictPrompt: AddToCartResult.RestaurantConflict? = null,
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FoodDetailsViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val authRepository: AuthRepository,
    private val favoriteRepository: FavoriteRepository,
    private val cartRepository: CartRepository
) : ViewModel() {

    private val _ids = MutableStateFlow<Pair<String, String>?>(null)
    private val _quantity = MutableStateFlow(1)
    private val _conflict = MutableStateFlow<AddToCartResult.RestaurantConflict?>(null)
    private val _feedback = MutableStateFlow<String?>(null)

    private val restaurantFlow = _ids.flatMapLatest { pair ->
        if (pair == null) flowOf(null) else catalogRepository.observeRestaurantById(pair.first)
    }
    private val foodFlow = _ids.flatMapLatest { pair ->
        if (pair == null) flowOf(null) else catalogRepository.observeFoodItemById(pair.second)
    }
    private val favFoodIdsFlow = authRepository.observeSession().flatMapLatest { session ->
        favoriteRepository.observeFavoriteFoodIds(session.ownerKey)
    }

    val uiState: StateFlow<FoodDetailsUiState> = combine(
        restaurantFlow,
        foodFlow,
        favFoodIdsFlow,
        _quantity,
        _conflict,
        _feedback
    ) { vals ->
        val restaurant = vals[0] as? RestaurantEntity
        val food = vals[1] as? FoodItemEntity
        @Suppress("UNCHECKED_CAST")
        val favIds = vals[2] as List<String>
        val qty = vals[3] as Int
        val conflict = vals[4] as? AddToCartResult.RestaurantConflict
        val feedback = vals[5] as? String

        FoodDetailsUiState(
            restaurant = restaurant,
            foodItem = food,
            isFavorite = food?.foodId in favIds,
            quantity = qty,
            conflictPrompt = conflict,
            feedbackMessage = feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FoodDetailsUiState())

    fun load(restaurantId: String, foodId: String) {
        if (_ids.value == restaurantId to foodId) return
        _ids.value = restaurantId to foodId
        viewModelScope.launch {
            catalogRepository.getFoodItemById(foodId)?.let { item ->
                favoriteRepository.recordRecentlyViewed(item)
            }
        }
    }

    fun incrementQuantity() {
        _quantity.value = (_quantity.value + 1).coerceAtMost(20)
    }

    fun decrementQuantity() {
        _quantity.value = (_quantity.value - 1).coerceAtLeast(1)
    }

    fun toggleFavorite() {
        val pair = _ids.value ?: return
        val uid = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            favoriteRepository.toggleFoodFavorite(uid, pair.first, pair.second)
        }
    }

    fun addToCart() {
        val state = uiState.value
        val rest = state.restaurant ?: return
        val food = state.foodItem ?: return
        val owner = authRepository.currentOwnerKey()
        viewModelScope.launch {
            when (val res = cartRepository.addItem(owner, rest, food, state.quantity)) {
                AddToCartResult.Added -> _feedback.value = "Added ${state.quantity}x ${food.name} to cart."
                AddToCartResult.Unavailable -> _feedback.value = "Restaurant or dish is currently unavailable."
                is AddToCartResult.RestaurantConflict -> _conflict.value = res
            }
        }
    }

    fun confirmReplaceCart(pending: PendingCartAdd) {
        val owner = authRepository.currentOwnerKey()
        viewModelScope.launch {
            cartRepository.replaceCartAndAdd(owner, pending)
            _conflict.value = null
            _feedback.value = "Cart cleared and ${pending.foodItem.name} added."
        }
    }

    fun dismissConflict() {
        _conflict.value = null
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
