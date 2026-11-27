---
phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog
verified: 2026-11-27T13:32:00Z
status: human_needed
score: 11/12 must-haves verified
covered_files:
  - .gitignore
  - .planning/phases/01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog/01-01-PLAN.md
  - .planning/phases/01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog/01-01-SUMMARY.md
  - .planning/phases/01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog/01-02-PLAN.md
  - .planning/phases/01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog/01-02-SUMMARY.md
  - .planning/phases/01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog/01-03-PLAN.md
  - .planning/phases/01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog/01-03-SUMMARY.md
  - .planning/phases/01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog/01-04-PLAN.md
  - .planning/phases/01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog/01-04-SUMMARY.md
  - FIREBASE_SETUP.md
  - app/build.gradle.kts
  - app/google-services.json.template
  - app/proguard-rules.pro
  - app/schemas/com.foodgo.app.data.local.FoodGoDatabase/1.json
  - app/src/main/AndroidManifest.xml
  - app/src/main/assets/zomato_siliguri_seed.json
  - app/src/main/java/com/foodgo/app/FoodGoApplication.kt
  - app/src/main/java/com/foodgo/app/MainActivity.kt
  - app/src/main/java/com/foodgo/app/core/assets/FoodAssetRegistry.kt
  - app/src/main/java/com/foodgo/app/core/domain/CheckoutCalculator.kt
  - app/src/main/java/com/foodgo/app/core/domain/CouponValidator.kt
  - app/src/main/java/com/foodgo/app/core/domain/CurrencyFormatter.kt
  - app/src/main/java/com/foodgo/app/core/domain/OrderModels.kt
  - app/src/main/java/com/foodgo/app/core/domain/OrderStateMachine.kt
  - app/src/main/java/com/foodgo/app/core/ui/theme/Color.kt
  - app/src/main/java/com/foodgo/app/core/ui/theme/Theme.kt
  - app/src/main/java/com/foodgo/app/core/ui/theme/Type.kt
  - app/src/main/java/com/foodgo/app/data/local/FoodGoDatabase.kt
  - app/src/main/java/com/foodgo/app/data/local/dao/CatalogDaos.kt
  - app/src/main/java/com/foodgo/app/data/local/dao/UserDataDaos.kt
  - app/src/main/java/com/foodgo/app/data/local/dao/UserPrefsDao.kt
  - app/src/main/java/com/foodgo/app/data/local/entity/CatalogEntities.kt
  - app/src/main/java/com/foodgo/app/data/local/entity/UserDataEntities.kt
  - app/src/main/java/com/foodgo/app/data/local/entity/UserPrefsEntity.kt
  - app/src/main/java/com/foodgo/app/data/remote/FirestoreCollections.kt
  - app/src/main/java/com/foodgo/app/data/remote/dto/SeedCatalogDto.kt
  - app/src/main/java/com/foodgo/app/data/repository/CatalogRepository.kt
  - app/src/main/java/com/foodgo/app/data/seed/CatalogSeeder.kt
  - app/src/main/java/com/foodgo/app/di/DatabaseModule.kt
  - app/src/main/java/com/foodgo/app/di/FirebaseModule.kt
  - app/src/main/java/com/foodgo/app/features/foundation/FoundationViewModel.kt
  - app/src/main/res/drawable-nodpi/cat_asian.webp
  - app/src/main/res/drawable-nodpi/cat_bakery.webp
  - app/src/main/res/drawable-nodpi/cat_bengali.webp
  - app/src/main/res/drawable-nodpi/cat_beverages.webp
  - app/src/main/res/drawable-nodpi/cat_biryani.webp
  - app/src/main/res/drawable-nodpi/cat_burgers.webp
  - app/src/main/res/drawable-nodpi/cat_chaat.webp
  - app/src/main/res/drawable-nodpi/cat_chinese.webp
  - app/src/main/res/drawable-nodpi/cat_combo.webp
  - app/src/main/res/drawable-nodpi/cat_continental.webp
  - app/src/main/res/drawable-nodpi/cat_desserts.webp
  - app/src/main/res/drawable-nodpi/cat_fast_food.webp
  - app/src/main/res/drawable-nodpi/cat_ice_cream.webp
  - app/src/main/res/drawable-nodpi/cat_italian.webp
  - app/src/main/res/drawable-nodpi/cat_mexican.webp
  - app/src/main/res/drawable-nodpi/cat_momos.webp
  - app/src/main/res/drawable-nodpi/cat_mughlai.webp
  - app/src/main/res/drawable-nodpi/cat_north_indian.webp
  - app/src/main/res/drawable-nodpi/cat_pizza.webp
  - app/src/main/res/drawable-nodpi/cat_seafood.webp
  - app/src/main/res/drawable-nodpi/cat_snacks.webp
  - app/src/main/res/drawable-nodpi/cat_south_indian.webp
  - app/src/main/res/drawable-nodpi/cat_tandoor.webp
  - app/src/main/res/drawable-nodpi/cat_thali.webp
  - app/src/main/res/drawable-nodpi/cat_waffle.webp
  - app/src/main/res/drawable-nodpi/food_placeholder.webp
  - app/src/main/res/values/strings.xml
  - app/src/test/java/com/foodgo/app/core/assets/FoodAssetRegistryTest.kt
  - app/src/test/java/com/foodgo/app/core/domain/CheckoutCalculatorTest.kt
  - app/src/test/java/com/foodgo/app/core/domain/CouponValidatorTest.kt
  - app/src/test/java/com/foodgo/app/core/domain/OrderStateMachineTest.kt
  - app/src/test/java/com/foodgo/app/data/seed/CatalogSeedValidationTest.kt
  - app/src/test/java/com/foodgo/app/features/foundation/FoundationSmokeTest.kt
  - build.gradle.kts
  - firebase.json
  - firestore.rules
  - gradle.properties
  - gradle/libs.versions.toml
  - gradle/wrapper/gradle-wrapper.jar
  - gradle/wrapper/gradle-wrapper.properties
  - gradlew
  - gradlew.bat
  - scripts/generate_food_webp_assets.py
  - scripts/generate_zomato_seed.py
  - scripts/verify_rules.py
  - scripts/verify_seed.py
  - settings.gradle.kts
