# Phase 1: Foundation, Firebase Spark Setup & 50-Restaurant Zomato Catalog - Research

**Researched:** 2026-11-27
**Domain:** Android (Kotlin, Jetpack Compose, Material 3, Hilt, Room, Firebase Spark Plan) + Zomato Siliguri Seed Curation
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- **D-01:** Select **50 top-rated Siliguri restaurants** directly from Zomato's `restaurant.csv` (`ShaikhBorhanUddin/Zomato-Data-Analysis`), preserving real restaurant names, numeric Zomato ratings, rating counts, cuisines, cost-for-two, and Siliguri street addresses — **Reversibility:** costly — changing the 50 restaurant IDs after Firestore seeding requires re-seeding `Restaurants` and `FoodItems`.
- **D-02:** Populate each of the 50 Siliguri restaurants with **8–10 curated dishes (~450 total food items)** drawn from Zomato `food.csv` + `menu.csv` matched by the restaurant's exact cuisines, keeping real INR dish prices and `Veg`/`Non-veg` classifications while minimizing Spark Plan reads/writes — **Reversibility:** costly — requires regenerating the bundled seed asset and re-seeding Firestore.
- **D-03:** Configure serviceability across all 50 Siliguri restaurants to serve **Siliguri** (`city = "Siliguri"` + Siliguri pin codes `734001–734015`), retaining individual Siliguri locality tags, and set **45 Open / 5 Closed** availability so discovery filters and closed-restaurant checkout guards can both be demonstrated.

### the agent's Discretion
- **Firebase Setup & Seeding Trigger:** Standard Android `google-services.json` integration docs + idempotent first-run/one-tap catalog seeding when Firestore `Restaurants` collection is empty.
- **Local Food & Restaurant Drawables:** Curated compressed WebP/vector category & dish drawables in `res/drawable-nodpi/` mapped via `FoodAssetRegistry` with zero external image URLs.
- **App Identity, SDK & Pricing Constants:** Package `com.foodgo.app`, `minSdk 24` / `compileSdk 35`, clean Material 3 Indian food-tech color tokens, standard INR delivery fee + 5% GST rules in `CheckoutCalculator`.

### Deferred Ideas (OUT OF SCOPE)
None — discussion stayed within phase scope.
</user_constraints>

## Project Constraints (from GEMINI.md)

All directives extracted verbatim from `GEMINI.md` apply with the same authority as locked decisions:
- **Budget:** "₹0 total expenditure — Firebase Spark Plan only; no paid APIs, cloud functions, maps, or payment gateways" `[VERIFIED: GEMINI.md:13]`
- **Tech Stack:** "Kotlin, Jetpack Compose, Android Studio, Firebase Authentication, Cloud Firestore, Room Database, Android Notification Manager, local drawable assets" `[VERIFIED: GEMINI.md:14]`
- **Scope:** "Strictly the **Customer app** (26 customer screens from PRD §6.1) + **50 direct Zomato restaurants**" `[VERIFIED: GEMINI.md:15]`
- **Security:** "Firestore Security Rules restricting writes to customer-owned records, immutable `role = "CUSTOMER"`, read-only catalog/coupons, no stored card secrets" `[VERIFIED: GEMINI.md:16]`
- **Data Integrity:** "`OrderItems` snapshot food name & price at checkout; checkout revalidates live availability/prices; duplicate submits blocked; `Payment Failed` orders excluded from active progression" `[VERIFIED: GEMINI.md:17]`
- **Tooling & Asset Directives:** Use Gradle Version Catalog (`libs.versions.toml`), `KSP` (never `KAPT`), compressed local WebP drawables in `res/drawable-nodpi/` mapped via `FoodAssetRegistry` without reflection (`getIdentifier`), and no Firebase Cloud Functions, Cloud Storage, Google Maps SDK, or real payment SDKs `[VERIFIED: GEMINI.md:52-90]`.

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| **FOUND-01** | Android project configured with Kotlin, Jetpack Compose Material 3, Hilt, Room, Navigation Compose, and Firebase Spark Plan (`google-services.json` setup & integration) `[VERIFIED: REQUIREMENTS.md:12]` | Verified Gradle Version Catalog (`libs.versions.toml`) with AGP `8.13.2`, Kotlin `2.2.0`, KSP `2.2.0-2.0.2`, Compose Compiler Gradle plugin, Compose BOM `2025.12.00` (compatible with local `android-36` / `35` SDKs), Hilt `2.60.1` (`hilt-compiler`), Room `2.8.5`, Navigation Compose `2.9.7`, Firebase BoM `35.2.0` (main modules, no `-ktx`), and conditional/template `google-services.json` setup. |
| **FOUND-02** | Curated 50 direct Zomato restaurants with exact `menu.csv` + `food.csv` dishes (real ratings, cuisines, addresses, INR prices, `Veg`/`Non-veg` tags) bundled as a seed asset and idempotently seeded into Cloud Firestore `[VERIFIED: REQUIREMENTS.md:13]` | Verified Zomato CSV structure: 258 Siliguri restaurants (133 rated, top 50 rated `4.7` to `4.0` spanning 30 cuisines). Discovered `menu.csv` has 0 direct `r_id` rows for Siliguri; TF-IDF exclusivity scoring (`cuisine_cnt^2 / global_cnt`) + dish deduplication + majority `Veg`/`Non-veg` consensus produces authentic ~450 dishes with real `menu.csv` INR prices. Chunked `WriteBatch` (≤ 500 ops/batch) + `AppMeta/catalog_seeded` lock doc seeds Firestore idempotently within ~510 writes (~2.5% of Spark 20k/day limit). |
| **FOUND-03** | Compressed local restaurant and dish drawable assets mapped via a reusable `FoodAssetRegistry` by cuisine/category (zero Firebase Cloud Storage dependency) `[VERIFIED: REQUIREMENTS.md:14]` | `FoodAssetRegistry` static `Map<String, Int>` (`@DrawableRes`) maps normalized cuisine keys & dish archetypes to ~25–30 compressed WebP drawables (`<= 600x400`, `< 50 KB`, generated via Python `Pillow 12.3.0`) in `res/drawable-nodpi/` with deterministic fallback drawable and zero `getIdentifier` reflection. |
| **FOUND-04** | Room database caches the 50 Zomato restaurants, menus, recently viewed dishes, user preferences, and local cart with offline/reconnect synchronization `[VERIFIED: REQUIREMENTS.md:15]` | Room `2.8.5` schema (`FoodGoDatabase`) with entities for `RestaurantEntity`, `CategoryEntity`, `FoodItemEntity`, `CouponEntity`, `CartItemEntity`, `RecentlyViewedEntity`, `FavoriteEntity`, and `UserPrefsEntity`. Seed JSON pre-populates Room immediately on first launch so offline discovery works with 0 Firestore reads until explicit/TTL sync, paired with Firestore's default `PersistentCacheSettings` (100 MB). |
| **ENG-04** | Cloud Firestore Security Rules enforce customer ownership isolation (`customerId == auth.uid`), read-only catalog/coupons, immutable `role` fields, valid order transitions, and Spark-Plan read discipline `[VERIFIED: REQUIREMENTS.md:63]` | `firestore.rules` (Rules v2) using `request.resource.data.diff(resource.data).affectedKeys()` (`hasOnly`/`hasAny`), `role == "CUSTOMER"` lock on user create/update, write-once `AppMeta/catalog_seeded` bootstrap lock so catalog collections are read-only post-seed, and customer-scoped ownership on `Addresses`, `Carts`, `Orders`, `OrderItems`, `Payments`, `Reviews`, `Notifications`, `Complaints`. |
</phase_requirements>

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Gradle, DI (`Hilt`), Theme (`Material 3`), `FoodAssetRegistry` | **Android Client (`app` / `core/`)** | — | Single-APK Android client owns build config, UI tokens, DI graph, and bundled `res/drawable-nodpi/` resolution with zero network image dependencies. |
| Pure-Kotlin Domain Rules (`OrderStateMachine`, `CheckoutCalculator`, `CouponValidator`) | **Android Client (`core/domain/`)** | — | Zero Android/Firebase dependencies allow fast JVM JUnit4 unit testing of INR math, GST, coupon caps, and legal 7-step order transitions. |
| Zomato 50-Restaurant Seed Curation (`zomato_siliguri_seed.json`) | **Build-Time Data Asset (`assets/`)** | **Cloud Firestore & Room** | Pre-extracted once at build/plan time from raw 130 MB CSVs into a ~150 KB JSON asset so the APK never ships raw CSVs and seeds both Room and Firestore deterministically. |
| Catalog Cache, Cart, Prefs, Recently Viewed (`Room DB`) | **Local Storage (`data/local/`)** | **Cloud Firestore (`data/remote/`)** | Room is the local Single Source of Truth for UI `Flow`s, cutting Firestore reads well below the 50,000/day Spark Plan cap while supporting offline browsing. |
| Auth, Live Catalog Sync, Customer Orders & Security Enforcement | **Cloud Firestore + Auth (`firestore.rules`)** | **Android Client (`data/repository/`)** | With ₹0 Cloud Functions excluded, `firestore.rules` acts as the server-side security boundary enforcing ownership, `role = "CUSTOMER"` immutability, and write-once catalog integrity. |

