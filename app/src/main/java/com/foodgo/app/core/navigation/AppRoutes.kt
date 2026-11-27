package com.foodgo.app.core.navigation

import androidx.navigation.NavController
import kotlinx.serialization.Serializable

enum class ProtectedDestination {
    PROFILE,
    EDIT_PROFILE,
    DELETE_ACCOUNT,
    SAVED_ADDRESSES,
    FAVORITES,
    CHECKOUT,
    ORDER_HISTORY,
    ORDER_TRACKING,
    COMPLAINTS;

    companion object {
        fun fromKey(key: String?): ProtectedDestination? =
            entries.firstOrNull { it.name == key }
    }
}

@Serializable data object SplashAuthGateRoute
@Serializable data class LocationSelectionRoute(val isOnboarding: Boolean = false)
@Serializable data class LoginRoute(val pendingDestination: String? = null)
@Serializable data class RegisterRoute(val pendingDestination: String? = null)
@Serializable data class ForgotPasswordRoute(val prefilledEmail: String? = null)
@Serializable data object MainShellRoute
@Serializable data object ProfileRoute
@Serializable data object EditProfileRoute
@Serializable data object DeleteAccountRoute
@Serializable data object SavedAddressesRoute
@Serializable data class AddressFormRoute(val addressId: String? = null)

@Serializable data class RestaurantListRoute(val initialCuisine: String? = null)
@Serializable data object SearchRoute
@Serializable data class RestaurantDetailsRoute(val restaurantId: String)
@Serializable data class FoodDetailsRoute(val restaurantId: String, val foodId: String)
@Serializable data object FavoritesRoute

@Serializable data object CartRoute
@Serializable data object OffersRoute
@Serializable data object CheckoutRoute
@Serializable data class DemoPaymentRoute(
    val orderId: String,
    val restaurantName: String,
    val totalAmount: Double
)
@Serializable data class OrderConfirmationRoute(
    val orderId: String,
    val paymentFailed: Boolean = false
)

@Serializable data class OrderTrackingRoute(val orderId: String)
@Serializable data object OrderHistoryRoute
@Serializable data class OrderDetailsRoute(val orderId: String)
@Serializable data class RestaurantReviewRoute(
    val orderId: String,
    val restaurantId: String,
    val restaurantName: String
)
@Serializable data object NotificationsRoute
@Serializable data object HelpSupportRoute
@Serializable data object SubmitComplaintRoute
@Serializable data object SettingsRoute

object ProtectedNavigator {
    fun resolveRouteForDestination(destination: ProtectedDestination?): Any {
        return when (destination) {
            ProtectedDestination.PROFILE -> ProfileRoute
            ProtectedDestination.EDIT_PROFILE -> EditProfileRoute
            ProtectedDestination.DELETE_ACCOUNT -> DeleteAccountRoute
            ProtectedDestination.SAVED_ADDRESSES -> SavedAddressesRoute
            ProtectedDestination.FAVORITES -> FavoritesRoute
            ProtectedDestination.CHECKOUT -> CheckoutRoute
            ProtectedDestination.ORDER_HISTORY -> OrderHistoryRoute
            ProtectedDestination.COMPLAINTS -> HelpSupportRoute
            ProtectedDestination.ORDER_TRACKING -> OrderHistoryRoute
            null -> MainShellRoute
        }
    }

    fun bannerMessageForPendingDestination(pendingKey: String?): String? {
        return when (ProtectedDestination.fromKey(pendingKey)) {
            ProtectedDestination.PROFILE,
            ProtectedDestination.EDIT_PROFILE,
            ProtectedDestination.DELETE_ACCOUNT -> "Sign in to open your FoodGo profile."
            ProtectedDestination.SAVED_ADDRESSES -> "Sign in to manage your saved delivery addresses."
            ProtectedDestination.FAVORITES -> "Sign in to save and view your favorite restaurants."
            ProtectedDestination.CHECKOUT -> "Sign in to complete your order at Checkout."
            ProtectedDestination.ORDER_HISTORY,
            ProtectedDestination.ORDER_TRACKING -> "Sign in to view your order history and tracking."
            ProtectedDestination.COMPLAINTS -> "Sign in to submit and track support requests."
            null -> null
        }
    }

    fun navigateProtected(
        navController: NavController,
        isAuthenticated: Boolean,
        destination: ProtectedDestination
    ) {
        if (isAuthenticated) {
            navController.navigate(resolveRouteForDestination(destination)) {
                launchSingleTop = true
            }
        } else {
            navController.navigate(LoginRoute(pendingDestination = destination.name)) {
                launchSingleTop = true
            }
        }
    }

    fun navigatePostAuth(
        navController: NavController,
        pendingDestinationKey: String?,
        hasConfirmedLocation: Boolean
    ) {
        val pending = ProtectedDestination.fromKey(pendingDestinationKey)
        val target: Any = when {
            pending != null -> resolveRouteForDestination(pending)
            !hasConfirmedLocation -> LocationSelectionRoute(isOnboarding = true)
            else -> MainShellRoute
        }
        navController.navigate(target) {
            popUpTo<LoginRoute> { inclusive = true }
            launchSingleTop = true
        }
    }

    fun navigateOnLogoutOrDelete(navController: NavController) {
        navController.navigate(LoginRoute(pendingDestination = null)) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }
}