covered_digest: "v4:sha256:6b31be9a7fabf4e5eaf0261f6c7715832da0ff994912eca0b83c1b7cfe4978d7"
behavior_unverified: 0
decision_coverage:
  honored: 3
  total: 3
  not_honored: []
human_verification:
  - test: "Complete 01-USER-SETUP.md (create Firebase Spark project, add app/google-services.json, enable Email/Password Auth, create Cloud Firestore in asia-south1, deploy firestore.rules) and run one-tap 'Seed Firestore Catalog' on device/emulator (backstop truth, insufficient_spec)"
    expected: "Foundation banner changes from 'Firebase: Pending google-services.json' to 'Firebase: Ready (Spark)'; after signing in and tapping 'Seed Firestore Catalog', Cloud Firestore receives 50 Restaurants, 93 Categories, 450 FoodItems, 7 Coupons, and AppMeta/catalog_seeded within <= 450-op WriteBatches, and re-tapping reports AlreadySeeded with 1 read."
    why_human: "app/google-services.json is absent (gitignored developer credential); non-inferable backstop truth requiring live Firebase Spark project credentials and Firebase Auth session."
  - test: "Launch app-debug.apk on an Android emulator/device offline, inspect Material 3 FoodGoTheme shell, cycle/select a Siliguri PIN code (734001-734015), and restart the app"
    expected: "Shell displays '50 Siliguri Restaurants | 450 Dishes | 45 Open / 5 Closed', renders local Biryani WebP drawable, and retains the selected Siliguri PIN code across process restarts via Room."
    why_human: "JVM unit tests run with isIncludeAndroidResources = false and cannot render Jetpack Compose Material 3 UI or execute Android SQLite Room persistence."
  - test: "Review the 7 judgment-tier prohibitions (no paid Blaze/Maps/payment SDKs, no raw CSVs in APK, no remote image URLs, idempotent <= 450-op batches, offline startup without network, PAYMENT_FAILED terminal lock, and no permissive/mutable-role firestore.rules)"
    expected: "Confirm non-authoritative verifier audit findings match security and ₹0 budget intent (full Firebase Emulator rules suite runs in Phase 5 hardening)."
    why_human: "Judgment-tier prohibitions require explicit human confirmation at phase checkpoint."
---

# Phase 1: Foundation, Firebase Spark Setup & 50-Restaurant Zomato Catalog Verification Report

**Phase Goal:** Establish the compilable Kotlin/Jetpack Compose/Hilt/Room/Firebase Spark foundation, compressed local drawable asset registry, initial Firestore security rules, and bundled 50-restaurant Zomato seed catalog.
**Verified:** 2026-11-27T13:32:00Z
**Status:** human_needed
**Re-verification:** No — initial verification