## Summary

Phase 1 establishes the entire compilable, testable Android foundation for **FoodGo** (`com.foodgo.app`) on the ₹0 Firebase Spark Plan before any customer feature UI is built in Phases 2–5. Investigation of the local Windows environment, official Google Android/Firebase documentation, and the Zomato scratch CSVs uncovered three critical facts that directly shape the Phase 1 plan:

First, **SDK & Compose BOM Alignment:** `STACK.md` specifies `androidx.compose:compose-bom:2026.11.01`, which officially requires `compileSdk 37.1` and AGP `9.1.2+` `[CITED: developer.android.com/blog/posts/jetpack-compose-november-2026-release]`. However, `01-CONTEXT.md` sets `compileSdk 35` (under agent discretion), and the local Windows Android SDK (`C:\Users\neelo\AppData\Local\Android\Sdk\platforms`) currently has `android-34`, `android-35`, and `android-36` installed (no API 37), with `AGP 8.13.2` and `Gradle 8.13` already cached locally `[VERIFIED: local SDK & Gradle cache inspection]`. To avoid guaranteed Gradle sync/compile failures, Phase 1 should use **`compileSdk = 36`** (installed locally, or `35`), **`minSdk = 24`**, **`targetSdk = 35`**, **`AGP 8.13.2`**, **`Kotlin 2.2.0`**, **`KSP 2.2.0-2.0.2`**, and **`androidx.compose:compose-bom:2025.12.00`** (Compose `1.10.0` + Material 3 `1.4.0`, pre-1.12 so it compiles cleanly without API 37). Also, Firebase Android BoM `35.2.0` **removed all `-ktx` artifacts** (`firebase-auth-ktx`, `firebase-firestore-ktx`) `[CITED: firebase.google.com/docs/android/kotlin-migration]`; dependencies and Kotlin imports must use the main modules (`com.google.firebase:firebase-auth`, `com.google.firebase:firebase-firestore`, `com.google.firebase.Firebase`).

Second, **Zomato CSV Join Reality:** Inspecting the three scratch CSVs (`restaurant.csv`, `food.csv`, `menu.csv`) proved that **0 out of 258 Siliguri restaurants have direct `r_id` rows in `menu.csv`** `[VERIFIED: scratch CSV Python audit]`. That is why D-02 specifies matching dishes by each restaurant's exact cuisines. However, naive substring matching on `menu.csv`'s `cuisine` column picks generic multi-cuisine dishes (e.g., `"Aloo Tikki Burger"` appearing under `"Biryani"` or `"Pizzas"`). Applying **TF-IDF exclusivity scoring** (`cuisine_count^2 / global_count`) across the 1.18M `menu.csv` rows joined with `food.csv`, combined with normalized dish-name deduplication and majority `veg_or_non_veg` consensus, produces authentic cuisine-matched menus (e.g., *Aloo Posto*, *Dhokar Dalna*, *Basanti Pulao* for Bengali; *Margherita Pizza*, *Chicken Pepperoni* for Pizzas; *Steamed Veg Momos* for Tibetan/Nepalese) with genuine `menu.csv` INR prices.

Third, **Spark Plan Seeding vs. Security Rules:** To satisfy both `FOUND-02` (idempotent first-run seeding when Firestore `Restaurants` is empty) and `ENG-04` (read-only catalog/coupons in `firestore.rules`), Phase 1 should pair a **Room pre-population path from `assets/zomato_siliguri_seed.json`** with a **write-once Firestore seed lock** (`AppMeta/catalog_seeded`): `firestore.rules` permits `create` on catalog collections only while `!exists(/databases/$(database)/documents/AppMeta/catalog_seeded)` and `request.auth != null`, and permanently denies `update` and `delete`. Once the two `WriteBatch` commits (~510 total writes, ~2.5% of the 20,000/day Spark quota) complete and create `AppMeta/catalog_seeded`, the catalog becomes permanently immutable from all clients.

**Primary recommendation:** Build Phase 1 on `AGP 8.13.2` + `Gradle 8.13` + `Kotlin 2.2.0` + `compileSdk = 36` + `compose-bom:2025.12.00` + `firebase-bom:35.2.0` (non-KTX), generate `zomato_siliguri_seed.json` via a deterministic Python TF-IDF curation script from the scratch CSVs, generate compressed WebP cuisine/dish drawables with Pillow, and lock down `firestore.rules` + pure-Kotlin `core/domain/` unit tests from Day 1.

