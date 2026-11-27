package com.foodgo.app.domain.model

import com.foodgo.app.data.local.entity.CategoryEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity

enum class AvailabilityFilter {
    ALL,
    OPEN_NOW,
    CLOSED
}

enum class RestaurantSortOption {
    RATING_HIGH_TO_LOW,
    COST_LOW_TO_HIGH,
    NAME_A_TO_Z
}

data class RestaurantFilter(
    val availability: AvailabilityFilter = AvailabilityFilter.ALL,
    val selectedCuisine: String? = null,
    val selectedCategory: String? = null,
    val minRating: Double = 0.0,
    val maxCostForTwo: Int? = null,
    val vegOnly: Boolean = false,
    val pinCodeFilter: String? = null,
    val sortOption: RestaurantSortOption = RestaurantSortOption.RATING_HIGH_TO_LOW
)

data class CatalogSearchResult(
    val restaurants: List<RestaurantEntity> = emptyList(),
    val dishes: List<DishSearchMatch> = emptyList()
)

data class DishSearchMatch(
    val foodItem: FoodItemEntity,
    val restaurantName: String,
    val restaurantOpen: Boolean
)

data class CategoryMenuGroup(
    val category: CategoryEntity?,
    val categoryName: String,
    val items: List<FoodItemEntity>
)
