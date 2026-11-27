package com.foodgo.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.foodgo.app.features.auth.ForgotPasswordScreen
import com.foodgo.app.features.auth.LoginScreen
import com.foodgo.app.features.auth.RegisterScreen
import com.foodgo.app.features.auth.SplashScreen
import com.foodgo.app.features.cart.CartScreen
import com.foodgo.app.features.checkout.CheckoutScreen
import com.foodgo.app.features.checkout.DemoPaymentScreen
import com.foodgo.app.features.favorites.FavoritesScreen
import com.foodgo.app.features.food.FoodDetailsScreen
import com.foodgo.app.features.home.HomeScreen
import com.foodgo.app.features.location.AddressFormScreen
import com.foodgo.app.features.location.AddressListScreen
import com.foodgo.app.features.location.LocationSelectionScreen
import com.foodgo.app.features.notifications.NotificationsScreen
import com.foodgo.app.features.offers.OffersScreen
import com.foodgo.app.features.orders.OrderConfirmationScreen
import com.foodgo.app.features.orders.OrderDetailsScreen
import com.foodgo.app.features.orders.OrderHistoryScreen
import com.foodgo.app.features.profile.DeleteAccountScreen
import com.foodgo.app.features.profile.EditProfileScreen
import com.foodgo.app.features.profile.ProfileScreen
import com.foodgo.app.features.restaurant.RestaurantDetailsScreen
import com.foodgo.app.features.restaurant.RestaurantListScreen
import com.foodgo.app.features.reviews.RestaurantReviewScreen
import com.foodgo.app.features.search.SearchScreen
import com.foodgo.app.features.settings.SettingsScreen
import com.foodgo.app.features.support.HelpSupportScreen
import com.foodgo.app.features.support.SubmitComplaintScreen
import com.foodgo.app.features.tracking.OrderTrackingScreen