## Standard Stack

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| Android Gradle Plugin (AGP) | `8.13.2` `[VERIFIED: local Gradle cache; CITED: developer.android.com]` | Android build system | Cached locally (`~/.gradle/caches`); supports `compileSdk 35/36` and Kotlin `2.2.x` without requiring API 37. |
| Kotlin + Compose Compiler Plugin | `2.2.0` (`org.jetbrains.kotlin.plugin.compose`) `[VERIFIED: local Gradle cache; CITED: developer.android.com]` | Primary language & Compose compiler | Kotlin 2.0+ integrates Compose Compiler as a Kotlin plugin (`org.jetbrains.kotlin.plugin.compose`), eliminating compiler/Kotlin version skew `[CITED: developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler]`. |
| KSP2 | `2.2.0-2.0.2` `[CITED: github.com/google/ksp]` | Annotation processing for Room & Hilt | Replaces deprecated `KAPT` for Kotlin `2.2.0`. |
| Jetpack Compose BOM + Material 3 | `androidx.compose:compose-bom:2025.12.00` `[CITED: developer.android.com/blog/posts/whats-new-in-the-jetpack-compose-december-release]` | Declarative UI & M3 `1.4.0` design system | Latest Compose BOM (`1.10.0` + Material 3 `1.4.0`) compatible with `compileSdk 35/36` & AGP `8.13.2` (whereas `2026.08+` / `2026.11.01` requires `compileSdk 37` + AGP `9.1.2+`). |
| Firebase Android BoM | `35.2.0` (`firebase-auth`, `firebase-firestore`) `[CITED: firebase.google.com/support/release-notes/android]` | Auth `25.0.0` + Cloud Firestore `27.2.0` | Version-aligned SDKs on Spark Plan (`minSdk >= 23`); `-ktx` modules were removed in BoM `34.0.0+` `[CITED: firebase.google.com/docs/android/kotlin-migration]`. |
| Google Services Gradle Plugin | `4.4.4` (or `4.6.0`) `[CITED: firebase.google.com/support/release-notes/android]` | Parses `app/google-services.json` into Android resources | Standard Firebase Android configuration plugin. |
| Room Database | `2.8.5` (`room-runtime`, `room-ktx`, `room-compiler`) `[CITED: mvnrepository.com/artifact/androidx.room/room-runtime]` | Local SQLite ORM with `Flow` | Stable Android-only ORM caching restaurants, dishes, coupons, cart, recently viewed, favorites, and prefs. |
| Hilt | `2.60.1` (`hilt-android`, `hilt-compiler`) + `androidx.hilt:hilt-navigation-compose:1.3.0` `[CITED: dagger.dev/dev-guide/ksp]` | Compile-time DI | Official Dagger KSP docs standardize on `com.google.dagger:hilt-compiler:2.60.1`; requires `minSdk >= 23`. |
| Navigation Compose | `2.9.7` `[CITED: developer.android.com]` | Type-safe `@Serializable` Compose navigation | Mature Compose navigation supporting Kotlin Serialization routes. |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| Kotlinx Serialization JSON | `1.8.1` (with `plugin.serialization` `2.2.0`) `[CITED: mvnrepository.com]` | Parsing `zomato_siliguri_seed.json` & type-safe nav routes | Seed ingestion and navigation route contracts. |
| Kotlinx Coroutines Play Services | `1.10.2` `[CITED: mvnrepository.com]` | `Task.await()` for Firebase Auth & Firestore | Bridging Firebase `Task`s cleanly inside repositories. |
| Material Icons Extended | `androidx.compose.material:material-icons-extended` (via BOM or explicit `1.7.8`) `[CITED: developer.android.com/jetpack/androidx/releases/compose-material3#1.4.0]` | Veg/Non-Veg, star, cart, status icons | Note: Material 3 `1.4.0` no longer pulls `material-icons-core` transitively, so declare `material-icons-extended` explicitly if needed, or bundle crisp Vector Drawables. |
| AndroidX Core KTX + Activity Compose + Lifecycle | `core-ktx:1.15.0` / `activity-compose:1.11.0` / `lifecycle-viewmodel-compose:2.9.x` `[CITED: developer.android.com]` | Edge-to-edge, notifications, ViewModel integration | Core Android & Compose entry-point wiring. |
| JUnit 4 + Coroutines Test + Turbine | `junit:4.13.2`, `kotlinx-coroutines-test:1.10.2`, `app.cash.turbine:turbine:1.2.1` `[CITED: mvnrepository.com]` | JVM unit testing for domain logic & Flows | Testing `OrderStateMachine`, `CheckoutCalculator`, `CouponValidator`, and Room/Repo flows. |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| `compose-bom:2025.12.00` + `compileSdk 36` | `compose-bom:2026.11.01` + `compileSdk 37` + `AGP 9.1.2+` | `2026.11.01` requires downloading API 37 SDK and upgrading to AGP 9.1.2+, conflicting with `01-CONTEXT.md` (`compileSdk 35`) and local cached `AGP 8.13.2` / `android-36`. |
| `compose-bom:2025.12.00` | `compose-bom:2024.10.00` (already in local `~/.gradle`) | `2024.10.00` works offline if network is disabled, though `2025.12.00` adds M3 `1.4.0` and pausable lazy prefetch. |
| `com.google.dagger:hilt-compiler:2.60.1` | `hilt-android-compiler:2.60.1` | Both work identically for Android; official Dagger 2.60+ KSP docs recommend `hilt-compiler` `[CITED: dagger.dev/dev-guide/ksp]`. |

**Version Verification & Package Legitimacy Note:**
All dependencies are JVM/Android Maven artifacts hosted on `google()` (`maven.google.com`) and `mavenCentral()` rather than `npm`/`pypi`/`crates`. The GSD `package-legitimacy check` CLI supports `npm|pypi|crates` only; therefore, every Maven coordinate above was cross-verified via Google Developer Knowledge official documentation (`firebase-mcp-server`) and Maven Central / official release notes searches.

