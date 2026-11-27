# Project Research Summary

**Project:** FoodGo – Multi-Restaurant Food Ordering Application
**Domain:** Android Kotlin/Jetpack Compose 4-Role Food Ordering App (Firebase Spark Plan, ₹0 Budget)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Executive Summary

FoodGo is an academic, zero-cost, multi-restaurant Android food ordering platform targeting India (`₹` INR, Veg/Non-Veg markers, manual pin-code/address serviceability). All four roles—Customer, Restaurant Owner, Delivery Partner, and Administrator—live inside one Kotlin + Jetpack Compose APK backed by Firebase Authentication, Cloud Firestore (Spark Plan), Room Database, and compressed local drawable assets.

Because the ₹0 Spark Plan forbids Cloud Functions, Cloud Storage, paid Maps APIs, and live payment gateways, the architecture relies on three key patterns: (1) strict `firestore.rules` + pure Kotlin domain state machines/validators replacing server triggers, (2) a secondary `FirebaseApp` Auth instance so Admins can provision Restaurant/Delivery accounts without logging themselves out, and (3) Room caching + bounded `WhileSubscribed` Firestore listeners to keep reads far below Spark Plan's 50,000/day ceiling.

## Key Findings

### Recommended Stack
- **UI & Language:** Kotlin 2.2.x, Jetpack Compose BOM `2026.11.01`, Material 3, Navigation Compose `2.9.x`, KSP2.
- **Backend & Local DB:** Firebase Android BoM `35.2.0` (`firebase-auth`, `firebase-firestore` Spark Plan), Room `2.8.x` (local cart, restaurant cache, recently viewed, preferences), Hilt `2.60.1`.
- **Zero-Cost Media & Alerts:** Bundled WebP drawables via `FoodAssetRegistry`, Android `NotificationManager` for local alerts on active Firestore listeners.

### Expected Features
- **All 4 roles + 57 PRD screens in v1:** Full Customer discovery/cart/checkout/tracking/reviews/coupons/notifications/support, Restaurant menu CRUD & order prep, Delivery Partner pickup/delivery workflow, and Admin approvals, manual driver assignment, coupons, complaints, reports, and a one-tap Demo Catalog Seeder.
- **Explicit Exclusions:** No Google Maps/GPS, no Cloud Functions/Blaze billing, no real payment gateways, no Firebase Storage.

### Architecture Approach
1. **Clean MVVM + Repository SSOT** (`features/<role>` -> `ViewModel` -> `core/domain` validators -> `Repository` -> Room + Firestore).
2. **Role-partitioned navigation** via reactive `AuthGate` clearing backstacks on logout/role switch.
3. **Transactional checkout** revalidating live Firestore availability/prices and snapshotting `OrderItems` (`foodName`, `priceSnapshot`) + `Payments` (`demoFlag = true`).

### Critical Pitfalls
1. **Admin session loss** during partner creation → use secondary `FirebaseApp` Auth instance.
2. **Insecure Firestore writes without Cloud Functions** → lock `firestore.rules` on role, ownership, immutable fields, and valid status transitions.
3. **Spark Plan read burn** → Room caching, `limit()` pagination, and `WhileSubscribed(5000)` listeners.
4. **Stale cart / double-tap orders / `Payment Failed` kitchen leaks** → checkout revalidation, deterministic `orderId` + submit lock, and filtering `Payment Failed` from kitchen queues.

## Implications for Roadmap (Vertical MVP Structure)

1. **Phase 1: Project Foundation, Firebase Setup & Core Domain** — Android Gradle/Compose/Hilt/Room scaffold, Firebase project + `google-services.json` setup, initial `firestore.rules`, `FoodAssetRegistry` with compressed local drawables, and pure-Kotlin `OrderStateMachine` / `CheckoutCalculator` / `CouponValidator`.
2. **Phase 2: Authentication, Role-Based Navigation & Admin Provisioning** — Splash, Login, Customer Registration, Forgot Password, Profile/Account Deletion, reactive `AuthGate` + 4 role shell dashboards, and secondary-`FirebaseApp` Admin account creation/approval.
3. **Phase 3: Restaurant Catalog, Discovery, Search & Menu Management** — Admin Demo Catalog Seeder (Indian restaurants, categories, dishes, coupons), Restaurant Profile/Category/Menu CRUD + Availability toggles, and Customer Home Dashboard, Search, Filters, Restaurant Details, Food Menu, Food Details & Favorites.
4. **Phase 4: Cart, Addresses, Coupons & Checkout (COD + Demo Payment)** — Room-backed single-restaurant Cart with conflict dialog, Saved Addresses + service-area validation, Offers & Coupons application, Checkout price/availability revalidation, COD (`Pending`) and Demo Payment (`Demo Paid` / `Demo Failed`).
5. **Phase 5: Multi-Role Order Lifecycle, Delivery & Live Tracking** — Restaurant Incoming Orders (Accept/Reject/Preparing/Ready), Admin Platform Orders & Manual Delivery Partner Assignment, Delivery Partner Queue & Pickup/Delivered flow, Customer Order Tracking & Order History/Details.
6. **Phase 6: Reviews, Notifications, Admin Reports & Security Hardening** — Reviews & Ratings (delivered orders only), In-App + Android `NotificationManager` alerts, Help & Support complaints + Admin moderation, Admin Reports, full `firestore.rules` verification, Spark quota audit, and release APK verification.

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | Verified against Android Jetpack & Firebase docs (BOMs, Room, Hilt, Spark quotas) |
| Features | HIGH | Directly grounded in FoodGo PRD v1.0 & user scoping answers |
| Architecture | HIGH | Proven patterns for Spark-Plan single-APK multi-role Firebase apps |
| Pitfalls | HIGH | Addresses exact Firebase Client Auth & Firestore Rules failure modes |

---
*Research completed: 2026-11-27*
*Ready for roadmap: yes*
