package com.foodgo.app.domain.usecase

import com.foodgo.app.data.local.entity.CategoryEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.domain.model.AvailabilityFilter
import com.foodgo.app.domain.model.RestaurantFilter
import com.foodgo.app.domain.model.RestaurantSortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryUseCasesTest {

    private val restaurants = listOf(
        RestaurantEntity(
            restaurantId = "r1",
            name = "Biryani House",
            description = "Authentic Biryani",
            address = "Sevoke Rd",
            locality = "Sevoke",
            city = "Siliguri",
            servicePinCodesCsv = "734001,734002",
            cuisinesCsv = "Biryani, North Indian",
            costForTwo = 450,
            ratingAvg = 4.6,
            ratingCount = "1K+",
            imageKey = "cat_biryani",
            status = FirestoreCollections.STATUS_ACTIVE,
            vegOnly = false,
            syncedAtEpochMs = 0L
        ),
        RestaurantEntity(
            restaurantId = "r2",
            name = "Green Thali",
            description = "Pure Veg Meals",
            address = "Hakimpara",
            locality = "Hakimpara",
            city = "Siliguri",
            servicePinCodesCsv = "734001",
            cuisinesCsv = "North Indian, Thalis",
            costForTwo = 300,
            ratingAvg = 4.1,
            ratingCount = "500+",
            imageKey = "cat_thali",
            status = FirestoreCollections.STATUS_ACTIVE,
            vegOnly = true,
            syncedAtEpochMs = 0L
        ),
        RestaurantEntity(
            restaurantId = "r3",
            name = "Closed Wok",
            description = "Late night Chinese",
            address = "Pradhan Nagar",
            locality = "Pradhan Nagar",
            city = "Siliguri",
            servicePinCodesCsv = "734003",
            cuisinesCsv = "Chinese, Momos",
            costForTwo = 350,
            ratingAvg = 3.8,
            ratingCount = "200+",
            imageKey = "cat_chinese",
            status = FirestoreCollections.STATUS_INACTIVE,
            vegOnly = false,
            syncedAtEpochMs = 0L
        )
    )

    private val filterUseCase = FilterRestaurantsUseCase()
    private val searchUseCase = SearchCatalogUseCase()

    @Test
    fun `filter use case handles open closed veg rating cost and pin filters`() {
        assertEquals(2, filterUseCase(restaurants, RestaurantFilter(availability = AvailabilityFilter.OPEN_NOW)).size)
        assertEquals(1, filterUseCase(restaurants, RestaurantFilter(availability = AvailabilityFilter.CLOSED)).size)
        assertEquals("r2", filterUseCase(restaurants, RestaurantFilter(vegOnly = true)).single().restaurantId)
        assertEquals("r1", filterUseCase(restaurants, RestaurantFilter(minRating = 4.5)).single().restaurantId)
        assertEquals(listOf("r2", "r3"), filterUseCase(restaurants, RestaurantFilter(maxCostForTwo = 350, sortOption = RestaurantSortOption.COST_LOW_TO_HIGH)).map { it.restaurantId })
        assertEquals("r3", filterUseCase(restaurants, RestaurantFilter(pinCodeFilter = "734003")).single().restaurantId)
    }

    @Test
    fun `search use case matches restaurant names cuisines and food items case-insensitively`() {
        val categories = listOf(CategoryEntity("c1", "r1", "Royal Biryani", 1))
        val foods = listOf(
            FoodItemEntity("f1", "r1", "c1", "Chicken Dum Biryani", "Slow cooked", 280.0, "cat_biryani", false, true),
            FoodItemEntity("f2", "r2", "c2", "Paneer Thali", "Homemade", 220.0, "cat_thali", true, true)
        )

        val result = searchUseCase("dum biryani", restaurants, foods, categories)
        assertTrue(result.restaurants.isEmpty())
        assertEquals("f1", result.dishes.single().foodItem.foodId)

        val momoRes = searchUseCase("MOMOS", restaurants, foods, categories)
        assertEquals("r3", momoRes.restaurants.single().restaurantId)
    }
}
