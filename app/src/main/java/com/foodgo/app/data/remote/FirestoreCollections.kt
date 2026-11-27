package com.foodgo.app.data.remote

/**
 * Single source of truth for Cloud Firestore collection names and core constants
 * across the FoodGo Customer application (15 PRD collections + AppMeta seed lock).
 */
object FirestoreCollections {
    // 15 PRD Collections
    const val USERS = "Users"
    const val ADDRESSES = "Addresses"
    const val RESTAURANTS = "Restaurants"
    const val CATEGORIES = "Categories"
    const val FOOD_ITEMS = "FoodItems"
    const val CARTS = "Carts"
    const val CART_ITEMS = "CartItems"
    const val ORDERS = "Orders"
    const val ORDER_ITEMS = "OrderItems"
    const val PAYMENTS = "Payments"
    const val DELIVERY_PARTNERS = "DeliveryPartners"
    const val DELIVERIES = "Deliveries"
    const val COUPONS = "Coupons"
    const val REVIEWS = "Reviews"
    const val NOTIFICATIONS = "Notifications"
    const val COMPLAINTS = "Complaints"

    // Write-once bootstrap lock collection
    const val APP_META = "AppMeta"
    const val DOC_CATALOG_SEEDED = "catalog_seeded"

    // Canonical role & status constants
    const val ROLE_CUSTOMER = "CUSTOMER"
    const val STATUS_ACTIVE = "ACTIVE"
    const val STATUS_INACTIVE = "INACTIVE"
}
