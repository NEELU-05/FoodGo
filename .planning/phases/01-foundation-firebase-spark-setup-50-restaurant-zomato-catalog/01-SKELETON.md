# Walking Skeleton — FoodGo

**Phase:** 1
**Generated:** 2026-11-27T12:25:00Z

## Capability Proven End-to-End

> A customer launches the FoodGo Android app, reads and writes their active delivery preference (`city = "Siliguri"`) in local Room storage via Hilt-injected ViewModel/Repository, and views the Material 3 Foundation Catalog Shell backed by the bundled 50-restaurant Siliguri Zomato seed, `FoodAssetRegistry`, and pure-Kotlin domain validators on Firebase Spark Plan.

## Architectural Decisions

| Decision | Choice | Rationale |
|---|---|---|
| Framework | Kotlin `2.2.0` + Jetpack Compose BOM `2025.12.00` + Material 3 (`compileSdk 36`, `targetSdk 35`, `minSdk 24`, AGP `8.13.2`, Gradle `8.13`) | Matches locally installed Android SDK (`android-35`/`36`) and cached AGP `8.13.2` without requiring un-installed API 37 (`compose-bom:2026.11.01`). |
| DI & Navigation | Hilt `2.60.1` (KSP2 `2.2.0-2.0.2`) + Navigation Compose `2.9.7` | Compile-time DI cleanly scopes Room DAOs, Firebase instances, and repositories across Phases 2–5 with zero KAPT overhead. |
| Local Data Layer | Room `2.8.5` (`FoodGoDatabase` v1) as UI Single Source of Truth | Pre-populated from bundled `assets/zomato_siliguri_seed.json` on first launch (0 Firestore reads) so offline catalog browsing and cart state survive restarts. |
| Remote Data & Security | Firebase Android BoM `35.2.0` (`firebase-auth`, `firebase-firestore` non-KTX) + `firestore.rules` Rules v2 | ₹0 Spark Plan with 100 MB `PersistentCacheSettings`, write-once `AppMeta/catalog_seeded` lock, immutable `role = "CUSTOMER"`, and zero Cloud Functions. |
| Media & Assets | Local compressed WebP drawables (`res/drawable-nodpi/*.webp`) + static `FoodAssetRegistry` | Zero Firebase Cloud Storage cost and zero reflection (`getIdentifier`) crashes under R8. |
| Domain Rules | Pure-Kotlin `core/domain/` (`OrderStateMachine`, `CheckoutCalculator`, `CouponValidator`) | Fast JVM unit tests without Android/Firebase runtime dependencies; `BigDecimal` `HALF_UP` INR precision. |
| Directory Layout | Package `com.foodgo.app` (`core/`, `data/`, `di/`, `features/`, `navigation/`) | Cleanly isolates Customer-only v1 layers so Phases 2–5 add vertical slices without restructuring foundation modules. |

## Stack Touched in Phase 1

- [x] Project scaffold (Gradle `8.13`, `libs.versions.toml`, Kotlin `2.2.0`, Compose M3, Hilt, Room, Firebase BoM `35.2.0`, JUnit4)
- [x] Routing — Single-activity `MainActivity` Foundation Shell route entry point (`Navigation Compose` dependency wired for Phase 2 `AuthGate`)
- [x] Database — Room `FoodGoDatabase` read & write (`UserPrefsEntity` city/pin toggle + 50-restaurant catalog pre-population & DAO queries) + idempotent Firestore `WriteBatch` seeder
- [x] UI — Material 3 Foundation Shell screen displaying live Room-backed Siliguri preference, seeded restaurant count, and sample local `FoodAssetRegistry` drawable
- [x] Local Build & Verification — `./gradlew.bat assembleDebug testDebugUnitTest` + `python scripts/verify_seed.py`

## Out of Scope (Deferred to Later Slices)

> Anything that is *not* in the Phase 1 Walking Skeleton. Explicit boundaries prevent later phases from re-litigating Phase 1 minimalism.

- Customer Splash/AuthGate, Login, Registration, Forgot Password, Profile/Account Deletion, and Saved Addresses (Phase 2)
- Home Dashboard, Restaurant Listing filters, Unified Search, Restaurant/Food Details, and Favorites UI (Phase 3)
- Interactive Room Cart UI, Offers & Coupons screen, Checkout screen, COD & Demo Payment screens, Order Confirmation (Phase 4)
- Live 7-step Order Tracking UI, Demo Order Lifecycle Simulator, Order History, Delivered-Only Reviews, In-App/Local Notifications, Help & Support, Settings, and full Firebase Emulator rules test suite (Phase 5)
- Restaurant Owner, Delivery Partner, and Admin UI modules (deferred to v2)

## Subsequent Slice Plan

Each later phase adds vertical customer slices on top of this skeleton without altering its architectural decisions:

- **Phase 2:** Customer Authentication, Profile & Delivery Addresses (`Splash/AuthGate`, `Login`, `Register`, `ForgotPassword`, `Profile`, `SavedAddresses`, `LocationSelection` with Siliguri `734001–734015` matching)
- **Phase 3:** Restaurant Discovery, Search, Menus & Favorites (`Home`, `Listing` with 45 Open / 5 Closed & Veg/Non-veg filters, `Search`, `RestaurantDetails`, `FoodMenu`, `FoodDetails`, `Favorites`)
- **Phase 4:** Cart, Coupons, Checkout & Dual Payments (`Cart` conflict prompt, `Offers/Coupons`, `Checkout` live revalidation, `COD` & `Demo Payment` Success/Failure, `OrderConfirmation`)
- **Phase 5:** Order Tracking, History, Reviews, Notifications & Hardening (`OrderTracking` + Demo Lifecycle Simulator, `OrderHistory/Details`, `Reviews`, `Notifications`, `Support`, `Settings`, `firestore.rules` Emulator verification)