> **Note on ROADMAP `mode: mvp`:** `ROADMAP.md` lists `**Mode:** mvp` alongside `**UI hint:** no` and an infrastructure/foundation goal rather than a `As a ... I want ... so that ...` user story. Per orchestrator instructions, Phase 1 is verified goal-backward against the Roadmap Success Criteria, all four `PLAN.md` `must_haves`, `REQUIREMENTS.md`, and `01-USER-SETUP.md`.

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | Android Studio project builds cleanly with Compose Material 3 (`2025.12.00`), Hilt (`2.58`), Room (`2.8.5`), Navigation Compose (`2.9.7`), and Firebase BoM (`35.2.0` non-KTX + 100 MB `PersistentCacheSettings`), with `google-services.json` setup documented and conditionally wired | ✓ VERIFIED | `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` exited 0 (`app/build/outputs/apk/debug/app-debug.apk` = 25.34 MB). `gradle/libs.versions.toml` pins `agp="8.13.2"`, `kotlin="2.3.21"`, `ksp="2.3.14"`, `hilt="2.58"` (aligned for AGP 8.13.2 + BoM 35.2.0 metadata), `room="2.8.5"`, `composeBom="2025.12.00"`, `firebaseBom="35.2.0"`. `app/build.gradle.kts:12-14` conditionally applies `google-services`; `FirebaseModule.kt:26-60` guards with `FirebaseApp.getApps(context)`. `FIREBASE_SETUP.md`, `app/google-services.json.template`, and `01-USER-SETUP.md` exist. |
| 2 | `MainActivity` renders the FoodGo Material 3 shell (`FoodGoTheme`) and reads/writes `UserPrefsEntity` (`activeCity = Siliguri`, PIN `734001..734015`) in Room via Hilt-injected `FoundationViewModel` | ✓ VERIFIED | `MainActivity.kt:56-277` uses `FoodGoTheme`, `hiltViewModel()`, renders city/PIN/catalog cards, and wires `AssistChip`/`FilterChip` to `viewModel.cyclePinCode()` and `viewModel.setActivePinCode(pin)`. `FoundationViewModel.kt:68-164` observes `userPrefsDao.observePrefs()` and calls `userPrefsDao.upsert(...)`. `FoundationSmokeTest` (3/3) verifies defaults and 15 PIN codes. |
| 3 | Curated `app/src/main/assets/zomato_siliguri_seed.json` extracted from Zomato `restaurant.csv` + `menu.csv` + `food.csv` contains 50 Siliguri restaurants (ratings 4.0–4.7, 45 `ACTIVE` / 5 `INACTIVE`, pin codes `734001–734015`), 93 categories, 450 unique cuisine-matched dishes (9 per restaurant), INR prices > 0, `Veg`/`Non-veg` tags, and 7 demo coupons with zero external URLs | ✓ VERIFIED | `python scripts/verify_seed.py` exited 0: `VERIFIED: 50 restaurants (45 ACTIVE / 5 INACTIVE), 93 categories, 450 dishes, 7 coupons, 208.4 KB, 0 external URLs.` `CatalogSeedValidationTest` (3/3) also parsed `zomato_siliguri_seed.json` via `SeedCatalogPayload` and confirmed all D-01/D-02/D-03 constraints. |
| 4 | `FoodAssetRegistry` resolves every cuisine (34 aliases) and dish/restaurant `imageKey` (26 keys) statically to bundled compressed local WebP drawables (`<= 600x400`, `< 50 KB`) in `res/drawable-nodpi/` without reflection, network image URLs, or Cloud Storage | ✓ VERIFIED | 26 `.webp` files in `app/src/main/res/drawable-nodpi/` (`3,956` to `6,106` bytes, all `< 51,200` bytes). `FoodAssetRegistry.kt:12-91` uses static `Map<String, Int>` with `R.drawable.food_placeholder` fallback and zero `getIdentifier`. `FoodAssetRegistryTest` (3/3) passed. |
| 5 | Room `FoodGoDatabase` (v1) compiles with KSP2 schema export and caches `RestaurantEntity`, `CategoryEntity`, `FoodItemEntity`, `CouponEntity`, `CartItemEntity`, `RecentlyViewedEntity`, `FavoriteEntity`, and `UserPrefsEntity` via 6 Hilt-provided DAOs | ✓ VERIFIED | `FoodGoDatabase.kt:20-41` declares all 8 entities and 6 DAOs with `exportSchema = true`. `app/schemas/com.foodgo.app.data.local.FoodGoDatabase/1.json` (562 lines) exports all 8 tables and indices. `DatabaseModule.kt:23-58` provides `FoodGoDatabase` and all 6 DAOs. |
| 6 | `CatalogSeeder.ensureLocalSeeded()` pre-populates Room transactionally from `assets/zomato_siliguri_seed.json` with 0 Firestore reads on startup, and `CatalogRepository.syncFromFirestoreIfStale()` enforces a 6-hour Spark TTL and query limits | ✓ VERIFIED | `CatalogSeeder.kt:44-119` guards with `localSeedMutex` + `database.restaurantDao().count() > 0` and inserts inside `database.withTransaction`. `FoundationViewModel.kt:100-119` calls `catalogRepository.initializeCatalog()` on startup. `CatalogRepository.kt:57-102` enforces `SYNC_TTL_MS = 6h` and `.limit(60/30/500)`. |
| 7 | `CatalogSeeder.seedFirestoreIfNeeded()` idempotently seeds Firestore in chunked `<= 450`-op `WriteBatch` commits only when Firebase is configured, user is signed in, and `AppMeta/catalog_seeded` does not exist | ✓ VERIFIED | `CatalogSeeder.kt:121-241` returns `FirebaseNotConfigured` or `AuthRequired` if missing, performs single `metaRef.get().await()` read, appends `AppMeta/catalog_seeded` at the end of `writes`, and chunks by `MAX_BATCH_OPS = 450` (`batch.commit().await()`). |
| 8 | `[backstop]` When `app/google-services.json` is dropped in and user is signed in, one-tap catalog sync writes 50 Restaurants, Categories, ~450 FoodItems, Coupons, and `AppMeta/catalog_seeded` to Firestore within Spark quotas | ⚠️ `insufficient_spec` (Unverified Backstop — Abstain) | Tagged `verification: backstop` in `01-03-PLAN.md`. `app/google-services.json` is absent (`False`), and no live Firestore integration test or observed device run exists. Abstained per `honest-verifier.md` and routed to Human Verification. |
| 9 | Pure-Kotlin `OrderStateMachine` enforces the 7-step progression, Customer `Order Placed -> Cancelled`, Restaurant `Order Placed -> Rejected`, and blocks `Payment Failed` from entering active progression | ✓ VERIFIED | `OrderStateMachine.kt:7-65` implements `ACTIVE_PROGRESSION`, `TERMINAL_STATES`, `nextSimulatorStep`, `canTransition`, and `isEligibleForReview`. Zero `android.*`/`firebase.*` imports. `OrderStateMachineTest` (6/6) passed freshly. |
| 10 | Pure-Kotlin `CheckoutCalculator` computes itemized INR subtotal, delivery fee (`₹29` waived at `>= ₹499` or `FREE_DELIVERY` coupon), 5% GST tax, coupon discount, and non-negative final total using `BigDecimal` `HALF_UP` precision | ✓ VERIFIED | `CheckoutCalculator.kt:9-80` uses `BigDecimal` `RoundingMode.HALF_UP` (scale 2) with `STANDARD_DELIVERY_FEE = 29.0`, `FREE_DELIVERY_THRESHOLD = 499.0`, `GST_RATE = 0.05`. `CheckoutCalculatorTest` (5/5) passed freshly. |
| 11 | Pure-Kotlin `CouponValidator` enforces active status, expiry timestamp, usage limit, minimum order amount, and max discount cap (`PERCENT`, `FLAT`, `FREE_DELIVERY`) | ✓ VERIFIED | `CouponValidator.kt:9-99` validates `isActive`, `nowEpochMs > expiryEpochMs`, `usedCount >= usageLimit`, `minOrderAmount`, and discount caps using `BigDecimal`. `CouponValidatorTest` (5/5) passed freshly. |
| 12 | `firestore.rules` (Rules v2) enforces customer ownership isolation, immutable `role = CUSTOMER` and `status = ACTIVE` on `Users`, write-once `AppMeta/catalog_seeded` lock on catalog/coupons, and customer-safe order/payment/review/notification rules | ✓ VERIFIED | `firestore.rules` (170 lines) and `firebase.json` verified by `python scripts/verify_rules.py` (17 collections matched against `FirestoreCollections.kt`, all 10 guard clauses present, 0 permissive write rules, separated `OrderItems`/`Payments` `read`/`create`). |

