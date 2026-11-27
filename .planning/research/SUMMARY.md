# Project Research Summary

**Project:** FoodGo – Customer-Facing Food Ordering Application
**Domain:** Android Kotlin/Jetpack Compose Customer Food Ordering App (Firebase Spark Plan, ₹0 Budget, 50 Zomato Restaurants)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Executive Summary

FoodGo v1.0 is a zero-cost, customer-facing Android food ordering app targeting India (`₹` INR, Veg/Non-Veg indicators, manual addresses), built with Kotlin, Jetpack Compose, Firebase Auth, Cloud Firestore (Spark Plan), Room Database, and compressed local drawable assets. Per user direction, v1 focuses exclusively on the **Customer app** (26 screens) populated with **50 direct Zomato restaurants** and their exact `menu.csv` / `food.csv` dishes from `ShaikhBorhanUddin/Zomato-Data-Analysis`.

Because the ₹0 Spark Plan forbids Cloud Functions and v1 omits Restaurant/Delivery/Admin apps, the architecture uses: (1) an idempotent 50-restaurant bundled seed pipeline (well within Spark's 20k/day writes), (2) strict `firestore.rules` isolating customer data and catalog integrity, (3) Room caching + `WhileSubscribed` listeners to minimize reads, and (4) a client-side Demo Order Lifecycle Simulator so the Customer APK demonstrates full 7-step Order Tracking, local notifications, and Delivered-only Reviews end-to-end on one device.

## Key Findings

### Recommended Stack
- **UI & Language:** Kotlin 2.2.x, Jetpack Compose BOM `2026.11.01`, Material 3, Navigation Compose `2.9.x`, KSP2.
- **Backend & Local DB:** Firebase Android BoM `35.2.0` (`firebase-auth`, `firebase-firestore` Spark Plan: 50k reads / 20k writes daily), Room `2.8.x` (local cart, restaurant/menu cache, recently viewed, preferences), Hilt `2.60.1`.
- **Zero-Cost Media & Alerts:** Bundled WebP drawables via `FoodAssetRegistry`, Android `NotificationManager` for local alerts on active Firestore listeners.

### Expected Features
- **Customer App (26 PRD Screens) + 50 Direct Zomato Restaurants:** Auth, Location/Saved Addresses, Home Discovery, Search, Filters (cuisine, cost, rating, Veg/Non-veg, availability), Restaurant Details, Food Menu, Food Details, Favorites, Room Cart, Offers & Coupons, Checkout revalidation, COD + Demo Payment, Order Confirmation, Live Tracking (via Demo Simulator), History, Details, Reviews (delivered only), In-App Notifications, Help & Support, Settings.
- **Explicit Exclusions:** Restaurant/Delivery/Admin apps, Google Maps/GPS, Cloud Functions/Blaze billing, real payment gateways, Firebase Storage.

### Architecture Approach
1. **Clean MVVM + Repository SSOT** (`features/auth`, `features/customer`, `core/domain`, `data/local`, `data/remote`).
2. **Idempotent 50-Restaurant Zomato Seed:** Bundled JSON extracted from `restaurant.csv` + `menu.csv` + `food.csv` seeded once into Firestore + cached in Room.
3. **Transactional checkout:** Revalidates live Firestore availability/prices and snapshots `OrderItems` (`foodName`, `priceSnapshot`) + `Payments` (`demoFlag = true`).

### Critical Pitfalls
1. **Spark Plan read burn** → Room caching, `limit()` pagination, and `WhileSubscribed(5000)` listeners.
2. **Insecure Firestore writes** → `firestore.rules` enforcing `customerId == auth.uid`, read-only catalog/coupons, immutable `role`, and `OrderStateMachine` checks.
3. **Stale cart / double-tap orders / `Payment Failed` confusion** → checkout revalidation, deterministic `orderId` + submit lock, and terminal `Payment Failed` handling.

## Implications for Roadmap (5 Vertical MVP Phases)

1. **Phase 1: Project Foundation, Firebase Setup & 50-Restaurant Zomato Catalog**
2. **Phase 2: Customer Authentication, Profile & Saved Addresses**
3. **Phase 3: Restaurant Discovery, Search, Menus & Favorites**
4. **Phase 4: Room Cart, Coupons, Checkout & Payments (COD + Demo)**
5. **Phase 5: Order Tracking, History, Reviews, Notifications & Security Hardening**

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | Verified against Android Jetpack & Firebase docs (BOMs, Room, Hilt, Spark quotas) |
| Features | HIGH | Grounded in FoodGo PRD §6.1 + Customer-only & 50-Zomato-restaurant scope |
| Architecture | HIGH | Proven patterns for Spark-Plan single-APK Firebase apps |
| Pitfalls | HIGH | Addresses exact Firestore Rules, Spark quota, and Room/Checkout sync risks |

---
*Research completed: 2026-11-27*
*Ready for roadmap: yes*
