package com.foodgo.app.domain.usecase

import com.foodgo.app.data.local.entity.CategoryEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.domain.model.AvailabilityFilter
import com.foodgo.app.domain.model.CatalogSearchResult
import com.foodgo.app.domain.model.DishSearchMatch
import com.foodgo.app.domain.model.RestaurantFilter
import com.foodgo.app.domain.model.RestaurantSortOption
import javax.inject.Inject

class FilterRestaurantsUseCase @Inject constructor() {

    operator fun invoke(
        restaurants: List<RestaurantEntity>,
        filter: RestaurantFilter
    ): List<RestaurantEntity> {
        val filtered = restaurants.filter { restaurant ->
            val matchesPin = filter.pinCodeFilter.isNullOrBlank() ||
                filter.pinCodeFilter in restaurant.servicePinCodesCsv.split(",").map { it.trim() }

            val isOpen = restaurant.status == FirestoreCollections.STATUS_ACTIVE
            val matchesAvailability = when (filter.availability) {
                AvailabilityFilter.ALL -> true
                AvailabilityFilter.OPEN_NOW -> isOpen
                AvailabilityFilter.CLOSED -> !isOpen
            }

            val cuisineQuery = filter.selectedCuisine?.trim()?.lowercase()
            val matchesCuisine = cuisineQuery.isNullOrEmpty() ||
                restaurant.cuisinesCsv.lowercase().contains(cuisineQuery)

            val categoryQuery = filter.selectedCategory?.trim()?.lowercase()
            val matchesCategory = categoryQuery.isNullOrEmpty() ||
                restaurant.cuisinesCsv.lowercase().contains(categoryQuery) ||
                restaurant.name.lowercase().contains(categoryQuery)

            val matchesRating = restaurant.ratingAvg >= filter.minRating
            val matchesCost = filter.maxCostForTwo == null || restaurant.costForTwo <= filter.maxCostForTwo
            val matchesVeg = !filter.vegOnly || restaurant.vegOnly

            matchesPin &&
                matchesAvailability &&
                matchesCuisine &&
                matchesCategory &&
                matchesRating &&
                matchesCost &&
                matchesVeg
        }

        return when (filter.sortOption) {
            RestaurantSortOption.RATING_HIGH_TO_LOW ->
                filtered.sortedWith(compareByDescending<RestaurantEntity> { it.ratingAvg }.thenBy { it.name })
            RestaurantSortOption.COST_LOW_TO_HIGH ->
                filtered.sortedWith(compareBy<RestaurantEntity> { it.costForTwo }.thenByDescending { it.ratingAvg })
            RestaurantSortOption.NAME_A_TO_Z ->
                filtered.sortedBy { it.name }
        }
    }
}

class SearchCatalogUseCase @Inject constructor() {

    operator fun invoke(
        rawQuery: String,
        restaurants: List<RestaurantEntity>,
        foodItems: List<FoodItemEntity>,
        categories: List<CategoryEntity>
    ): CatalogSearchResult {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return CatalogSearchResult()

        val restaurantsById = restaurants.associateBy { it.restaurantId }
        val categoryNamesById = categories.associate { it.categoryId to it.categoryName.lowercase() }

        val matchedRestaurants = restaurants.filter { r ->
            r.name.lowercase().contains(q) ||
                r.cuisinesCsv.lowercase().contains(q) ||
                r.locality.lowercase().contains(q)
        }

        val matchedDishes = foodItems.mapNotNull { item ->
            val catName = categoryNamesById[item.categoryId].orEmpty()
            val matches = item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                catName.contains(q)
            if (!matches) {
                null
            } else {
                val r = restaurantsById[item.restaurantId]
                DishSearchMatch(
                    foodItem = item,
                    restaurantName = r?.name ?: "FoodGo Restaurant",
                    restaurantOpen = r?.status == FirestoreCollections.STATUS_ACTIVE
                )
            }
        }

        return CatalogSearchResult(
            restaurants = matchedRestaurants,
            dishes = matchedDishes
        )
    }
}