**Score:** 11/12 truths verified (1 abstained `verification: backstop` live-Firestore check -> `human_needed`; 0 `behavior_unverified`)

### Required Artifacts

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `gradle/libs.versions.toml` | Centralized version catalog | ✓ VERIFIED | 62 lines; `agp="8.13.2"`, `kotlin="2.3.21"`, `ksp="2.3.14"`, `composeBom="2025.12.00"`, `firebaseBom="35.2.0"`, `room="2.8.5"`, `hilt="2.58"`, `navigationCompose="2.9.7"` |
| `app/build.gradle.kts` | App module Gradle config (`com.foodgo.app`) | ✓ VERIFIED | 99 lines; conditional `google-services` plugin, KSP2, Compose, Hilt, Room, non-KTX Firebase BoM |
| `app/src/main/java/com/foodgo/app/MainActivity.kt` | Material 3 Compose entry shell | ✓ VERIFIED | 277 lines; `FoodGoTheme`, `hiltViewModel()`, PIN chips, catalog card, local Biryani image, guarded seed button |
| `app/src/main/java/com/foodgo/app/di/FirebaseModule.kt` | Spark-guarded Firebase Hilt providers | ✓ VERIFIED | 61 lines; nullable `FirebaseAuth?`/`FirebaseFirestore?`, 100 MB `persistentCacheSettings` |
| `app/src/main/java/com/foodgo/app/data/remote/FirestoreCollections.kt` | 15 PRD collections + `AppMeta` constants | ✓ VERIFIED | 34 lines; 17 collection constants + `DOC_CATALOG_SEEDED`, `ROLE_CUSTOMER`, `STATUS_ACTIVE/INACTIVE` |
| `scripts/generate_zomato_seed.py` | Deterministic TF-IDF Zomato seed extractor | ✓ VERIFIED | 583 lines; `def main` + TF-IDF exclusivity + majority veg/non-veg vote |
| `scripts/verify_seed.py` | Automated seed integrity verifier | ✓ VERIFIED | 168 lines; asserts 50 restaurants, 45/5 split, 8–10 dishes, 734001–734015, 0 external URLs |
| `app/src/main/assets/zomato_siliguri_seed.json` | Bundled 50-restaurant Siliguri catalog | ✓ VERIFIED | 208.4 KB; 50 restaurants, 93 categories, 450 dishes, 7 coupons |
| `scripts/generate_food_webp_assets.py` | Pillow WebP drawable generator | ✓ VERIFIED | 178 lines; emits 26 `480x320` WebP drawables (`3,956–6,106` bytes) in `res/drawable-nodpi/` |
| `app/src/main/java/com/foodgo/app/core/assets/FoodAssetRegistry.kt` | Reflection-free static asset map | ✓ VERIFIED | 91 lines; 26 canonical keys + 34 cuisine aliases + `food_placeholder` fallback |
| `app/src/main/java/com/foodgo/app/data/local/FoodGoDatabase.kt` | RoomDatabase v1 (8 entities, 6 DAOs) | ✓ VERIFIED | 41 lines; schema exported to `app/schemas/.../1.json` |
| `app/src/main/java/com/foodgo/app/data/seed/CatalogSeeder.kt` | Offline Room + chunked Firestore seeder | ✓ VERIFIED | 254 lines; `ensureLocalSeeded()` + `seedFirestoreIfNeeded()` (`MAX_BATCH_OPS = 450`) |
| `app/src/main/java/com/foodgo/app/data/repository/CatalogRepository.kt` | Room SSOT Flow repository | ✓ VERIFIED | 175 lines; reactive DAOs + 6h Spark TTL `syncFromFirestoreIfStale()` |
| `app/src/test/java/com/foodgo/app/core/assets/FoodAssetRegistryTest.kt` | Asset registry unit tests | ✓ VERIFIED | 48 lines; 3/3 passed |
| `app/src/test/java/com/foodgo/app/data/seed/CatalogSeedValidationTest.kt` | Bundled JSON seed validation tests | ✓ VERIFIED | 130 lines; 3/3 passed |
| `app/src/main/java/com/foodgo/app/core/domain/OrderStateMachine.kt` | Pure-Kotlin 7-step state machine | ✓ VERIFIED | 65 lines; zero `android.*`/`firebase.*` imports |
| `app/src/main/java/com/foodgo/app/core/domain/CheckoutCalculator.kt` | Pure-Kotlin BigDecimal INR calculator | ✓ VERIFIED | 80 lines; zero `android.*`/`firebase.*` imports |
| `app/src/main/java/com/foodgo/app/core/domain/CouponValidator.kt` | Pure-Kotlin coupon validator | ✓ VERIFIED | 99 lines; zero `android.*`/`firebase.*` imports |
| `firestore.rules` | Cloud Firestore Security Rules v2 | ✓ VERIFIED | 170 lines; matches all 17 collections + default-deny catch-all |