**Installation (`gradle/libs.versions.toml`):**
```toml
[versions]
agp = "8.13.2"
kotlin = "2.2.0"
ksp = "2.2.0-2.0.2"
googleServices = "4.4.4"
composeBom = "2025.12.00"
firebaseBom = "35.2.0"
room = "2.8.5"
hilt = "2.60.1"
hiltNavigationCompose = "1.3.0"
navigationCompose = "2.9.7"
serializationJson = "1.8.1"
coroutinesPlayServices = "1.10.2"
coroutinesTest = "1.10.2"
turbine = "1.2.1"
junit = "4.13.2"
coreKtx = "1.15.0"
activityCompose = "1.11.0"
lifecycle = "2.9.4"

[libraries]
androidx-core-ktx = { module = "androidx.core:core-ktx", version.ref = "coreKtx" }
androidx-activity-compose = { module = "androidx.activity:activity-compose", version.ref = "activityCompose" }
androidx-lifecycle-runtime-ktx = { module = "androidx.lifecycle:lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { module = "androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "lifecycle" }

androidx-compose-bom = { module = "androidx.compose:compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { module = "androidx.compose.ui:ui" }
androidx-compose-ui-graphics = { module = "androidx.compose.ui:ui-graphics" }
androidx-compose-ui-tooling = { module = "androidx.compose.ui:ui-tooling" }
androidx-compose-ui-tooling-preview = { module = "androidx.compose.ui:ui-tooling-preview" }
androidx-compose-material3 = { module = "androidx.compose.material3:material3" }
androidx-compose-material-icons-extended = { module = "androidx.compose.material:material-icons-extended" }
androidx-navigation-compose = { module = "androidx.navigation:navigation-compose", version.ref = "navigationCompose" }

firebase-bom = { module = "com.google.firebase:firebase-bom", version.ref = "firebaseBom" }
firebase-auth = { module = "com.google.firebase:firebase-auth" }
firebase-firestore = { module = "com.google.firebase:firebase-firestore" }

androidx-room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
androidx-room-ktx = { module = "androidx.room:room-ktx", version.ref = "room" }
androidx-room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
androidx-room-testing = { module = "androidx.room:room-testing", version.ref = "room" }

hilt-android = { module = "com.google.dagger:hilt-android", version.ref = "hilt" }
hilt-compiler = { module = "com.google.dagger:hilt-compiler", version.ref = "hilt" }
androidx-hilt-navigation-compose = { module = "androidx.hilt:hilt-navigation-compose", version.ref = "hiltNavigationCompose" }

kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "serializationJson" }
kotlinx-coroutines-play-services = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-play-services", version.ref = "coroutinesPlayServices" }
kotlinx-coroutines-test = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-test", version.ref = "coroutinesTest" }
turbine = { module = "app.cash.turbine:turbine", version.ref = "turbine" }
junit = { module = "junit:junit", version.ref = "junit" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
google-services = { id = "com.google.gms.google-services", version.ref = "googleServices" }
```

## Architecture Patterns

### System Architecture Diagram

```
[Zomato Scratch CSVs] --(Python TF-IDF Seed Script)--> [assets/zomato_siliguri_seed.json]
                                                                 |
                                    +----------------------------+----------------------------+
                                    | (First launch: 0 network reads)                         | (Idempotent batch when signed in
                                    v                                                         |  & AppMeta/catalog_seeded absent)
                            [Room FoodGoDatabase]                                             v
                      (Restaurants, Categories, FoodItems,                             [Cloud Firestore]
                       Coupons, CartItems, Favorites, Prefs)                     (Spark Plan + firestore.rules)
                                    |                                                         |
                                    +----------------------> [CatalogRepository] <------------+
                                                                      |
                                                                      v
[res/drawable-nodpi/*.webp] --> [FoodAssetRegistry] --------> [Compose UI / M3 Theme]
                                                                      ^
                                                                      |
[Pure-Kotlin core/domain] (OrderStateMachine, CheckoutCalculator, CouponValidator)
```

### Recommended Project Structure

Aligned with `ARCHITECTURE.md` `[VERIFIED: ARCHITECTURE.md:44-62]` and scoped strictly to Customer v1 (`GEMINI.md:15`):

```
app/src/
├── main/
│   ├── assets/
│   │   └── zomato_siliguri_seed.json    # 50 Siliguri restaurants, ~450 dishes, coupons
│   ├── java/com/foodgo/app/
│   │   ├── FoodGoApplication.kt         # @HiltAndroidApp + Firestore persistence init
│   │   ├── MainActivity.kt              # Single-activity Compose entry (placeholder shell in Phase 1)
│   │   ├── core/
│   │   │   ├── assets/                  # FoodAssetRegistry (key -> @DrawableRes Int)
│   │   │   ├── domain/                  # Pure Kotlin: OrderStateMachine, CheckoutCalculator, CouponValidator, CurrencyFormatter
│   │   │   └── ui/theme/                # Material 3 Indian food-tech theme (Color, Type, Shape, Theme)
│   │   ├── data/
│   │   │   ├── local/
│   │   │   │   ├── FoodGoDatabase.kt    # RoomDatabase (version = 1)
│   │   │   │   ├── entity/              # RestaurantEntity, CategoryEntity, FoodItemEntity, CouponEntity, CartItemEntity, RecentlyViewedEntity, FavoriteEntity, UserPrefsEntity
│   │   │   │   └── dao/                 # RestaurantDao, FoodItemDao, CouponDao, CartDao, CustomerLocalDao
│   │   │   ├── remote/
│   │   │   │   ├── FirestoreCollections.kt  # Collection & field constants (single source of truth)
│   │   │   │   └── dto/                 # Serializable Firestore/Seed DTOs
│   │   │   ├── seed/
│   │   │   │   └── CatalogSeeder.kt     # Bundled JSON -> Room (always) + idempotent Firestore WriteBatch
│   │   │   └── repository/              # CatalogRepository (Room SSOT + TTL/manual Firestore sync)
│   │   └── di/                          # AppModule, DatabaseModule, FirebaseModule
│   └── res/
│       └── drawable-nodpi/              # Compressed WebP cuisine/dish drawables + placeholder
└── test/java/com/foodgo/app/core/domain/
    ├── OrderStateMachineTest.kt
    ├── CheckoutCalculatorTest.kt
    └── CouponValidatorTest.kt
```

### Pattern 1: Zomato TF-IDF Cuisine-Matched Seed Extraction
**What:** In the scratch dataset (`restaurant.csv`, `food.csv`, `menu.csv`), **0 of 258 Siliguri restaurants appear by `r_id` in `menu.csv`** `[VERIFIED: scratch CSV inspection]`. Furthermore, `menu.csv.cuisine` holds the *restaurant's* comma-separated cuisine list rather than per-dish tags, so naive matching picks generic burgers/noodles for `"Biryani"` or `"Bengali"`.
**How to implement:**
1. Filter `restaurant.csv` where `city.lowercase() == "siliguri"` and `rating` parses as float (133 rated restaurants), sort descending by `(rating, name)`, and take the top **50** (`rating` range `4.7` down to `4.0`, spanning **30 distinct cuisines**).
2. Set `city = "Siliguri"`, `servicePinCodes = ["734001".."734015"]`, parse `cost` (`"₹ 200"` → `200`), preserve `rating`, `ratingCount` (`"20+ ratings"`..`"1K+ ratings"`), `address`, and assign **45 `ACTIVE` (Open) / 5 `INACTIVE` (Closed)** statuses (e.g., deterministic indices `#5, #15, #25, #35, #45` closed so closed restaurants exist across rating tiers).
3. Join `menu.csv` + `food.csv` once in Python to compute per-cuisine dish exclusivity: `score = (cuisine_count^2) / global_count`, resolving `veg_or_non_veg` by majority vote per normalized dish name and picking the median `menu.csv` INR price (`> 0`).
4. For each of the 50 restaurants, split its `cuisine` tags and select **8–10 unique dishes** (450 total ± 25) across its cuisines, plus 1–2 `Categories` per restaurant and **6–8 demo `Coupons`** (e.g., `WELCOME50`, `SILIGURI20`, `FLAT75`, `FREEDEL`, plus an expired/limit-reached coupon to test `CouponValidator`).
5. Bundle only the resulting `zomato_siliguri_seed.json` (~150–250 KB) in `app/src/main/assets/`.

