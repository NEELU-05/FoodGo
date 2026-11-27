package com.foodgo.app.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.local.dao.UserPrefsDao
import com.foodgo.app.data.local.entity.CouponEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RecentlyViewedEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.domain.model.AppSession
import com.foodgo.app.domain.repository.AuthRepository
import com.foodgo.app.domain.repository.CartRepository
import com.foodgo.app.domain.repository.FavoriteRepository
import com.foodgo.app.domain.validation.ServiceabilityValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val activeCity: String = "Siliguri",
    val activePinCode: String = "734001",
    val isServiceableZone: Boolean = true,
    val isAuthenticated: Boolean = false,
    val customerName: String = "Guest",
    val cuisineCategories: List<String> = emptyList(),
    val popularRestaurants: List<RestaurantEntity> = emptyList(),
    val topRatedRestaurants: List<RestaurantEntity> = emptyList(),
    val nearPinRestaurants: List<RestaurantEntity> = emptyList(),
    val featuredDishes: List<FoodItemEntity> = emptyList(),
    val coupons: List<CouponEntity> = emptyList(),
    val recentlyViewed: List<RecentlyViewedEntity> = emptyList(),
    val favoriteRestaurantIds: Set<String> = emptySet(),
    val cartItemCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val userPrefsDao: UserPrefsDao,
    private val authRepository: AuthRepository,
    private val favoriteRepository: FavoriteRepository,
    private val cartRepository: CartRepository
) : ViewModel() {

    private val sessionFlow = authRepository.observeSession()

    private val cartCountFlow = sessionFlow.flatMapLatest { session ->
        cartRepository.observeCart(session.ownerKey)
    }

    private val favoriteIdsFlow = sessionFlow.flatMapLatest { session ->
        favoriteRepository.observeFavoriteRestaurantIds(session.ownerKey)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        userPrefsDao.observePrefs(),
        sessionFlow,
        catalogRepository.observeRestaurants(),
        catalogRepository.observeAllFoodItems(),
        catalogRepository.observeActiveCoupons(),
        favoriteRepository.observeRecentlyViewed(),
        favoriteIdsFlow,
        cartCountFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as? com.foodgo.app.data.local.entity.UserPrefsEntity
        val session = values[1] as AppSession
        @Suppress("UNCHECKED_CAST")
        val restaurants = values[2] as List<RestaurantEntity>
        @Suppress("UNCHECKED_CAST")
        val allDishes = values[3] as List<FoodItemEntity>
        @Suppress("UNCHECKED_CAST")
        val coupons = values[4] as List<CouponEntity>
        @Suppress("UNCHECKED_CAST")
        val recentlyViewed = values[5] as List<RecentlyViewedEntity>
        @Suppress("UNCHECKED_CAST")
        val favIds = (values[6] as List<String>).toSet()
        @Suppress("UNCHECKED_CAST")
        val cartItems = values[7] as List<com.foodgo.app.data.local.entity.CartItemEntity>

        val city = prefs?.activeCity ?: "Siliguri"
        val pin = prefs?.activePinCode ?: "734001"
        val serviceable = ServiceabilityValidator.isServiceable(city, pin)

        val nearPin = restaurants.filter { r ->
            r.city.equals(city, true) &&
                pin in r.servicePinCodesCsv.split(",").map { it.trim() }
        }
        val activeNearPin = nearPin.filter { it.status == FirestoreCollections.STATUS_ACTIVE }
        val baseList = activeNearPin.ifEmpty { restaurants.filter { it.status == FirestoreCollections.STATUS_ACTIVE } }

        val cuisines = restaurants
            .flatMap { it.cuisinesCsv.split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(12)

        HomeUiState(
            activeCity = city,
            activePinCode = pin,
            isServiceableZone = serviceable,
            isAuthenticated = session.isAuthenticated,
            customerName = session.user?.name?.split(" ")?.firstOrNull() ?: "Guest",
            cuisineCategories = cuisines,
            popularRestaurants = baseList.take(8),
            topRatedRestaurants = baseList.sortedByDescending { it.ratingAvg }.take(8),
            nearPinRestaurants = nearPin.take(10),
            featuredDishes = allDishes.filter { it.availability }.take(10),
            coupons = coupons,
            recentlyViewed = recentlyViewed,
            favoriteRestaurantIds = favIds,
            cartItemCount = cartItems.sumOf { it.quantity }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            catalogRepository.syncFromFirestoreIfStale(force = false)
        }
    }

    fun toggleFavorite(restaurantId: String) {
        val owner = authRepository.currentUserId() ?: return
        viewModelScope.launch {
            favoriteRepository.toggleRestaurantFavorite(owner, restaurantId)
        }
    }
}