**Artifacts:** 19/19 verified (`verify.artifacts` exited 0 on all 4 plans)

### Key Link Verification

| From | To | Via | Status | Details |
|------|----|-----|--------|---------|
| `MainActivity.kt` | `FoundationViewModel.kt` | `hiltViewModel()` collecting `StateFlow<FoundationUiState>` | ✓ WIRED | Line 76 (`hiltViewModel()`), line 78 (`collectAsState()`), lines 151/215/269 invoke actions |
| `FoundationViewModel.kt` | `UserPrefsDao.kt` | Room Flow observation & upsert | ✓ WIRED | Line 69 (`userPrefsDao.observePrefs()`), lines 107–108 & 149–155 (`getPrefs`/`upsert`) |
| `zomato_siliguri_seed.json` | `FoodAssetRegistry.kt` | Every `imageKey` resolves to a bundled WebP drawable | ✓ WIRED | Verified by `verify_seed.py` & `CatalogSeedValidationTest` lines 60–64 & 102–106 |
| `CatalogSeeder.kt` | `zomato_siliguri_seed.json` | `Json.decodeFromString` loading bundled seed | ✓ WIRED | Lines 243–248 (`context.assets.open(SEED_ASSET_NAME)`) into Room & Firestore |
| `FoundationViewModel.kt` | `CatalogRepository.kt` | `initializeCatalog()` + `observeRestaurants()` | ✓ WIRED | Lines 70 & 115; UI renders live `restaurantCount`, `dishCount`, open/closed counts |
| `CheckoutCalculator.kt` | `CouponValidator.kt` | Applies validated `CouponValidationResult` to breakdown | ✓ WIRED | Lines 48–59 (`CouponValidator.validate(...)`) |