### Pattern 2: Idempotent Write-Once Catalog Seeding + Room SSOT
**What:** Room is populated from `assets/zomato_siliguri_seed.json` inside `CatalogSeeder.ensureLocalSeeded()` (0 Firestore reads/writes, instant offline availability). Firestore seeding runs idempotently only when a user is signed in AND `AppMeta/catalog_seeded` does not exist on Firestore.
**How to control Spark Quota:**
- ~50 restaurants + ~450 food items + ~75 categories + ~8 coupons + 1 `AppMeta/catalog_seeded` doc = ~584 documents.
- Chunk into **2 Firestore `WriteBatch` commits** (max 500 operations per batch `[CITED: firebase.google.com/docs/firestore/manage-data/transactions]`), using `SetOptions.merge()` or deterministic document IDs (`rest_375725`, `food_375725_01`) so retries never duplicate documents.
- Check `AppMeta/catalog_seeded` with a single `get()` (1 read) before seeding — never run a collection scan (`Restaurants.get()`) just to check if seeded.

### Pattern 3: Pure-Kotlin Domain Validators (`core/domain/`)
**What:** Keep `OrderStateMachine`, `CheckoutCalculator`, and `CouponValidator` free of `android.*` and `com.google.firebase.*` imports so unit tests execute in < 2 seconds on the JVM.
**Pricing & Tax Rules (Agent Discretion from `01-CONTEXT.md`):**
- All amounts in `Int` or `Long` INR (or `Double` rounded cleanly to 2 decimals / whole rupees — `Int` or `Double` matching Firestore schema; note Indian menus in `menu.csv` use `Double`/`Int` like `149.0`, `199.0`). Using `Double` with `BigDecimal` half-up rounding to 2 decimals (or whole INR `roundToInt()`) prevents floating-point drift (`0.1 + 0.2`).
- **Standard INR Fee & 5% GST:**
  - `deliveryFee`: `₹0` if `subtotalAfterDiscount >= ₹499` (or free-delivery coupon), else `₹29` (or `₹35`).
  - `tax` (5% restaurant GST in India): `round2((subtotal - discount) * 0.05)`.
  - `total`: `max(0.0, subtotal - discount + deliveryFee + tax)`.
- **OrderStateMachine:** Exact 7-step forward progression (`Order Placed → Restaurant Accepted → Preparing → Ready for Pickup → Picked Up → Out for Delivery → Delivered`) `[VERIFIED: REQUIREMENTS.md:54]` + Customer `Order Placed → Cancelled`, Restaurant `Order Placed → Rejected`, and terminal `Payment Failed` (cannot transition into active states) `[VERIFIED: GEMINI.md:17]`.

### Pattern 4: `FoodAssetRegistry` Without Reflection
**What:** Map normalized cuisine/category asset keys (`"cat_biryani"`, `"cat_pizza"`, `"cat_bengali"`, `"cat_momos"`, `"cat_desserts"`, `"cat_beverages"`, `"cat_burgers"`, `"cat_north_indian"`, `"cat_chinese"`, `"cat_south_indian"`, `"cat_bakery"`, `"cat_waffle"`, `"cat_ice_cream"`, `"cat_thali"`, `"cat_seafood"`, `"cat_snacks"`, `"cat_chaat"`, `"cat_mughlai"`, `"cat_continental"`, `"cat_placeholder"`) to `@DrawableRes Int` using a static `Map<String, Int>` in `FoodAssetRegistry.kt`.
**Why:** `Resources.getIdentifier()` uses reflection and breaks under R8/ProGuard resource shrinking `[VERIFIED: STACK.md:93]`.

### Anti-Patterns to Avoid
- **Using `firebase-*-ktx` artifacts:** Removed from Firebase BoM `34.0.0+`; causes unresolved dependency errors with BoM `35.2.0` `[CITED: firebase.google.com/docs/android/kotlin-migration]`.
- **Using `compose-bom:2026.11.01` with `compileSdk 35/36`:** Fails build with AAR metadata `minCompileSdk` errors requiring API `37` `[CITED: developer.android.com/blog/posts/jetpack-compose-november-2026-release]`.
- **Hardcoding `allow write: if request.auth != null;` in `firestore.rules`:** Exposes `Restaurants`, `Coupons`, and `Users.role` to tampering `[VERIFIED: PITFALLS.md:27]`.
- **Reading all 450 `FoodItems` on app launch from Firestore:** Burns Spark read quota unnecessarily when Room already caches the bundled catalog.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Async Firebase `Task` to coroutine bridging | Custom `suspendCancellableCoroutine` wrappers everywhere | `kotlinx-coroutines-play-services` (`task.await()`) | Handles cancellation and Play Services task states cleanly. |
| JSON seed parsing | Manual `org.json.JSONObject` boilerplate | `kotlinx.serialization` (`Json.decodeFromStream`) | Type-safe, compile-time generated serializers with default values. |
| Firestore offline disk cache | Custom file-based response cache | Firestore default `PersistentCacheSettings` + Room `FoodGoDatabase` | Firestore handles mutation queuing; Room handles relational catalog queries (`Flow<List<...>>`). |
| Field immutability checks in Rules | Enumerating every allowed field manually in `request.resource.data` | `request.resource.data.diff(resource.data).affectedKeys()` (`hasOnly` / `!hasAny`) `[CITED: firebase.google.com/docs/firestore/security/rules-fields]` | Future-proof against new optional fields while strictly locking `role`, `status`, `customerId`, `priceSnapshot`. |
| Compose compiler compatibility table | Manual `kotlinCompilerExtensionVersion` | `org.jetbrains.kotlin.plugin.compose` Gradle plugin `[CITED: developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler]` | Automatically matches Kotlin `2.2.0`. |

## Common Pitfalls

