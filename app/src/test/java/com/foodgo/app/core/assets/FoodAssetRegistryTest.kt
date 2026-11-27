package com.foodgo.app.core.assets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodAssetRegistryTest {

    @Test
    fun `all registered asset keys resolve to non-zero drawable ids`() {
        val keys = FoodAssetRegistry.allKeys()
        assertTrue("Expected at least 30 registered asset keys", keys.size >= 30)

        keys.forEach { key ->
            val resId = FoodAssetRegistry.resolve(key)
            assertNotEquals("Expected non-zero drawable id for key '$key'", 0, resId)
        }
    }

    @Test
    fun `cuisine lookup is case-insensitive and trims whitespace`() {
        val placeholder = FoodAssetRegistry.resolve("food_placeholder")

        val biryani = FoodAssetRegistry.resolve(" Biryani ")
        val northIndian = FoodAssetRegistry.resolve("NORTH INDIAN")
        val tibetan = FoodAssetRegistry.resolve("Tibetan")

        assertEquals(FoodAssetRegistry.resolve("cat_biryani"), biryani)
        assertEquals(FoodAssetRegistry.resolve("cat_north_indian"), northIndian)
        assertEquals(FoodAssetRegistry.resolve("cat_momos"), tibetan)

        assertNotEquals(placeholder, biryani)
        assertNotEquals(placeholder, northIndian)
        assertNotEquals(placeholder, tibetan)
    }

    @Test
    fun `null blank and unknown keys fall back cleanly to food_placeholder`() {
        val placeholder = FoodAssetRegistry.resolve("food_placeholder")
        assertNotEquals(0, placeholder)

        assertEquals(placeholder, FoodAssetRegistry.resolve(null))
        assertEquals(placeholder, FoodAssetRegistry.resolve(""))
        assertEquals(placeholder, FoodAssetRegistry.resolve("   "))
        assertEquals(placeholder, FoodAssetRegistry.resolve("Alien Fusion"))
    }
}