**Wiring:** 6/6 connections verified (`verify.key-links` exited 0 on all 4 plans)

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
|----------|---------------|--------|--------------------|--------|
| `MainActivity.kt` / `FoundationViewModel.kt` | `state.activeCity`, `state.activePinCode` | `UserPrefsDao.observePrefs()` (Room `user_prefs`) | Yes (`ensureDefaultPrefs()` + `setActivePinCode()`) | ✓ FLOWING |
| `MainActivity.kt` / `FoundationViewModel.kt` | `state.restaurantCount`, `state.dishCount`, `state.sampleRestaurant` | `CatalogRepository.observeRestaurants()` + `getFoodItemCount()` seeded from `zomato_siliguri_seed.json` | Yes (50 Siliguri restaurants, 450 dishes) | ✓ FLOWING |
| `MainActivity.kt` | Sample Biryani drawable | `FoodAssetRegistry.resolve("Biryani")` -> `R.drawable.cat_biryani` | Yes (bundled 480x320 WebP) | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
|----------|---------|--------|--------|
| Full JVM Unit Test Suite (fresh rerun) | `.\gradlew.bat testDebugUnitTest --rerun-tasks --no-daemon` | `BUILD SUCCESSFUL in 1m 34s`; 25/25 tests passed, 0 failures, 0 skipped, 0 errors across 6 test classes | ✓ PASS |
| Debug APK Assembly & Unit Tests | `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` | `BUILD SUCCESSFUL in 26s`; `app-debug.apk` (25.34 MB) built cleanly | ✓ PASS |
| Bundled Zomato Seed Integrity | `python scripts/verify_seed.py` | `VERIFIED: 50 restaurants (45 ACTIVE / 5 INACTIVE), 93 categories, 450 dishes, 7 coupons, 208.4 KB, 0 external URLs.` | ✓ PASS |
| Firestore Security Rules Static Guard | `python scripts/verify_rules.py` | `VERIFIED firestore.rules: 17 collections matched, all 10 guard clauses present, 0 permissive write rules.` | ✓ PASS |
| Compressed WebP Drawable Audit | `python -c "import os, glob; files=sorted(glob.glob('app/src/main/res/drawable-nodpi/*.webp')); ..."` | `WebP count: 26 max bytes: 6106 min bytes: 3956` (all `< 51200` bytes) | ✓ PASS |

### Test Quality Audit

