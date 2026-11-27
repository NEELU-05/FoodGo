package com.foodgo.app.features.foundation

import com.foodgo.app.data.local.entity.UserPrefsEntity
import com.foodgo.app.data.remote.FirestoreCollections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoundationSmokeTest {

    @Test
    fun `user prefs defaults point to Siliguri 734001`() {
        val defaults = UserPrefsEntity()
        assertEquals(1, defaults.id)
        assertEquals("Siliguri", defaults.activeCity)
        assertEquals("734001", defaults.activePinCode)
        assertFalse(defaults.vegOnlyFilter)
        assertTrue(defaults.notificationsEnabled)
    }

    @Test
    fun `siliguri pin code list covers 734001 through 734015`() {
        val pins = FoundationUiState.SILIGURI_PIN_CODES
        assertEquals(15, pins.size)
        assertEquals("734001", pins.first())
        assertEquals("734015", pins.last())
    }

    @Test
    fun `firestore collections declare all 15 PRD collections plus AppMeta lock`() {
        val collections = setOf(
            FirestoreCollections.USERS,
            FirestoreCollections.ADDRESSES,
            FirestoreCollections.RESTAURANTS,
            FirestoreCollections.CATEGORIES,
            FirestoreCollections.FOOD_ITEMS,
            FirestoreCollections.CARTS,
            FirestoreCollections.CART_ITEMS,
            FirestoreCollections.ORDERS,
            FirestoreCollections.ORDER_ITEMS,
            FirestoreCollections.PAYMENTS,
            FirestoreCollections.DELIVERY_PARTNERS,
            FirestoreCollections.DELIVERIES,
            FirestoreCollections.COUPONS,
            FirestoreCollections.REVIEWS,
            FirestoreCollections.NOTIFICATIONS,
            FirestoreCollections.COMPLAINTS,
            FirestoreCollections.APP_META
        )
        assertEquals(17, collections.size)
        assertEquals("catalog_seeded", FirestoreCollections.DOC_CATALOG_SEEDED)
        assertEquals("CUSTOMER", FirestoreCollections.ROLE_CUSTOMER)
        assertEquals("ACTIVE", FirestoreCollections.STATUS_ACTIVE)
        assertEquals("INACTIVE", FirestoreCollections.STATUS_INACTIVE)
    }
}
