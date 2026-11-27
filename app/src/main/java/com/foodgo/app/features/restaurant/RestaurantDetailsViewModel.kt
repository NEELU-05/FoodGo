package com.foodgo.app.features.restaurant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.domain.model.CategoryMenuGroup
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RestaurantDetailsUiState(
    val restaurant: RestaurantEntity? = null,
    val menuGroups: List<CategoryMenuGroup> = emptyList(),
    val isFavorite: Boolean = false,
    val vegFilterOnly: Boolean = false,
    val cartQuantitiesByFoodId: Map<String, Int> = emptyMap(),
    val cartTotalItems: Int = 0,
    val conflictPrompt: AddToCartResult.RestaurantConflict? = null,
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RestaurantDetailsViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val authRepository: AuthRepository,
    private val favoriteRepository: FavoriteRepository,
    private val cartRepository: CartRepository
) : ViewModel() {

    private val _restaurantId = MutableStateFlow<String?>(null)
    private val _vegFilter = MutableStateFlow(false)
    private val _conflict = MutableStateFlow<AddToCartResult.RestaurantConflict?>(null)
    private val _feedback = MutableStateFlow<String?>(null)

    private val restaurantFlow = _restaurantId.flatMapLatest { id ->
        if (id == null) flowOf(null) else catalogRepository.observeRestaurantById(id)
    }
    private val categoriesFlow = _restaurantId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else catalogRepository.observeCategories(id)
    }
    private val itemsFlow = _restaurantId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else catalogRepository.observeFoodItems(id)
    }
    private val favIdsFlow = authRepository.observeSession().flatMapLatest { session ->
        favoriteRepository.observeFavoriteRestaurantIds(session.ownerKey)
    }
    private val cartFlow = authRepository.observeSession().flatMapLatest { session ->
        cartRepository.observeCart(session.ownerKey)
    }

    val uiState: StateFlow<RestaurantDetailsUiState> = combine(
        restaurantFlow,
        categoriesFlow,
        itemsFlow,
        favIdsFlow,
        cartFlow,
        _vegFilter,
        _conflict,
        _feedback
    ) { vals ->
        val restaurant = vals[0] as? RestaurantEntity
        @Suppress("UNCHECKED_CAST")
        val categories = vals[1] as List<com.foodgo.app.data.local.entity.CategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val items = vals[2] as List<FoodItemEntity>
        @Suppress("UNCHECKED_CAST")
        val favIds = vals[3] as List<String>
        @Suppress("UNCHECKED_CAST")
        val cartItems = vals[4] as List<CartItemEntity>
        val vegOnly = vals[5] as Boolean
        val conflict = vals[6] as? AddToCartResult.RestaurantConflict
        val feedback = vals[7] as? String

        val visibleItems = if (vegOnly) items.filter { it.isVeg } else items
        val categoryMap = categories.associateBy { it.categoryId }
        val grouped = visibleItems
            .groupBy { it.categoryId }
            .entries
            .sortedBy { categoryMap[it.key]?.sortOrder ?: Int.MAX_VALUE }
            .map { (catId, foodList) ->
                val cat = categoryMap[catId]
                CategoryMenuGroup(
                    category = cat,
                    categoryName = cat?.categoryName ?: "Menu",
                    items = foodList.sortedBy { it.name }
                )
            }

        RestaurantDetailsUiState(
            restaurant = restaurant,
            menuGroups = grouped,
            isFavorite = restaurant?.restaurantId in favIds,
            vegFilterOnly = vegOnly,
            cartQuantitiesByFoodId = cartItems.associate { it.foodId to it.quantity },
            cartTotalItems = cartItems.sumOf { it.quantity },
            conflictPrompt = conflict,
            feedbackMessage = feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RestaurantDetailsUiState())

    fun load(restaurantId: String) {
        _restaurantId.value = restaurantId
    }

    fun toggleVegOnly() {
        _vegFilter.update { !it }
    }

    fun toggleFavorite() {
        val rid = _restaurantId.value ?: return
        val uid = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            favoriteRepository.toggleRestaurantFavorite(uid, rid)
        }
    }

    fun addToCart(item: FoodItemEntity) {
        val rest = uiState.value.restaurant ?: return
        val owner = authRepository.currentOwnerKey()
        viewModelScope.launch {
            when (val res = cartRepository.addItem(owner, rest, item, 1)) {
                AddToCartResult.Added -> _feedback.value = "Added ${item.name} to cart."
                AddToCartResult.Unavailable -> _feedback.value = "${rest.name} or item is currently unavailable."
                is AddToCartResult.RestaurantConflict -> _conflict.value = res
            }
        }
    }

    fun updateQuantity(foodId: String, newQty: Int) {
        val owner = authRepository.currentOwnerKey()
        viewModelScope.launch {
            cartRepository.updateQuantity(owner, foodId, newQty)
        }
    }

    fun confirmReplaceCart(pending: PendingCartAdd) {
        val owner = authRepository.currentOwnerKey()
        viewModelScope.launch {
            cartRepository.replaceCartAndAdd(owner, pending)
            _conflict.value = null
            _feedback.value = "Cart replaced with ${pending.foodItem.name}."
        }
    }

    fun dismissConflict() {
        _conflict.value = null
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
