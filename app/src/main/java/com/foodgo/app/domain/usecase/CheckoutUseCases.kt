package com.foodgo.app.domain.usecase

import com.foodgo.app.core.domain.CheckoutBreakdown
import com.foodgo.app.core.domain.CheckoutCalculator
import com.foodgo.app.core.domain.CouponValidationResult
import com.foodgo.app.core.domain.CurrencyFormatter
import com.foodgo.app.core.domain.LineItemInput
import com.foodgo.app.data.local.entity.CartItemEntity
import com.foodgo.app.data.local.entity.CouponEntity
import com.foodgo.app.data.local.entity.FoodItemEntity
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.domain.repository.toCouponSpec
import com.foodgo.app.domain.validation.ServiceabilityValidator
import javax.inject.Inject

data class CheckoutRevalidationReport(
    val isReadyToPlaceOrder: Boolean,
    val restaurant: RestaurantEntity?,
    val validatedLines: List<ValidatedCartLine>,
    val breakdown: CheckoutBreakdown,
    val priceChanges: List<String>,
    val blockingErrors: List<String>,
    val appliedCouponMessage: String?
)

data class ValidatedCartLine(
    val cartItem: CartItemEntity,
    val livePrice: Double,
    val isAvailable: Boolean
)

class RevalidateCheckoutUseCase @Inject constructor() {

    operator fun invoke(
        cartItems: List<CartItemEntity>,
        restaurantsById: Map<String, RestaurantEntity>,
        foodItemsById: Map<String, FoodItemEntity>,
        deliveryCity: String,
        deliveryPinCode: String,
        couponEntity: CouponEntity?,
        nowEpochMs: Long
    ): CheckoutRevalidationReport {
        if (cartItems.isEmpty()) {
            return CheckoutRevalidationReport(
                isReadyToPlaceOrder = false,
                restaurant = null,
                validatedLines = emptyList(),
                breakdown = CheckoutCalculator.calculate(emptyList(), null, nowEpochMs),
                priceChanges = emptyList(),
                blockingErrors = listOf("Your shopping cart is empty."),
                appliedCouponMessage = null
            )
        }

        val blockingErrors = mutableListOf<String>()
        val priceChanges = mutableListOf<String>()

        val restaurantIds = cartItems.map { it.restaurantId }.distinct()
        if (restaurantIds.size > 1) {
            blockingErrors += "Cart contains items from multiple restaurants. Orders must belong to a single restaurant."
        }

        val restaurant = restaurantsById[restaurantIds.first()]
        if (restaurant == null) {
            blockingErrors += "Selected restaurant could not be found in catalog."
        } else if (restaurant.status != FirestoreCollections.STATUS_ACTIVE) {
            blockingErrors += "${restaurant.name} is currently closed and not accepting orders."
        }

        if (!ServiceabilityValidator.isServiceable(deliveryCity, deliveryPinCode)) {
            blockingErrors += "Delivery address PIN $deliveryPinCode ($deliveryCity) is outside Siliguri delivery coverage (734001–734015)."
        }

        val validatedLines = cartItems.map { cartItem ->
            val liveFood = foodItemsById[cartItem.foodId]
            if (liveFood == null) {
                blockingErrors += "${cartItem.foodName} is no longer on the menu."
                ValidatedCartLine(cartItem, cartItem.priceSnapshot, isAvailable = false)
            } else {
                if (!liveFood.availability) {
                    blockingErrors += "${liveFood.name} is currently unavailable."
                }
                if (liveFood.price != cartItem.priceSnapshot) {
                    priceChanges += "${liveFood.name} price updated from ${CurrencyFormatter.format(cartItem.priceSnapshot)} to ${CurrencyFormatter.format(liveFood.price)}"
                }
                ValidatedCartLine(cartItem, liveFood.price, isAvailable = liveFood.availability)
            }
        }

        val lineInputs = validatedLines.map { line ->
            LineItemInput(
                foodId = line.cartItem.foodId,
                name = line.cartItem.foodName,
                unitPrice = line.livePrice,
                quantity = line.cartItem.quantity
            )
        }

        val couponSpec = couponEntity?.toCouponSpec()
        val breakdown = CheckoutCalculator.calculate(lineInputs, couponSpec, nowEpochMs)
        val couponMsg = when (val cRes = breakdown.couponValidationResult) {
            is CouponValidationResult.Valid -> if (cRes.freeDelivery) {
                "Coupon ${cRes.couponCode} applied (Free delivery)"
            } else {
                "Coupon ${cRes.couponCode} saved ${CurrencyFormatter.format(cRes.discountAmount)}"
            }
            is CouponValidationResult.Invalid -> cRes.message
            null -> null
        }

        return CheckoutRevalidationReport(
            isReadyToPlaceOrder = blockingErrors.isEmpty(),
            restaurant = restaurant,
            validatedLines = validatedLines,
            breakdown = breakdown,
            priceChanges = priceChanges,
            blockingErrors = blockingErrors,
            appliedCouponMessage = couponMsg
        )
    }
}