| Test File | Linked Req | Active | Skipped | Circular | Assertion Level | Verdict |
|-----------|------------|--------|---------|----------|-----------------|---------|
| `FoundationSmokeTest.kt` | `FOUND-01` | 3 | 0 | No | Value (`assertEquals`/`assertTrue`/`assertFalse`) | ✓ PASS |
| `FoodAssetRegistryTest.kt` | `FOUND-03` | 3 | 0 | No | Value (`assertNotEquals(0, ...)` / exact `@DrawableRes`) | ✓ PASS |
| `CatalogSeedValidationTest.kt` | `FOUND-02` | 3 | 0 | No (reads bundled asset) | Value/Behavioral (50 rests, 45/5, 8–10 dishes, pins, coupons) | ✓ PASS |
| `OrderStateMachineTest.kt` | `ENG-04` | 6 | 0 | No | Behavioral (7-step chain, role boundaries, terminal locks) | ✓ PASS |
| `CheckoutCalculatorTest.kt` | `ENG-04` | 5 | 0 | No | Value (BigDecimal INR math, ₹499 boundary, formatter) | ✓ PASS |
| `CouponValidatorTest.kt` | `ENG-04` | 5 | 0 | No | Value/Boundary (inactive, expiry, usage limit, min order, caps) | ✓ PASS |

**Disabled tests on requirements:** 0
**Circular patterns detected:** 0
**Insufficient assertions:** 0

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
|-------------|-------------|-------------|--------|----------|
| `FOUND-01` | `01-01-PLAN.md` | Android project configured with Kotlin, Compose M3, Hilt, Room, Navigation Compose, and Firebase Spark (`google-services.json` setup & integration) | ? NEEDS HUMAN | Gradle/APK build + FirebaseModule + docs verified; live `app/google-services.json` setup & on-device Firebase wiring awaits developer credentials (`01-USER-SETUP.md`) |
| `FOUND-02` | `01-02-PLAN.md`, `01-03-PLAN.md` | Curated 50 direct Zomato restaurants with `menu.csv` + `food.csv` dishes bundled as seed asset and idempotently seeded into Cloud Firestore | ? NEEDS HUMAN | `zomato_siliguri_seed.json` (50/450/7) + `CatalogSeeder` verified locally; live Firestore `WriteBatch` seeding (`verification: backstop`) requires `app/google-services.json` + signed-in session |
| `FOUND-03` | `01-02-PLAN.md`, `01-03-PLAN.md` | Compressed local drawable assets mapped via `FoodAssetRegistry` (zero Cloud Storage) | ✓ SATISFIED | 26 WebP files (`<= 6,106` bytes) + `FoodAssetRegistry` + `FoodAssetRegistryTest` (3/3) |
| `FOUND-04` | `01-03-PLAN.md` | Room database caches 50 restaurants, menus, recently viewed, user prefs, and local cart with offline/reconnect sync | ✓ SATISFIED | `FoodGoDatabase` (8 entities, 6 DAOs, exported schema `1.json`), `CatalogSeeder.ensureLocalSeeded()`, `CatalogRepository` (6h TTL) |
| `ENG-04` | `01-04-PLAN.md` | Cloud Firestore Security Rules enforce customer ownership isolation, read-only catalog/coupons, immutable `role`, valid order transitions, and Spark read discipline | ✓ SATISFIED | `firestore.rules` + `verify_rules.py` + `OrderStateMachineTest` (6/6) + `CheckoutCalculatorTest` (5/5) + `CouponValidatorTest` (5/5) (live Emulator suite scheduled for Phase 5 hardening) |

**Orphaned requirements:** None (`FOUND-01`, `FOUND-02`, `FOUND-03`, `FOUND-04`, `ENG-04` all claimed and accounted for).

### Decision Coverage

`check.decision-coverage-verify` output:
`All trackable CONTEXT.md decisions are honored by shipped artifacts.` (`3/3` honored: `D-01`, `D-02`, `D-03`; `0` not honored).

### Prohibitions Audit (Judgment-Tier — Non-Authoritative LLM Check; Human Confirmation Recommended)