### Pitfall 1: Missing `google-services.json` Breaks Gradle Build
**What goes wrong:** Applying `id("com.google.gms.google-services")` unconditionally fails `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` if the developer has not yet downloaded `google-services.json` from Firebase Console.
**Why it happens:** `processDebugGoogleServices` task aborts immediately when `app/google-services.json` is missing.
**How to avoid:** Either:
1. Conditionally apply the plugin in `app/build.gradle.kts` when `file("google-services.json").exists()` OR
2. Provide a clearly marked `app/google-services.json.template` + `BUILD_FIREBASE_SETUP.md` AND/OR conditionally register a mock/unconfigured guard at runtime (`FirebaseApp.getApps(context)` check) so JVM unit tests (`testDebugUnitTest`) and offline Room verification pass even before real Firebase credentials are dropped in, while `./gradlew assembleDebug` succeeds with real `google-services.json`. Note: if `google-services.json` is absent and the plugin is skipped, `FirebaseApp.initializeApp(this)` won't find string resources unless `google-services.json` is present — so document clearly in `README` / `FIREBASE_SETUP.md` how to download `google-services.json` from Firebase Console (package `com.foodgo.app`), AND verify both `google-services.json` conditional plugin (for pre-credential compilation) and real project wiring!
**Warning signs:** `Execution failed for task ':app:processDebugGoogleServices'. > File google-services.json is missing.`

### Pitfall 2: `ANDROID_HOME` Unset in Windows Shell
**What goes wrong:** Running `./gradlew.bat` from PowerShell fails with `SDK location not found` even though Android Studio & SDK are installed at `C:\Users\neelo\AppData\Local\Android\Sdk`.
**Why it happens:** `ANDROID_HOME` and `ANDROID_SDK_ROOT` are empty in the current Windows user shell `[VERIFIED: env check]`.
**How to avoid:** Generate `local.properties` (gitignored!) with `sdk.dir=C\:\\Users\\neelo\\AppData\\Local\\Android\\Sdk` in the project root during Phase 1 scaffold.

### Pitfall 3: Zomato `menu.csv` Dish Duplication & Veg/Non-Veg Collisions
**What goes wrong:** The same dish name (e.g., `"Black Forest Cake"`, `"Egg Biryani"`) appears in `food.csv` under multiple `f_id`s with conflicting `Veg` / `Non-veg` tags.
**Why it happens:** Crowdsourced restaurant entries in the Zomato dataset sometimes mis-tag items.
**How to avoid:** In the seed generator script, normalize dish names (`item.strip().lower()`), aggregate votes for `veg_or_non_veg` (plus simple safety overrides: items containing `chicken`, `mutton`, `egg`, `fish`, `prawn`, `keema`, `pepperoni`, `sausage`, `meat` default to `Non-veg` if tied), and deduplicate per restaurant so no restaurant has duplicate dish names.

### Pitfall 4: Firestore Batch 500-Write Limit & Seeder Permission Errors
**What goes wrong:** Writing 50 restaurants + 450 dishes + 75 categories + 8 coupons in a single `WriteBatch` throws `INVALID_ARGUMENT: maximum 500 writes allowed per request` `[CITED: firebase.google.com/docs/firestore/manage-data/transactions]`, OR fails `PERMISSION_DENIED` if `firestore.rules` sets `allow write: if false;` on `Restaurants`/`FoodItems`.
**How to avoid:** Chunk `WriteBatch` into <= 450 operations per batch (e.g., Batch 1: 50 `Restaurants` + `Categories` + `Coupons` + 250 `FoodItems`; Batch 2: remaining `FoodItems` + `AppMeta/catalog_seeded`), and use the `AppMeta/catalog_seeded` write-once guard in `firestore.rules` (or Admin/CLI seeder fallback).

### Pitfall 5: `Double` vs `BigDecimal` Rounding in INR Totals
**What goes wrong:** Floating-point arithmetic yields `₹249.00000000000003` or off-by-1-paisa GST differences between UI and `CheckoutCalculator`.
**How to avoid:** Centralize all currency math in `CheckoutCalculator` using `BigDecimal` with `RoundingMode.HALF_UP` rounded to 2 decimal places (`scale = 2`), exposed as clean `Double` / `Int` values.

## Code Examples

### 1. Firebase BoM 35.2.0 Initialization (Non-KTX)
```kotlin
// Source: firebase.google.com/docs/android/kotlin-migration & PersistentCacheSettings docs
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings

fun provideFirestore(): FirebaseFirestore {
    val db = Firebase.firestore
    db.firestoreSettings = firestoreSettings {
        setLocalCacheSettings(
            persistentCacheSettings {
                setSizeBytes(100L * 1024L * 1024L) // 100 MB Spark-friendly local disk cache
            }
        )
    }
    return db
}
```

### 2. `firestore.rules` Initial Phase 1 Security Baseline
```javascript
// Source: firebase.google.com/docs/firestore/security/rules-fields (Rules v2)
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    function isSignedIn() {
      return request.auth != null;
    }
    function isOwner(uid) {
      return isSignedIn() && request.auth.uid == uid;
    }
    function isNotSeeded() {
      return !exists(/databases/$(database)/documents/AppMeta/catalog_seeded);
    }

    // Write-once seed lock
    match /AppMeta/{docId} {
      allow read: if isSignedIn();
      allow create: if isSignedIn() && docId == 'catalog_seeded' && isNotSeeded();
      allow update, delete: if false;
    }

    // Catalog & Coupons: public/auth read, write-once during initial bootstrap only
    match /Restaurants/{restaurantId} {
      allow read: if true;
      allow create: if isSignedIn() && isNotSeeded();
      allow update, delete: if false;
    }
    match /Categories/{categoryId} {
      allow read: if true;
      allow create: if isSignedIn() && isNotSeeded();
      allow update, delete: if false;
    }
    match /FoodItems/{foodId} {
      allow read: if true;
      allow create: if isSignedIn() && isNotSeeded();
      allow update, delete: if false;
    }
    match /Coupons/{couponId} {
      allow read: if isSignedIn();
      allow create: if isSignedIn() && isNotSeeded();
      allow update, delete: if false;
    }

    // Customer profile: strict role == "CUSTOMER" and immutable role/status
    match /Users/{userId} {
      allow read: if isOwner(userId);
      allow create: if isOwner(userId)
        && request.resource.data.role == 'CUSTOMER'
        && request.resource.data.status == 'ACTIVE';
      allow update: if isOwner(userId)
        && !request.resource.data.diff(resource.data).affectedKeys().hasAny(['role', 'status']);
      allow delete: if isOwner(userId);
    }

    // Customer-owned addresses, carts, favorites, notifications, complaints, reviews
    match /Addresses/{addressId} {
      allow read, delete: if isSignedIn() && resource.data.userId == request.auth.uid;
      allow create: if isSignedIn() && request.resource.data.userId == request.auth.uid;
      allow update: if isSignedIn()
        && resource.data.userId == request.auth.uid
        && request.resource.data.userId == request.auth.uid;
    }
  }
}
```
*(Note: `Orders`, `OrderItems`, `Payments`, `Reviews`, `Notifications`, and `Complaints` rules should also be stubbed in Phase 1 and strictly verified with Firebase Emulator in Phase 5 per `REQUIREMENTS.md` traceability.)*

