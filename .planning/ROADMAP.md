# Roadmap: FoodGo

## Overview

FoodGo v1.0 delivers a complete, zero-cost Customer food ordering Android app (Kotlin, Jetpack Compose, Room, Firebase Spark Plan) seeded with 50 real Zomato restaurants and their exact menus. Five vertical MVP phases build from Firebase/Room/Catalog foundation through Customer Authentication & Addresses, Restaurant Discovery & Menus, Cart/Coupons/Checkout/Payments, and finally Live Order Tracking, Reviews, Notifications & Security Hardening.

## Phases

**Phase Numbering:**
- Integer phases (1, 2, 3, 4, 5): Planned milestone work
- Decimal phases (2.1, 2.2): Urgent insertions (marked with INSERTED)

- [ ] **Phase 1: Foundation, Firebase Spark Setup & 50-Restaurant Zomato Catalog** - Android project scaffold, Firebase configuration, local asset registry, Room database, and 50-restaurant Zomato seed pipeline
- [ ] **Phase 2: Customer Authentication, Profile & Delivery Addresses** - Splash/AuthGate, Login, Registration, Forgot Password, Profile/Account Deletion, and Saved Addresses
- [ ] **Phase 3: Restaurant Discovery, Search, Menus & Favorites** - Home Dashboard, Restaurant Listing with filters, Unified Search, Restaurant Details, Food Menu, Food Details, and Favorites
- [ ] **Phase 4: Cart, Coupons, Checkout & Dual Payments** - Room-backed single-restaurant Cart, Offers & Coupons, Checkout revalidation, COD, Demo Payment (Success/Failure), and Order Confirmation
- [ ] **Phase 5: Order Tracking, History, Reviews, Notifications & Hardening** - Live Order Tracking + Demo Lifecycle Simulator, Order History/Details, Delivered-Only Reviews, In-App/Local Notifications, Help & Support, Settings, and Firestore Security Rules verification

## Phase Details

### Phase 1: Foundation, Firebase Spark Setup & 50-Restaurant Zomato Catalog
**Goal**: Establish the compilable Kotlin/Jetpack Compose/Hilt/Room/Firebase Spark foundation, compressed local drawable asset registry, initial Firestore security rules, and bundled 50-restaurant Zomato seed catalog.
**Mode:** mvp
**UI hint**: no
**Depends on**: Nothing (first phase)
**Requirements**: FOUND-01, FOUND-02, FOUND-03, FOUND-04, ENG-04
**Success Criteria** (what must be TRUE):
  1. Android Studio project builds cleanly with Compose Material 3, Hilt, Room, Navigation Compose, and Firebase BoM (`google-services.json` setup documented and wired).
  2. Curated seed JSON extracted from Zomato `restaurant.csv` + `menu.csv` + `food.csv` contains 50 restaurants with complete dishes, INR prices, and `Veg`/`Non-veg` tags, and idempotently seeds Firestore + Room cache without exceeding Spark Plan limits.
  3. `FoodAssetRegistry` resolves every cuisine and dish category to bundled compressed local drawables without network image URLs or Cloud Storage.
  4. Pure-Kotlin domain units (`OrderStateMachine`, `CheckoutCalculator`, `CouponValidator`) compile and pass unit tests.
**Plans:** 1/4 plans executed

Plans:
**Wave 1**
- [x] 01-01-PLAN.md — Walking Skeleton: Android Gradle scaffold, Material 3 theme, Room UserPrefs, Hilt, and Firebase Spark wiring

**Wave 2** *(blocked on Wave 1 completion)*
- [ ] 01-02-PLAN.md — Curated 50-restaurant Siliguri Zomato seed JSON (TF-IDF cuisine dishes) and 26 compressed WebP drawables with FoodAssetRegistry

**Wave 3** *(blocked on Wave 2 completion)*
- [ ] 01-03-PLAN.md — Room FoodGoDatabase catalog schema, offline seed pre-population, idempotent Firestore WriteBatch seeder, and catalog unit tests

**Wave 4** *(blocked on Wave 3 completion)*
- [ ] 01-04-PLAN.md — Pure-Kotlin domain validators (OrderStateMachine, CheckoutCalculator, CouponValidator) with JUnit4 tests and hardened firestore.rules

