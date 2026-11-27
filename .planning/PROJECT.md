# FoodGo

## What This Is

FoodGo is a zero-cost, multi-restaurant food ordering Android application built for the Indian market using Kotlin and Jetpack Compose on the Firebase Spark Plan. It connects four user roles—Customers, Restaurant Owners, Delivery Partners, and Administrators—within a single role-routed Android app backed by Firebase Authentication, Cloud Firestore, Room Database, and bundled local image assets.

## Core Value

A customer can reliably discover restaurants, manage a validated INR cart, place Cash on Delivery or Demo Payment orders, and watch real-time status progression from Restaurant acceptance through Delivery Partner handoff to completion—all within ₹0 Firebase Spark Plan limits.

## Requirements

### Validated

(None yet — ship to validate)

### Active

- [ ] Role-based authentication (email/password login, customer public registration, password reset, logout, profile updates, account deletion) with controlled Admin provisioning for Restaurant Owner, Delivery Partner, and Admin roles
- [ ] Customer location management (manual delivery address entry, saved multiple addresses, preferred address selection, and restaurant service-area validation without GPS/Maps)
- [ ] Restaurant discovery & search (popular, new, available, recommended restaurants; categories; featured items; filters for cuisine, price range, rating, veg/non-veg, availability; search by restaurant, food, or cuisine)
- [ ] Customer restaurant details, categorized food menus, food details, and Favorites (saved restaurants)
- [ ] Single-restaurant Room-backed cart management with add/remove/quantity controls, INR subtotal, delivery fee, applicable taxes, coupon validation/discount, and checkout price/availability revalidation
- [ ] Checkout and dual payment flow: Cash on Delivery (COD, status `Pending`) and clearly labeled Demo Payment (simulated success `Demo Paid` / failure `Demo Failed` with zero real transactions)
- [ ] End-to-end order lifecycle with unique IDs, immutable `OrderItems` price/name snapshots, strict state-machine transition validation (`Order Placed → Restaurant Accepted → Preparing → Ready for Pickup → Picked Up → Out for Delivery → Delivered`, plus `Rejected`, `Cancelled`, `Payment Failed`), live Order Tracking, Order History, and Order Details
- [ ] Restaurant Owner dashboard & operations (profile/service-area management, category management, menu item CRUD with predefined local asset selection, availability toggles, incoming order accept/reject and preparation status updates, order history, settings)
- [ ] Delivery Partner dashboard & operations (assigned deliveries list, pickup/customer address details, pickup confirmation, delivery completion confirmation, delivery history, profile, settings)
- [ ] Administrator dashboard & operations (customer/restaurant/delivery account management, restaurant approval/deactivation, secondary-FirebaseAuth or controlled account provisioning, manual delivery partner assignment, platform order monitoring, coupon CRUD, review/complaint moderation, basic platform reports, and one-tap Demo Catalog Seeder)
- [ ] Should-Have customer & engagement features in v1: Offers & Coupons, Reviews & Ratings (restricted to eligible delivered orders), In-App Notifications + local Android Notification Manager alerts (via Firestore listeners while connected), Help & Support (complaint submission), and Settings
- [ ] Offline-resilient Room caching (local cart, cached restaurants, recently viewed items, preferences, temporary order data) synchronized with Firestore as source of truth
- [ ] Firestore Security Rules enforcing strict role-based access control, ownership isolation, immutable role fields, and price/status validation

### Out of Scope

- Paid Google Cloud / Firebase Blaze integrations (Cloud Functions, Cloud Storage, server-triggered FCM pushes) — excluded to guarantee ₹0 Firebase Spark Plan compliance
- Google Maps API, live GPS tracking, and background location services — manual address + service-area matching used in v1
- Real payment gateways (Razorpay, UPI, card storage) — simulated Demo Payment + COD only in v1
- Automated delivery partner assignment algorithms — manual assignment by Administrator in v1
- Multi-restaurant split carts, scheduled/group ordering, AI recommendations, loyalty points, multi-language UI, and chatbot — deferred to v2+

## Context

- **Academic context**: Version 1.0 academic project targeting India (`₹` INR currency, Vegetarian / Non-Vegetarian classification, pin codes & landmarks) with strict ₹0 expenditure.
- **Image strategy**: Food and restaurant images are bundled inside the Android app as compressed, consistently sized local drawable assets referenced by reusable keys—eliminating Firebase Cloud Storage usage.
- **Role provisioning without Cloud Functions**: The initial Administrator account is provisioned via Firebase Console/seed setup; inside the Admin Dashboard, the Admin creates/approves Restaurant Owner and Delivery Partner accounts (using a secondary `FirebaseApp` Auth instance or controlled approval workflow) without signing out the active Admin session.
- **Demo readiness**: Includes an Admin-triggered demo data seeder (sample Indian restaurants, menu categories, dishes mapped to local drawable assets, and sample coupons) so academic evaluators can immediately test the full 4-role workflow.
- **Workspace state**: Greenfield repository (`PTA`) starting fresh with no existing Android project files yet; `.planning/config.json` already configured.

## Constraints

- **Budget**: ₹0 total expenditure — Firebase Spark Plan only; no paid APIs, cloud functions, maps, or payment gateways
- **Tech Stack**: Kotlin, Jetpack Compose, Android Studio, Firebase Authentication, Cloud Firestore, Room Database, Android Notification Manager, local drawable assets
- **Security**: Role-based Firestore Security Rules preventing cross-role leaks, client-side role self-escalation, menu tampering by customers, or unassigned delivery access; no payment card details or server secrets in APK
- **Data Integrity**: `OrderItems` must snapshot food name and price at purchase time; checkout must revalidate item availability and prices before order creation; invalid order status transitions must be blocked; cancelled/rejected orders must remain in history
- **Quota & Performance**: Minimize Firestore reads via Room caching, pagination, and scoped listeners to stay well within Firebase Spark free tier limits

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Single Android app with 4 role-routed dashboards | Matches PRD §5 & §1.1; keeps deployment and academic demonstration unified in one APK | — Pending |
| Include Should-Have features (Coupons, Ratings/Reviews, In-App Notifications) in v1 | Completes all 57 PRD screens across the 4 roles for a comprehensive academic deliverable | — Pending |
| Secondary FirebaseAuth / Admin-controlled provisioning for non-customer roles | Enforces PRD §4.4/§7.1 controlled role creation on Firebase Spark Plan without Cloud Functions | — Pending |
| Admin-triggered Demo Catalog Seeder with local drawable assets | Ensures instant evaluation with realistic Indian dishes and ₹0 storage cost | — Pending |
| Include Firebase project & `google-services.json` setup in Phase 1 | User starting greenfield without pre-configured Firebase files | — Pending |

## Evolution

This document evolves at phase transitions and milestone boundaries.

**After each phase transition** (via `/gsd-transition`):
1. Requirements invalidated? → Move to Out of Scope with reason
2. Requirements validated? → Move to Validated with phase reference
3. New requirements emerged? → Add to Active
4. Decisions to log? → Add to Key Decisions
5. "What This Is" still accurate? → Update if drifted

**After each milestone** (via `/gsd-complete-milestone`):
1. Full review of all sections
2. Core Value check — still the right priority?
3. Audit Out of Scope — reasons still valid?
4. Update Context with current state

---
*Last updated: 2026-11-27 after initialization*