### 3. `FoodAssetRegistry` Lookup
```kotlin
object FoodAssetRegistry {
    private val cuisineAssets: Map<String, Int> = mapOf(
        "biryani" to R.drawable.cat_biryani,
        "hyderabadi" to R.drawable.cat_biryani,
        "bengali" to R.drawable.cat_bengali,
        "pizzas" to R.drawable.cat_pizza,
        "chinese" to R.drawable.cat_chinese,
        "asian" to R.drawable.cat_chinese,
        "tibetan" to R.drawable.cat_momos,
        "nepalese" to R.drawable.cat_momos,
        "north indian" to R.drawable.cat_north_indian,
        "indian" to R.drawable.cat_north_indian,
        "tandoor" to R.drawable.cat_tandoor,
        "mughlai" to R.drawable.cat_mughlai,
        "south indian" to R.drawable.cat_south_indian,
        "burgers" to R.drawable.cat_burgers,
        "american" to R.drawable.cat_burgers,
        "fast food" to R.drawable.cat_fast_food,
        "bakery" to R.drawable.cat_bakery,
        "desserts" to R.drawable.cat_desserts,
        "ice cream" to R.drawable.cat_ice_cream,
        "waffle" to R.drawable.cat_waffle,
        "beverages" to R.drawable.cat_beverages,
        "thalis" to R.drawable.cat_thali,
        "seafood" to R.drawable.cat_seafood,
        "chaat" to R.drawable.cat_chaat,
        "snacks" to R.drawable.cat_snacks,
        "continental" to R.drawable.cat_continental,
        "italian" to R.drawable.cat_italian,
        "mexican" to R.drawable.cat_mexican,
        "malaysian" to R.drawable.cat_asian,
        "combo" to R.drawable.cat_combo
    )

    @DrawableRes
    fun resolve(assetKey: String?): Int {
        if (assetKey.isNullOrBlank()) return R.drawable.food_placeholder
        val normalized = assetKey.trim().lowercase()
        return cuisineAssets[normalized] ?: R.drawable.food_placeholder
    }
}
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| `firebase-auth-ktx` / `firebase-firestore-ktx` | Main modules (`firebase-auth`, `firebase-firestore`) | July 2025 (BoM `34.0.0+`) `[CITED: firebase.google.com/docs/android/kotlin-migration]` | KTX modules removed from BoM `35.2.0`; use `com.google.firebase.Firebase`. |
| `composeOptions { kotlinCompilerExtensionVersion = "..." }` | `org.jetbrains.kotlin.plugin.compose` Gradle plugin | Kotlin `2.0+` `[CITED: developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler]` | Compose compiler matches Kotlin `2.2.0` automatically. |
| `kapt("androidx.room:room-compiler:...")` | `ksp("androidx.room:room-compiler:...")` | KSP2 / Kotlin `2.x` | Required for Kotlin `2.2+` build speed and Hilt `2.60.1`. |
| `enablePersistence(true)` (deprecated) | `PersistentCacheSettings.newBuilder()` | Firestore Android SDK `25+` `[CITED: firebase.google.com/docs/firestore/manage-data/enable-offline]` | Persistent disk cache (100 MB) is enabled by default via `LocalCacheSettings`. |

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | User has not yet created the Firebase Spark project / `app/google-services.json` `[ASSUMED]` | Summary / Pitfall 1 | Conditional plugin + `FIREBASE_SETUP.md` ensures Phase 1 compiles and unit-tests cleanly either way; live Firestore seeding waits until `google-services.json` is added. |
| A2 | Selecting `compose-bom:2025.12.00` + `compileSdk = 36` (already installed locally) over `STACK.md`'s `2026.11.01` (`compileSdk 37`) is acceptable under `01-CONTEXT.md` agent discretion `[ASSUMED]` | Standard Stack | Zero risk to features; avoids requiring an un-installed API 37 SDK and AGP 9.1.2+ upgrade. |
| A3 | Standard INR checkout constants (`₹29` delivery fee waived at `>= ₹499`, `5%` GST) `[ASSUMED]` | Architecture Patterns | Purely encapsulated in `CheckoutCalculator`; trivially adjustable in one constant object. |

## Open Questions

1. **Firebase Project Creation Timing**
   - **What we know:** `STATE.md:70` notes `Requires Firebase project google-services.json configuration in Phase 1 before live Auth/Firestore integration tests run on device.`
   - **What's unclear:** Whether the user already has a Firebase Spark project ready or will drop `google-services.json` after Phase 1 scaffold.
   - **Recommendation:** Plan Task 1 so `app/build.gradle.kts` cleanly supports `google-services.json` when present (or uses a clearly documented `FIREBASE_SETUP.md` checklist + `checkpoint:human-verify` if live Firebase verification is desired at phase end), while Room + domain tests run unconditionally.

2. **Minimum `compileSdk`: `35` vs `36`**
   - **What we know:** Both `android-35` and `android-36` are installed in `C:\Users\neelo\AppData\Local\Android\Sdk\platforms`, and `AGP 8.13.2` supports both.
   - **Recommendation:** Use `compileSdk = 36`, `targetSdk = 35`, `minSdk = 24` so `compose-bom:2025.12.00` (and AndroidX `activity-compose:1.11.0` compiled against API 36) builds with zero AAR metadata warnings.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|------------|-----------|---------|----------|
| JDK | Gradle / Kotlin / JUnit | ✓ | OpenJDK `21.0.12.1` | — |
| Android SDK | Android compilation | ✓ | `platforms/android-34,35,36`; `build-tools/34.0.0..36.1.0` | Needs `local.properties` (`sdk.dir`) since `ANDROID_HOME` is unset |
| Gradle / AGP Cache | Build system | ✓ | `Gradle 8.13` & `AGP 8.13.2` in `~/.gradle` | Gradle Wrapper `./gradlew.bat` |
| Python + Pillow | Seed CSV extraction & WebP generation | ✓ | `Python 3.14.2`, `Pillow 12.3.0` | — |
| Node.js / `npx` | Firebase Emulator / Rules deploy | ✓ | `Node v24.13.0`, `npx` | `npx firebase-tools` (on demand) |
| Firebase CLI (global) | Rules testing / deploy | ✗ | — | `npx firebase-tools` |
| Android SDK API 37 | `compose-bom:2026.11.01` | ✗ | — | Use `compose-bom:2025.12.00` with `compileSdk = 36` |

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | JUnit `4.13.2` + `kotlinx-coroutines-test:1.10.2` + `turbine:1.2.1` |
| Config file | `app/build.gradle.kts` (`testOptions { unitTests.isIncludeAndroidResources = false }`) — Wave 0 |
| Quick run command | `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.*"` |
| Full suite command | `.\gradlew.bat testDebugUnitTest assembleDebug` |