### Phase 2: Customer Authentication, Profile & Delivery Addresses
**Goal**: Deliver complete Customer authentication, persistent session routing, profile & account deletion, and manual delivery address management.
**Mode:** mvp
**UI hint**: yes
**Depends on**: Phase 1
**Requirements**: AUTH-01, AUTH-02, AUTH-03, AUTH-04, AUTH-05, LOC-01, LOC-02
**Success Criteria** (what must be TRUE):
  1. Customer can register (strictly assigned `CUSTOMER` role), log in, reset password, and stay signed in across app restarts via Splash/AuthGate.
  2. Logging out clears the navigation backstack completely so pressing Back cannot return to authenticated screens.
  3. Customer can update their Profile (without modifying `role`) and delete their account with personal data cleanup.
  4. Customer can add, edit, delete, and switch active delivery addresses (address, landmark, city/pin code) on Location Selection and Saved Addresses screens, with restaurant serviceability indicators.
**Plans**: TBD

### Phase 3: Restaurant Discovery, Search, Menus & Favorites
**Goal**: Let customers browse, filter, search, favorite, and inspect menus across all 50 Zomato restaurants with smooth Room-cached performance.
**Mode:** mvp
**UI hint**: yes
**Depends on**: Phase 2
**Requirements**: DISC-01, DISC-02, DISC-03, DISC-04, DISC-05
**Success Criteria** (what must be TRUE):
  1. Home Dashboard displays popular, top-rated, newly added, and recommended Zomato restaurants, cuisine categories, featured dishes, and active coupon offers.
  2. Restaurant Listing filters accurately by cuisine, cost-for-two/price band, minimum rating, Veg-only/Non-veg, and open availability.
  3. Search screen returns matching restaurants and dishes across names and cuisines.
  4. Restaurant Details, categorized Food Menu, and Food Details render INR prices, Veg/Non-veg indicators, availability badges, and local assets, and Favorites persist per customer.
**Plans**: TBD

### Phase 4: Cart, Coupons, Checkout & Dual Payments
**Goal**: Enable single-restaurant Room cart management, promotional coupon application, live checkout revalidation, and Cash on Delivery or Demo Payment order placement.
**Mode:** mvp
**UI hint**: yes
**Depends on**: Phase 3
**Requirements**: CART-01, CART-02, CART-03, CART-04, PAY-01, PAY-02, PAY-03, PAY-04
**Success Criteria** (what must be TRUE):
  1. Customer can add/remove items and adjust quantities in a Room-backed cart, with a conflict prompt when adding from a different restaurant.
  2. Customer can browse Offers & Coupons and apply valid coupon codes respecting active status, expiry, usage limit, minimum order, and max discount cap.
  3. Checkout revalidates live restaurant status, item availability, and current Firestore prices, prevents duplicate order submissions, and shows exact INR subtotal, delivery fee, tax, discount, and total.
  4. Customer can place a COD order (`Pending`) or test Demo Payment Success (`Demo Paid`, `demoFlag = true`) -> Order Confirmation with immutable `OrderItems` snapshots, as well as Demo Payment Failure (`Payment Failed` / `Demo Failed`).
**Plans**: TBD

### Phase 5: Order Tracking, History, Reviews, Notifications & Hardening
**Goal**: Complete the post-order customer journey—live order tracking with Demo Lifecycle Simulator, order cancellation & history, delivered-only reviews, in-app/local notifications, support, settings, and full security/quota verification.
**Mode:** mvp
**UI hint**: yes
**Depends on**: Phase 4
**Requirements**: ORD-01, ORD-02, ORD-03, ENG-01, ENG-02, ENG-03, ENG-04
**Success Criteria** (what must be TRUE):
  1. Order Tracking reflects real-time Firestore status updates across all 7 lifecycle steps, powered by a client-side Demo Order Lifecycle Simulator obeying `OrderStateMachine` (and updating COD payment on delivery).
  2. Customer can cancel eligible `Order Placed` orders and inspect all historical orders (including `Cancelled` and `Payment Failed`) in Order History and Order Details.
  3. Customer can submit ratings and written reviews exclusively for `Delivered` orders, receive In-App + Android `NotificationManager` alerts on status changes, submit Help & Support issues, and manage Settings.
  4. Audited `firestore.rules` enforce customer ownership isolation and immutable fields, Spark Plan reads stay well within limits, and debug/release APK builds cleanly.
**Plans**: TBD

## Progress

**Execution Order:**
Phases execute in numeric order: 1 → 2 → 3 → 4 → 5

| Phase | Plans Complete | Status | Completed |
|-------|----------------|--------|-----------|
| 1. Foundation, Firebase Setup & 50-Restaurant Zomato Catalog | 1/4 | In Progress | - |
| 2. Customer Authentication, Profile & Delivery Addresses | 0/TBD | Not started | - |
| 3. Restaurant Discovery, Search, Menus & Favorites | 0/TBD | Not started | - |
| 4. Cart, Coupons, Checkout & Dual Payments | 0/TBD | Not started | - |
| 5. Order Tracking, History, Reviews, Notifications & Hardening | 0/TBD | Not started | - |