@Composable
fun FoodGoNavHost(
    isAuthenticated: Boolean,
    initialOrderId: String? = null,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    LaunchedEffect(initialOrderId, isAuthenticated) {
        if (!initialOrderId.isNullOrBlank() && isAuthenticated) {
            navController.navigate(OrderTrackingRoute(initialOrderId)) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = SplashAuthGateRoute,
        modifier = modifier
    ) {
        composable<SplashAuthGateRoute> {
            SplashScreen(
                onNavigateLocationOnboarding = {
                    navController.navigate(LocationSelectionRoute(isOnboarding = true)) {
                        popUpTo<SplashAuthGateRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateMainShell = {
                    navController.navigate(MainShellRoute) {
                        popUpTo<SplashAuthGateRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<LocationSelectionRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<LocationSelectionRoute>()
            LocationSelectionScreen(
                isOnboarding = args.isOnboarding,
                onNavigateBack = { navController.popBackStack() },
                onConfirmed = {
                    if (args.isOnboarding) {
                        navController.navigate(MainShellRoute) {
                            popUpTo<LocationSelectionRoute> { inclusive = true }
                            launchSingleTop = true
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
                onManageSavedAddresses = {
                    ProtectedNavigator.navigateProtected(
                        navController = navController,
                        isAuthenticated = isAuthenticated,
                        destination = ProtectedDestination.SAVED_ADDRESSES
                    )
                }
            )
        }

        composable<LoginRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<LoginRoute>()
            LoginScreen(
                pendingDestinationKey = args.pendingDestination,
                onAuthSuccess = { hasConfirmedLocation ->
                    ProtectedNavigator.navigatePostAuth(
                        navController = navController,
                        pendingDestinationKey = args.pendingDestination,
                        hasConfirmedLocation = hasConfirmedLocation
                    )
                },
                onContinueAsGuest = {
                    navController.navigate(MainShellRoute) {
                        popUpTo<LoginRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateRegister = { pending ->
                    navController.navigate(RegisterRoute(pendingDestination = pending)) {
                        launchSingleTop = true
                    }
                },
                onNavigateForgotPassword = { prefilledEmail ->
                    navController.navigate(ForgotPasswordRoute(prefilledEmail = prefilledEmail.ifBlank { null })) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<RegisterRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<RegisterRoute>()
            RegisterScreen(
                pendingDestinationKey = args.pendingDestination,
                onNavigateBack = { navController.popBackStack() },
                onRegisterSuccess = { hasConfirmedLocation ->
                    ProtectedNavigator.navigatePostAuth(
                        navController = navController,
                        pendingDestinationKey = args.pendingDestination,
                        hasConfirmedLocation = hasConfirmedLocation
                    )
                },
                onNavigateSignIn = { navController.popBackStack() }
            )
        }

        composable<ForgotPasswordRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<ForgotPasswordRoute>()
            ForgotPasswordScreen(
                prefilledEmail = args.prefilledEmail,
                onNavigateBack = { navController.popBackStack() },
                onReturnToSignIn = { navController.popBackStack() }
            )
        }

        composable<MainShellRoute> {
            HomeScreen(
                onOpenLocation = {
                    navController.navigate(LocationSelectionRoute(isOnboarding = false)) {
                        launchSingleTop = true
                    }
                },
                onOpenSearch = {
                    navController.navigate(SearchRoute) { launchSingleTop = true }
                },
                onOpenRestaurantList = { cuisine ->
                    navController.navigate(RestaurantListRoute(initialCuisine = cuisine)) {
                        launchSingleTop = true
                    }
                },
                onOpenRestaurantDetails = { restaurantId ->
                    navController.navigate(RestaurantDetailsRoute(restaurantId)) {
                        launchSingleTop = true
                    }
                },
                onOpenFoodDetails = { restaurantId, foodId ->
                    navController.navigate(FoodDetailsRoute(restaurantId, foodId)) {
                        launchSingleTop = true
                    }
                },
                onOpenOffers = {
                    navController.navigate(OffersRoute) { launchSingleTop = true }
                },
                onOpenCart = {
                    navController.navigate(CartRoute) { launchSingleTop = true }
                },
                onOpenNotifications = {
                    if (isAuthenticated) {
                        navController.navigate(NotificationsRoute) { launchSingleTop = true }
                    } else {
                        navController.navigate(LoginRoute(pendingDestination = null)) {
                            launchSingleTop = true
                        }
                    }
                },
                onProtectedNavigate = { dest ->
                    ProtectedNavigator.navigateProtected(
                        navController = navController,
                        isAuthenticated = isAuthenticated,
                        destination = dest
                    )
                }
            )
        }

        composable<ProfileRoute> {
            ProfileScreen(
                onNavigateBack = { navController.popBackStack() },
                onEditProfile = { navController.navigate(EditProfileRoute) { launchSingleTop = true } },
                onSavedAddresses = { navController.navigate(SavedAddressesRoute) { launchSingleTop = true } },
                onOrderHistory = { navController.navigate(OrderHistoryRoute) { launchSingleTop = true } },
                onHelpSupport = { navController.navigate(HelpSupportRoute) { launchSingleTop = true } },
                onSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                onDeleteAccount = { navController.navigate(DeleteAccountRoute) { launchSingleTop = true } },
                onLoggedOut = { ProtectedNavigator.navigateOnLogoutOrDelete(navController) }
            )
        }

        composable<EditProfileRoute> {
            EditProfileScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable<DeleteAccountRoute> {
            DeleteAccountScreen(
                onNavigateBack = { navController.popBackStack() },
                onAccountDeleted = { ProtectedNavigator.navigateOnLogoutOrDelete(navController) }
            )
        }

        composable<SavedAddressesRoute> {
            AddressListScreen(
                onNavigateBack = { navController.popBackStack() },
                onAddAddress = { navController.navigate(AddressFormRoute(addressId = null)) { launchSingleTop = true } },
                onEditAddress = { addressId ->
                    navController.navigate(AddressFormRoute(addressId = addressId)) { launchSingleTop = true }
                }
            )
        }

        composable<AddressFormRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<AddressFormRoute>()
            AddressFormScreen(
                addressId = args.addressId,
                onNavigateBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable<RestaurantListRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<RestaurantListRoute>()
            RestaurantListScreen(
                initialCuisine = args.initialCuisine,
                isAuthenticated = isAuthenticated,
                onNavigateBack = { navController.popBackStack() },
                onOpenRestaurantDetails = { id ->
                    navController.navigate(RestaurantDetailsRoute(id)) { launchSingleTop = true }
                },
                onRequireAuth = { dest ->
                    ProtectedNavigator.navigateProtected(navController, isAuthenticated, dest)
                }
            )
        }

        composable<SearchRoute> {
            SearchScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenRestaurantDetails = { id ->
                    navController.navigate(RestaurantDetailsRoute(id)) { launchSingleTop = true }
                },
                onOpenFoodDetails = { restaurantId, foodId ->
                    navController.navigate(FoodDetailsRoute(restaurantId, foodId)) { launchSingleTop = true }
                }
            )
        }

        composable<RestaurantDetailsRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<RestaurantDetailsRoute>()
            RestaurantDetailsScreen(
                restaurantId = args.restaurantId,
                isAuthenticated = isAuthenticated,
                onNavigateBack = { navController.popBackStack() },
                onOpenFoodDetails = { restaurantId, foodId ->
                    navController.navigate(FoodDetailsRoute(restaurantId, foodId)) { launchSingleTop = true }
                },
                onOpenCart = { navController.navigate(CartRoute) { launchSingleTop = true } },
                onRequireAuth = { dest ->
                    ProtectedNavigator.navigateProtected(navController, isAuthenticated, dest)
                }
            )
        }

        composable<FoodDetailsRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<FoodDetailsRoute>()
            FoodDetailsScreen(
                restaurantId = args.restaurantId,
                foodId = args.foodId,
                isAuthenticated = isAuthenticated,
                onNavigateBack = { navController.popBackStack() },
                onOpenCart = { navController.navigate(CartRoute) { launchSingleTop = true } },
                onRequireAuth = { dest ->
                    ProtectedNavigator.navigateProtected(navController, isAuthenticated, dest)
                }
            )
        }

        composable<FavoritesRoute> {
            FavoritesScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenRestaurantDetails = { id ->
                    navController.navigate(RestaurantDetailsRoute(id)) { launchSingleTop = true }
                },
                onOpenFoodDetails = { restaurantId, foodId ->
                    navController.navigate(FoodDetailsRoute(restaurantId, foodId)) { launchSingleTop = true }
                },
                onBrowseRestaurants = {
                    navController.navigate(RestaurantListRoute()) { launchSingleTop = true }
                }
            )
        }

        composable<CartRoute> {
            CartScreen(
                onNavigateBack = { navController.popBackStack() },
                onBrowseRestaurants = {
                    navController.navigate(RestaurantListRoute()) { launchSingleTop = true }
                },
                onOpenOffers = {
                    navController.navigate(OffersRoute) { launchSingleTop = true }
                },
                onProceedToCheckout = {
                    ProtectedNavigator.navigateProtected(
                        navController = navController,
                        isAuthenticated = isAuthenticated,
                        destination = ProtectedDestination.CHECKOUT
                    )
                }
            )
        }

        composable<OffersRoute> {
            OffersScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable<CheckoutRoute> {
            CheckoutScreen(
                onNavigateBack = { navController.popBackStack() },
                onChangeAddress = {
                    navController.navigate(SavedAddressesRoute) { launchSingleTop = true }
                },
                onOpenDemoPayment = { orderId, restaurantName, totalAmount ->
                    navController.navigate(
                        DemoPaymentRoute(
                            orderId = orderId,
                            restaurantName = restaurantName,
                            totalAmount = totalAmount
                        )
                    ) {
                        launchSingleTop = true
                    }
                },
                onOpenOrderConfirmation = { orderId, paymentFailed ->
                    navController.navigate(
                        OrderConfirmationRoute(orderId = orderId, paymentFailed = paymentFailed)
                    ) {
                        popUpTo<MainShellRoute> { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<DemoPaymentRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<DemoPaymentRoute>()
            DemoPaymentScreen(
                restaurantName = args.restaurantName,
                totalAmount = args.totalAmount,
                onNavigateBack = { navController.popBackStack() },
                onOrderConfirmation = { orderId, paymentFailed ->
                    navController.navigate(
                        OrderConfirmationRoute(orderId = orderId, paymentFailed = paymentFailed)
                    ) {
                        popUpTo<MainShellRoute> { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<OrderConfirmationRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<OrderConfirmationRoute>()
            OrderConfirmationScreen(
                orderId = args.orderId,
                paymentFailed = args.paymentFailed,
                onTrackOrder = { id ->
                    navController.navigate(OrderTrackingRoute(id)) { launchSingleTop = true }
                },
                onRetryCheckout = {
                    navController.navigate(CartRoute) {
                        popUpTo<MainShellRoute> { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onContinueShopping = {
                    navController.navigate(MainShellRoute) {
                        popUpTo<MainShellRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<OrderTrackingRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<OrderTrackingRoute>()
            OrderTrackingScreen(
                orderId = args.orderId,
                onNavigateBack = { navController.popBackStack() },
                onOpenOrderDetails = { id ->
                    navController.navigate(OrderDetailsRoute(id)) { launchSingleTop = true }
                },
                onWriteReview = { oid, rid, rName ->
                    navController.navigate(RestaurantReviewRoute(oid, rid, rName)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<OrderHistoryRoute> {
            OrderHistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenOrderDetails = { id ->
                    navController.navigate(OrderDetailsRoute(id)) { launchSingleTop = true }
                },
                onTrackOrder = { id ->
                    navController.navigate(OrderTrackingRoute(id)) { launchSingleTop = true }
                }
            )
        }

        composable<OrderDetailsRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<OrderDetailsRoute>()
            OrderDetailsScreen(
                orderId = args.orderId,
                onNavigateBack = { navController.popBackStack() },
                onTrackOrder = { id ->
                    navController.navigate(OrderTrackingRoute(id)) { launchSingleTop = true }
                },
                onWriteReview = { oid, rid, rName ->
                    navController.navigate(RestaurantReviewRoute(oid, rid, rName)) {
                        launchSingleTop = true
                    }
                },
                onNeedHelp = {
                    navController.navigate(SubmitComplaintRoute) { launchSingleTop = true }
                }
            )
        }

        composable<RestaurantReviewRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<RestaurantReviewRoute>()
            RestaurantReviewScreen(
                orderId = args.orderId,
                restaurantId = args.restaurantId,
                restaurantName = args.restaurantName,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<NotificationsRoute> {
            NotificationsScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenOrderTracking = { orderId ->
                    navController.navigate(OrderTrackingRoute(orderId)) { launchSingleTop = true }
                }
            )
        }

        composable<HelpSupportRoute> {
            HelpSupportScreen(
                onNavigateBack = { navController.popBackStack() },
                onRaiseComplaint = {
                    navController.navigate(SubmitComplaintRoute) { launchSingleTop = true }
                }
            )
        }

        composable<SubmitComplaintRoute> {
            SubmitComplaintScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable<SettingsRoute> {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenLocation = {
                    navController.navigate(LocationSelectionRoute(isOnboarding = false)) {
                        launchSingleTop = true
                    }
                },
                onOpenSavedAddresses = {
                    ProtectedNavigator.navigateProtected(
                        navController = navController,
                        isAuthenticated = isAuthenticated,
                        destination = ProtectedDestination.SAVED_ADDRESSES
                    )
                },
                onOpenOrderHistory = {
                    ProtectedNavigator.navigateProtected(
                        navController = navController,
                        isAuthenticated = isAuthenticated,
                        destination = ProtectedDestination.ORDER_HISTORY
                    )
                },
                onOpenDeleteAccount = {
                    ProtectedNavigator.navigateProtected(
                        navController = navController,
                        isAuthenticated = isAuthenticated,
                        destination = ProtectedDestination.DELETE_ACCOUNT
                    )
                },
                onSignIn = {
                    navController.navigate(LoginRoute(pendingDestination = null)) {
                        launchSingleTop = true
                    }
                },
                onLoggedOut = { ProtectedNavigator.navigateOnLogoutOrDelete(navController) }
            )
        }
    }
}