### Phase Requirements → Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| **FOUND-01** | Project compiles with Compose M3, Hilt, Room, Nav, Firebase BoM | build | `.\gradlew.bat assembleDebug` | ❌ Wave 0 |
| **FOUND-02** | Seed JSON has 50 Siliguri restaurants (45 Open / 5 Closed), 400–500 dishes, valid INR prices & Veg/Non-veg tags | script / unit | `python scripts/verify_seed.py` & `.\gradlew.bat testDebugUnitTest --tests "*CatalogSeed*"` | ❌ Wave 0 |
| **FOUND-03** | `FoodAssetRegistry` resolves all 30 cuisines & fallback to valid `@DrawableRes` without 0/null | unit | `.\gradlew.bat testDebugUnitTest --tests "*FoodAssetRegistryTest"` | ❌ Wave 0 |
| **FOUND-04** | Room `FoodGoDatabase` entities/DAOs compile & KSP generates schema cleanly | build / unit | `.\gradlew.bat kspDebugKotlin testDebugUnitTest` | ❌ Wave 0 |
| **ENG-04** (Domain + Rules) | `OrderStateMachine`, `CheckoutCalculator`, `CouponValidator` enforce transitions, INR math, coupon guards; `firestore.rules` passes syntax check | unit / static | `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.*"` | ❌ Wave 0 |

### Sampling Rate
- **Per task commit:** `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.*"`
- **Per wave merge:** `.\gradlew.bat testDebugUnitTest assembleDebug`
- **Phase gate:** Full suite green + seed JSON verification before `/gsd-verify-work`

### Wave 0 Gaps
- [ ] Whole Android project scaffold (`settings.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/`, `build.gradle.kts`, `app/build.gradle.kts`, `local.properties`)
- [ ] `scripts/generate_zomato_seed.py` & `scripts/generate_food_webp_assets.py` (using local scratch CSVs + Pillow)
- [ ] `app/src/test/java/com/foodgo/app/core/domain/{OrderStateMachineTest,CheckoutCalculatorTest,CouponValidatorTest}.kt`
- [ ] `app/src/test/java/com/foodgo/app/core/assets/FoodAssetRegistryTest.kt` & `CatalogSeedValidationTest.kt`

## Security Domain

### Applicable ASVS Categories
| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | Deferred to Phase 2 (config wired in Phase 1) | Firebase Authentication SDK (no custom password storage) |
| V3 Session Management | Deferred to Phase 2 | Firebase Auth persisted session |
| V4 Access Control | **Yes (`ENG-04`)** | `firestore.rules` Rules v2 enforcing `request.auth.uid == userId`, `role == 'CUSTOMER'`, `!affectedKeys().hasAny(['role', 'status'])`, write-once `AppMeta/catalog_seeded` |
| V5 Input Validation | **Yes (`CheckoutCalculator`, `CouponValidator`, `firestore.rules`)** | Server-side Rules type/value checks + pure-Kotlin domain validation |
| V6 Cryptography | No | No custom crypto or card storage (`GEMINI.md:16`) |

### Known Threat Patterns for Firebase Spark + Android Client
| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Client privilege escalation (`Users/{uid}.role = "ADMIN"`) | Elevation of Privilege | `firestore.rules` locks `create` to `role == 'CUSTOMER'` and blocks `affectedKeys().hasAny(['role', 'status'])` on `update` `[CITED: firebase.google.com/docs/firestore/security/rules-fields]` |
| Catalog / Coupon tampering after seed | Tampering | Write-once `AppMeta/catalog_seeded` lock in `firestore.rules`; `allow update, delete: if false;` on `Restaurants`, `Categories`, `FoodItems`, `Coupons` |
| Reflection-based asset lookup crash / resource shrinking bug | Denial of Service | Static `Map<String, Int>` in `FoodAssetRegistry` with non-null `food_placeholder` fallback |
| Secret leakage (`google-services.json` / `local.properties`) | Information Disclosure | `.gitignore` excludes `local.properties` and optionally real `google-services.json` (provide `google-services.json.template` + setup guide) |

## Sources

### Primary (HIGH confidence)
- `documents/firebase.google.com/docs/android/kotlin-migration` (`firebase-mcp-server`) — Firebase BoM `35.2.0` removal of KTX modules and `com.google.firebase.Firebase` imports.
- `documents/firebase.google.com/support/release-notes/android` (`firebase-mcp-server`) — Firebase BoM `35.2.0`, `firebase-auth:25.0.0`, `firebase-firestore:27.2.0`, `google-services:4.6.0`.
- `documents/firebase.google.com/docs/firestore/security/rules-fields` (`firebase-mcp-server`) — `diff().affectedKeys().hasOnly/hasAny()` patterns.
- `documents/firebase.google.com/docs/firestore/manage-data/enable-offline` & `PersistentCacheSettings` (`firebase-mcp-server`) — `persistentCacheSettings {}` 100 MB default.
- `documents/developer.android.com/blog/posts/jetpack-compose-november-2026-release` & `whats-new-in-the-jetpack-compose-december-release` (`firebase-mcp-server`) — `compose-bom:2026.11.01` requires `compileSdk 37.1`; `compose-bom:2025.12.00` delivers Compose `1.10` + M3 `1.4.0`.
- `documents/developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler` (`firebase-mcp-server`) — `org.jetbrains.kotlin.plugin.compose` plugin setup.
- Local workspace & scratch Zomato CSV inspection (`restaurant.csv`, `food.csv`, `menu.csv`) + local SDK/Gradle inspection (`JDK 21.0.12.1`, `Python 3.14.2`, `Pillow 12.3.0`, `AGP 8.13.2`, `Gradle 8.13`, `android-34/35/36`).

### Secondary (MEDIUM confidence)
- Maven Central / Google Maven WebSearch verification for `room-runtime:2.8.5`, `navigation-compose:2.9.7`, `hilt-android:2.60.1`, `hilt-compiler:2.60.1`, `hilt-navigation-compose:1.3.0`, `kotlinx-serialization-json:1.8.1`, `kotlinx-coroutines-play-services:1.10.2`, `turbine:1.2.1`, `google-services:4.4.4`, `ksp:2.2.0-2.0.2`, `AGP 8.13`.

### Tertiary (LOW confidence)
- None — all dependency versions, SDK requirements, and Zomato dataset joins were verified against official docs or local data inspection.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — verified against official Android/Firebase docs and local cached SDKs/Gradle artifacts
- Architecture: HIGH — aligns with `ARCHITECTURE.md`, `GEMINI.md`, and `01-CONTEXT.md`
- Zomato seed curation: HIGH — empirically tested TF-IDF cuisine matching against actual 1.18M-row `menu.csv` and `food.csv`
- Pitfalls: HIGH — caught real `compose-bom:2026.11.01` vs `compileSdk 37` conflict and `menu.csv` 0-direct-Siliguri-ID quirk before planning

**Research date:** 2026-11-27
**Valid until:** 2026-12-27 (30 days — stable Android/Firebase stack)

---

*Phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog*
*Research completed: 2026-11-27*
*Ready for planning: yes*
