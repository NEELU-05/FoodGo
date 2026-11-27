package com.foodgo.app.data.seed

import com.foodgo.app.core.assets.FoodAssetRegistry
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.data.remote.dto.SeedCatalogPayload
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogSeedValidationTest {

    private val json = Json { ignoreUnknownKeys = false }

    private fun locateSeedFile(): File {
        val candidates = listOf(
            File("src/main/assets/zomato_siliguri_seed.json"),
            File("app/src/main/assets/zomato_siliguri_seed.json")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Unable to locate zomato_siliguri_seed.json from ${File(".").absolutePath}")
    }

    @Test
    fun `bundled zomato siliguri seed satisfies 50 restaurants 45 open 5 closed and 734001-734015 pin codes`() {
        val rawJson = locateSeedFile().readText(Charsets.UTF_8)
        assertFalse("Seed JSON must not contain http:// URLs", rawJson.contains("http://", ignoreCase = true))
        assertFalse("Seed JSON must not contain https:// URLs", rawJson.contains("https://", ignoreCase = true))

        val payload = json.decodeFromString(SeedCatalogPayload.serializer(), rawJson)
        val expectedPins = (734001..734015).map { it.toString() }.toSet()

        assertEquals("Siliguri", payload.city)
        assertEquals(50, payload.restaurants.size)
        assertEquals(
            45,
            payload.restaurants.count { it.status == FirestoreCollections.STATUS_ACTIVE }
        )
        assertEquals(
            5,
            payload.restaurants.count { it.status == FirestoreCollections.STATUS_INACTIVE }
        )

        val placeholder = FoodAssetRegistry.resolve("food_placeholder")
        val restaurantIds = payload.restaurants.map { it.restaurantId }.toSet()
        assertEquals(50, restaurantIds.size)

        payload.restaurants.forEach { restaurant ->
            assertEquals("Siliguri", restaurant.city)
            assertTrue(
                "Restaurant ${restaurant.restaurantId} missing Siliguri pin codes",
                restaurant.servicePinCodes.toSet().containsAll(expectedPins)
            )
            assertTrue("Restaurant ${restaurant.restaurantId} rating < 4.0", restaurant.ratingAvg >= 4.0)
            assertTrue("Restaurant ${restaurant.restaurantId} costForTwo <= 0", restaurant.costForTwo > 0)
            assertTrue("Restaurant ${restaurant.restaurantId} locality blank", restaurant.locality.isNotBlank())
            assertNotEquals(
                "Restaurant ${restaurant.restaurantId} imageKey '${restaurant.imageKey}' fell back to placeholder",
                placeholder,
                FoodAssetRegistry.resolve(restaurant.imageKey)
            )
        }
    }

    @Test
    fun `every restaurant has 8 to 10 unique dishes with positive INR price and valid category and asset keys`() {
        val rawJson = locateSeedFile().readText(Charsets.UTF_8)
        val payload = json.decodeFromString(SeedCatalogPayload.serializer(), rawJson)

        val restaurantIds = payload.restaurants.map { it.restaurantId }.toSet()
        val categoryIds = payload.categories.map { it.categoryId }.toSet()
        val placeholder = FoodAssetRegistry.resolve("food_placeholder")

        assertTrue(
            "Expected 400..500 foodItems, got ${payload.foodItems.size}",
            payload.foodItems.size in 400..500
        )

        val groupedByRestaurant = payload.foodItems.groupBy { it.restaurantId }
        assertEquals(restaurantIds, groupedByRestaurant.keys)

        groupedByRestaurant.forEach { (restaurantId, dishes) ->
            assertTrue(
                "Restaurant $restaurantId has ${dishes.size} dishes (expected 8..10)",
                dishes.size in 8..10
            )
            val normalizedNames = dishes.map { it.name.trim().lowercase() }
            assertEquals(
                "Duplicate dish names detected for $restaurantId",
                normalizedNames.size,
                normalizedNames.toSet().size
            )
        }

        payload.foodItems.forEach { item ->
            assertTrue("FoodItem ${item.foodId} references unknown restaurant", item.restaurantId in restaurantIds)
            assertTrue("FoodItem ${item.foodId} references unknown category", item.categoryId in categoryIds)
            assertTrue("FoodItem ${item.foodId} price must be > 0", item.price > 0.0)
            assertNotEquals(
                "FoodItem ${item.foodId} imageKey '${item.imageKey}' fell back to placeholder",
                placeholder,
                FoodAssetRegistry.resolve(item.imageKey)
            )
        }
    }

    @Test
    fun `demo coupons include active offers plus expired and usage limit rejection fixtures`() {
        val rawJson = locateSeedFile().readText(Charsets.UTF_8)
        val payload = json.decodeFromString(SeedCatalogPayload.serializer(), rawJson)

        assertTrue("Expected at least 6 demo coupons", payload.coupons.size >= 6)

        val now = System.currentTimeMillis()
        val activeValid = payload.coupons.filter {
            it.status == FirestoreCollections.STATUS_ACTIVE &&
                it.expiryEpochMs > now &&
                it.usedCount < it.usageLimit
        }
        val expiredFixtures = payload.coupons.filter { it.expiryEpochMs <= now }
        val maxedFixtures = payload.coupons.filter { it.usedCount >= it.usageLimit }

        assertTrue("Expected at least 1 valid active coupon", activeValid.isNotEmpty())
        assertTrue("Expected at least 1 expired coupon test fixture", expiredFixtures.isNotEmpty())
        assertTrue("Expected at least 1 usage-limit-reached coupon test fixture", maxedFixtures.isNotEmpty())
    }
}
