package com.foodgo.app.domain.usecase

import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.CouponEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RevalidateCheckoutUseCaseTest {

    private val useCase = RevalidateCheckoutUseCase()

    private val openRestaurant = RestaurantEntity(
        restaurantId = "r1",
        name = "Royal Biryani",
        description = "",
        address = "Sevoke Rd",
        locality = "Sevoke",
        city = "Siliguri",
        servicePinCodesCsv = "734001",
        cuisinesCsv = "Biryani",
        costForTwo = 450,
        ratingAvg = 4.5,
        ratingCount = "1K+",
        imageKey = "cat_biryani",
        status = FirestoreCollections.STATUS_ACTIVE,
        vegOnly = false,
        syncedAtEpochMs = 0L
    )

    private val dish = FoodItemEntity(
        foodId = "f1",
        restaurantId = "r1",
        categoryId = "c1",
        name = "Mutton Biryani",
        description = "",
        price = 320.0,
        imageKey = "cat_biryani",
        isVeg = false,
        availability = true
    )

    private val cartItem = CartItemEntity(
        foodId = "f1",
        restaurantId = "r1",
        restaurantName = "Royal Biryani",
        foodName = "Mutton Biryani",
        priceSnapshot = 300.0,
        quantity = 2,
        isVeg = false,
        imageKey = "cat_biryani",
        addedAtEpochMs = 1L,
        ownerKey = "u1"
    )

    @Test
    fun `revalidation flags live price changes and calculates totals with coupon`() {
        val coupon = CouponEntity(
            couponId = "cp1",
            code = "FLAT50",
            description = "Flat 50 off",
            discountType = "FLAT",
            discountValue = 50.0,
            minOrderAmount = 300.0,
            maxDiscount = 50.0,
            expiryEpochMs = 2_000_000L,
            usageLimit = 100,
            usedCount = 0,
            status = FirestoreCollections.STATUS_ACTIVE
        )

        val report = useCase(
            cartItems = listOf(cartItem),
            restaurantsById = mapOf("r1" to openRestaurant),
            foodItemsById = mapOf("f1" to dish),
            deliveryCity = "Siliguri",
            deliveryPinCode = "734001",
            couponEntity = coupon,
            nowEpochMs = 1_000_000L
        )

        assertTrue(report.isReadyToPlaceOrder)
        assertEquals(1, report.priceChanges.size)
        assertEquals(640.0, report.breakdown.subtotal, 0.01)
        assertEquals(50.0, report.breakdown.discount, 0.01)
    }

    @Test
    fun `revalidation blocks closed restaurant unavailable item and non serviceable PIN`() {
        val closed = openRestaurant.copy(status = FirestoreCollections.STATUS_INACTIVE)
        val unavailableDish = dish.copy(availability = false)

        val report = useCase(
            cartItems = listOf(cartItem),
            restaurantsById = mapOf("r1" to closed),
            foodItemsById = mapOf("f1" to unavailableDish),
            deliveryCity = "Kolkata",
            deliveryPinCode = "700001",
            couponEntity = null,
            nowEpochMs = 1_000_000L
        )

        assertFalse(report.isReadyToPlaceOrder)
        assertEquals(3, report.blockingErrors.size)
    }
}
