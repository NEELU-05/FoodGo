package com.foodgo.app.data.local

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RoomSchemaValidationTest {

    @Test
    fun `room v1 and v2 schema files exist with expected v2 migration columns and tables`() {
        val candidates = listOf(
            "schemas/com.foodgo.app.data.local.FoodGoDatabase",
            "app/schemas/com.foodgo.app.data.local.FoodGoDatabase"
        )
        val schemaDir = candidates.map { File(it) }.firstOrNull { it.exists() }
            ?: error("Could not locate Room schemas folder from ${File(".").absolutePath}")

        val v1 = File(schemaDir, "1.json")
        val v2 = File(schemaDir, "2.json")
        assertTrue("Expected Room v1 schema at ${v1.path}", v1.exists())
        assertTrue("Expected Room v2 schema at ${v2.path}", v2.exists())

        val v2Json = v2.readText()
        assertTrue(v2Json.contains("hasConfirmedLocation"))
        assertTrue(v2Json.contains("activeAddressId"))
        assertTrue(v2Json.contains("themeMode"))
        assertTrue(v2Json.contains("ownerKey"))
        assertTrue(v2Json.contains("saved_addresses"))
        assertTrue(v2Json.contains("orders"))
        assertTrue(v2Json.contains("order_item_snapshots"))
        assertTrue(v2Json.contains("notifications"))
        assertTrue(v2Json.contains("favorite_foods"))
    }
}