All 7 `must_haves.prohibitions` (`verification: judgment`) were checked against the codebase with 0 violations found:
1. `FOUND-01` — No paid Firebase Blaze/Cloud Functions/Cloud Storage/Google Maps/payment SDKs in `libs.versions.toml` or `app/build.gradle.kts` (`unverified-prohibition — human review recommended`).
2. `FOUND-02` — No raw Zomato CSVs bundled in `app/src/main/assets/` (`zomato_siliguri_seed.json` only) and real Siliguri Zomato entries preserved (`unverified-prohibition — human review recommended`).
3. `FOUND-03` — Zero `http://`/`https://` image URLs or Cloud Storage references in `FoodAssetRegistry.kt` or `zomato_siliguri_seed.json` (`unverified-prohibition — human review recommended`).
4. `FOUND-02` — `CatalogSeeder.seedFirestoreIfNeeded()` gates on `AppMeta/catalog_seeded` (1 read), runs only on manual trigger, and chunks batches at `MAX_BATCH_OPS = 450` (`unverified-prohibition — human review recommended`).
5. `FOUND-04` — `FoundationViewModel` initializes catalog from local bundled JSON via `CatalogSeeder.ensureLocalSeeded()` with 0 startup network calls (`unverified-prohibition — human review recommended`).
6. `ENG-04` — `OrderStateMachine.canTransition` and `firestore.rules` (`Orders` update rule) block `PAYMENT_FAILED` / `'Payment Failed'` from transitioning to active fulfillment states (`unverified-prohibition — human review recommended`).
7. `ENG-04` — `firestore.rules` contains 0 permissive authenticated wildcard writes, locks `Users` create to `role == 'CUSTOMER'` & `status == 'ACTIVE'`, and blocks updates to `['role', 'status']` (`unverified-prohibition — human review recommended`).

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
|------|------|---------|----------|--------|
| — | — | None found (`0` `TBD`/`FIXME`/`XXX`/`TODO`/`HACK`, `0` `@Ignore`, `0` `getIdentifier`, `0` `android.*`/`firebase.*` imports in `core/domain/`) | — | Clean baseline |

**Anti-patterns:** 0 found (0 blockers, 0 warnings)

### Human Verification Required

### 1. Live Firebase Spark Project & Idempotent Firestore Seeding (`01-USER-SETUP.md` / Backstop Truth)
**Test:** Follow `01-USER-SETUP.md` and `FIREBASE_SETUP.md`: create a Spark Plan Firebase project, register `com.foodgo.app`, place `app/google-services.json`, enable Email/Password Auth, create Cloud Firestore in `asia-south1`, deploy `firestore.rules`, rebuild (`.\gradlew.bat assembleDebug`), sign in, and tap **Seed Firestore Catalog**.
**Expected:** App banner updates from `Firebase: Pending google-services.json` to `Firebase: Ready (Spark)`. Firestore receives 50 `Restaurants`, 93 `Categories`, 450 `FoodItems`, 7 `Coupons`, and `AppMeta/catalog_seeded` in `<= 450`-op `WriteBatch` commits; tapping again reports `AlreadySeeded` with 1 read.
**Why human:** `app/google-services.json` is an un-committed developer credential (`False` in workspace), and the backstop truth (`verification: backstop`) requires live Firebase Spark execution.

### 2. On-Device Material 3 Shell & Offline Room Persistence Check
**Test:** Install `app/build/outputs/apk/debug/app-debug.apk` on an Android emulator or physical device with network disabled, inspect the UI, select a different Siliguri PIN code (`734001`–`734015`), and force-stop/relaunch the app.
**Expected:** Screen renders `FoodGoTheme`, displays `50 Siliguri Restaurants | 450 Dishes | 45 Open / 5 Closed`, displays the local Biryani WebP card, and retains the selected PIN code across app restarts.
**Why human:** JVM unit tests (`isIncludeAndroidResources = false`) do not render Compose UI or execute Android SQLite Room transactions.

### 3. Judgment-Tier Prohibitions Confirmation
**Test:** Confirm the 7 judgment-tier prohibitions audited above (zero paid Blaze/Maps/payment dependencies, zero raw CSVs/HTTP URLs in assets, `<= 450`-op idempotent seeding, offline startup, `PAYMENT_FAILED` terminal lock, and `firestore.rules` immutability).
**Expected:** Human sign-off on prohibition compliance before closing Phase 1 UAT (live Firebase Emulator rules suite runs in Phase 5 hardening).
**Why human:** Judgment-tier prohibitions require explicit human confirmation at phase checkpoint.

### Gaps Summary

**No automated code or build gaps found.** All 25 JVM unit tests (fresh `--rerun-tasks`), debug APK compilation (`app-debug.apk`), `verify_seed.py`, `verify_rules.py`, 26-WebP size check, artifact checks, key-link checks, and decision-coverage checks passed. Overall status is `human_needed` solely because `app/google-services.json` is not yet configured in the workspace (documented in `01-USER-SETUP.md`), leaving the `verification: backstop` live Firestore seeding check and on-device Compose/Room verification for human execution.

---

_Verified: 2026-11-27T13:32:00Z_
_Verifier: the agent (gsd-verifier)_
