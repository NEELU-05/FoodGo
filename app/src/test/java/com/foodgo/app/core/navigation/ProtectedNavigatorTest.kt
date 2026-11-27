package com.foodgo.app.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectedNavigatorTest {

    @Test
    fun `protected destinations resolve cleanly from serialization keys`() {
        assertEquals(ProfileRoute, ProtectedNavigator.resolveRouteForDestination(ProtectedDestination.PROFILE))
        assertEquals(SavedAddressesRoute, ProtectedNavigator.resolveRouteForDestination(ProtectedDestination.SAVED_ADDRESSES))
        assertEquals(FavoritesRoute, ProtectedNavigator.resolveRouteForDestination(ProtectedDestination.FAVORITES))
        assertEquals(CheckoutRoute, ProtectedNavigator.resolveRouteForDestination(ProtectedDestination.CHECKOUT))
        assertEquals(OrderHistoryRoute, ProtectedNavigator.resolveRouteForDestination(ProtectedDestination.ORDER_HISTORY))
        assertEquals(MainShellRoute, ProtectedNavigator.resolveRouteForDestination(null))
    }

    @Test
    fun `pending destination banner explains redirect context when present`() {
        assertNull(ProtectedNavigator.bannerMessageForPendingDestination(null))
        val msg = ProtectedNavigator.bannerMessageForPendingDestination(ProtectedDestination.CHECKOUT.name)
        assertNotNull(msg)
        assertTrue(msg!!.contains("Checkout"))
    }
}
