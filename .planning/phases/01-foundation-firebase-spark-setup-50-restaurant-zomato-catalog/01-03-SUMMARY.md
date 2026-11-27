---
phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog
plan: 03
subsystem: database
tags: [room, ksp2, hilt, firestore, write-batch, offline-first, kotlinx-serialization, junit4]

# Dependency graph
requires:
  - phase: 01-01
    provides: Compilable Android Gradle scaffold, starter FoodGoDatabase, Hilt DI modules, FirebaseModule, and FirestoreCollections
  - phase: 01-02
    provides: Bundled app/src/main/assets/zomato_siliguri_seed.json (50 Siliguri restaurants, 450 dishes, 7 coupons) and FoodAssetRegistry
provides:
  - Expanded Room FoodGoDatabase (8 entities, 6 DAOs, exported schema in app/schemas/)
  - Serializable SeedCatalogDto matching zomato_siliguri_seed.json
  - Offline-first CatalogSeeder (Room pre-population with 0 Firestore reads + idempotent <= 450-op Firestore WriteBatch seeder gated by AppMeta/catalog_seeded)
  - Room SSOT CatalogRepository with 6-hour Spark TTL Firestore sync guard
  - Foundation Shell catalog preview showing live seeded counts, local Biryani WebP asset, and guarded Seed Firestore Catalog action
  - Passing FoodAssetRegistryTest (3/3) and CatalogSeedValidationTest (3/3) JVM suites
affects:
  - 01-04-PLAN
  - phase-02
  - phase-03
  - phase-04
  - phase-05

actuals:
  tokens: 18969
  tasks: 3
  commits: 3
  plan_head_before: 512577c91cbcbceb5a8e8294ff213bc15b70ee3c
  plan_head_after: 7d9eb03d67dd63492430804963f5a1db03e499cc

# Tech tracking
tech-stack:
  added: []
  patterns:
    - Room Single Source of Truth (FoodGoDatabase v1 with 8 entities, 6 DAOs, and KSP schema export)
    - Idempotent Spark-safe Firestore WriteBatch chunking (<= 450 ops/batch) with AppMeta/catalog_seeded written in the final batch
    - Mutex-guarded Room transaction pre-population from bundled JSON asset (0 Firestore reads on launch)

key-files:
  created:
    - app/src/main/java/com/foodgo/app/data/local/entity/CatalogEntities.kt
    - app/src/main/java/com/foodgo/app/data/local/entity/UserDataEntities.kt
    - app/src/main/java/com/foodgo/app/data/local/dao/CatalogDaos.kt
    - app/src/main/java/com/foodgo/app/data/local/dao/UserDataDaos.kt
    - app/src/main/java/com/foodgo/app/data/remote/dto/SeedCatalogDto.kt
    - app/src/main/java/com/foodgo/app/data/seed/CatalogSeeder.kt
    - app/src/main/java/com/foodgo/app/data/repository/CatalogRepository.kt
    - app/schemas/com.foodgo.app.data.local.FoodGoDatabase/1.json
    - app/src/test/java/com/foodgo/app/core/assets/FoodAssetRegistryTest.kt
    - app/src/test/java/com/foodgo/app/data/seed/CatalogSeedValidationTest.kt
  modified:
    - app/src/main/java/com/foodgo/app/data/local/FoodGoDatabase.kt
    - app/src/main/java/com/foodgo/app/di/DatabaseModule.kt
    - app/src/main/java/com/foodgo/app/features/foundation/FoundationViewModel.kt
    - app/src/main/java/com/foodgo/app/MainActivity.kt

key-decisions:
  - "Placed AppMeta/catalog_seeded in the final <= 450-op WriteBatch so earlier catalog batches satisfy firestore.rules !exists(catalog_seeded) bootstrap guard"
  - "Enforced 6-hour syncedAtEpochMs TTL and explicit Firestore query limits in CatalogRepository.syncFromFirestoreIfStale to preserve Spark 50k/day read quota"

patterns-established:
  - "Offline-first Room pre-population via CatalogSeeder.ensureLocalSeeded() inside database.withTransaction"
  - "JVM unit validation of bundled JSON seed and static drawable registry without Android emulator overhead"

requirements-completed: [FOUND-02, FOUND-03, FOUND-04]

coverage:
  - id: D1
    description: "Room FoodGoDatabase v1 with 8 entities, 6 DAOs, and KSP schema export compiles cleanly"
    requirement: "FOUND-04"
    verification:
      - kind: integration
        ref: ".\\gradlew.bat kspDebugKotlin --no-daemon -> app/schemas/com.foodgo.app.data.local.FoodGoDatabase/1.json"
        status: pass
    human_judgment: false
  - id: D2
    description: "CatalogSeeder pre-populates Room from bundled zomato_siliguri_seed.json with 0 Firestore reads and chunks Firestore seeding into <= 450-op WriteBatches gated by AppMeta/catalog_seeded"
    requirement: "FOUND-02"
    verification:
      - kind: integration
        ref: ".\\gradlew.bat assembleDebug --no-daemon (BUILD SUCCESSFUL, 0 Kotlin warnings)"
        status: pass
    human_judgment: false
  - id: D3
    description: "FoodAssetRegistryTest (3/3) and CatalogSeedValidationTest (3/3) prove D-01/D-02/D-03 catalog constraints and reflection-free drawable resolution on JVM"
    requirement: "FOUND-03"
    verification:
      - kind: unit
        ref: ".\\gradlew.bat kspDebugKotlin testDebugUnitTest --tests \"*FoodAssetRegistryTest\" --tests \"*CatalogSeedValidationTest\" assembleDebug --no-daemon (6/6 passed; full suite 9/9 passed)"
        status: pass
    human_judgment: false
  - id: D4
    description: "End-to-end live Firestore WriteBatch seeding against an Android device/emulator after app/google-services.json and Firebase Auth sign-in"
    requirement: "FOUND-02"
    verification: []
    human_judgment: true
    rationale: "Requires user-provided app/google-services.json and live Firebase Auth session on a Firebase Spark project"

duration: 7 min
completed: 2026-11-27
status: complete
---

# Phase 1 Plan 3: Room Catalog Schema, Offline Seeder & Verification Summary

**Offline-first Room `FoodGoDatabase` (8 entities, 6 DAOs, exported schema), `CatalogSeeder` (0-read Room pre-population + <= 450-op idempotent Firestore `WriteBatch` seeding), `CatalogRepository` (6h Spark TTL), and passing `FoodAssetRegistryTest` & `CatalogSeedValidationTest` JVM suites**

## Performance

- **Duration:** 7 min
- **Started:** 2026-11-27T13:12:18Z
- **Completed:** 2026-11-27T13:19:14Z
- **Tasks:** 3
- **Files modified:** 14 (10 created, 4 modified)

## Accomplishments
- Expanded `FoodGoDatabase` (version `1`, `exportSchema = true`) with `RestaurantEntity`, `CategoryEntity`, `FoodItemEntity`, `CouponEntity`, `CartItemEntity`, `RecentlyViewedEntity`, `FavoriteEntity`, and `UserPrefsEntity`, plus 6 Hilt-provided DAOs (`UserPrefsDao`, `RestaurantDao`, `FoodItemDao`, `CouponDao`, `CartDao`, `CustomerLocalDao`) and `@Serializable` `SeedCatalogDto` models.
- Implemented `CatalogSeeder` with mutex-guarded `ensureLocalSeeded()` (transactional Room insert from `assets/zomato_siliguri_seed.json`, 0 Firestore reads) and `seedFirestoreIfNeeded()` (1-read `AppMeta/catalog_seeded` check + `<= 450`-op `WriteBatch` commits placing the `catalog_seeded` lock doc in the final batch), alongside Room SSOT `CatalogRepository` enforcing a 6-hour Spark sync TTL.
- Updated `FoundationViewModel` and `MainActivity` to initialize Room on launch, show live Siliguri catalog counts (`50 Siliguri Restaurants | 450 Dishes | 45 Open / 5 Closed`), render a sample `FoodAssetRegistry.resolve("Biryani")` WebP drawable, and expose a Firebase-guarded `Seed Firestore Catalog` button; verified with `FoodAssetRegistryTest` (3/3), `CatalogSeedValidationTest` (3/3), `FoundationSmokeTest` (3/3), and `assembleDebug`.

## Task Commits

Each task was committed atomically:

1. **Task 1: Expand Room FoodGoDatabase with Catalog, Cart, Favorites, RecentlyViewed Entities & DAOs** - `eac6873` (feat)
2. **Task 2: Implement CatalogSeeder (Room Pre-Pop + Idempotent Firestore Batch), CatalogRepository & Shell Preview** - `c28b9e9` (feat)
3. **Task 3: Add FoodAssetRegistryTest & CatalogSeedValidationTest and Run Full Catalog Verification** - `7d9eb03` (test)

## Files Created/Modified
- `app/src/main/java/com/foodgo/app/data/local/entity/CatalogEntities.kt` - Room entities for `restaurants`, `categories`, `food_items`, and `coupons`.
- `app/src/main/java/com/foodgo/app/data/local/entity/UserDataEntities.kt` - Room entities for `cart_items`, `recently_viewed`, and `favorites`.
- `app/src/main/java/com/foodgo/app/data/local/dao/CatalogDaos.kt` - `RestaurantDao`, `FoodItemDao`, and `CouponDao` with reactive `Flow` queries.
- `app/src/main/java/com/foodgo/app/data/local/dao/UserDataDaos.kt` - `CartDao` and `CustomerLocalDao` for local cart, recently viewed, and favorites.
- `app/src/main/java/com/foodgo/app/data/local/FoodGoDatabase.kt` - Expanded v1 RoomDatabase registering all 8 entities and 6 DAOs with schema export enabled.
- `app/src/main/java/com/foodgo/app/di/DatabaseModule.kt` - Hilt providers for `FoodGoDatabase` and all 6 DAOs.
- `app/src/main/java/com/foodgo/app/data/remote/dto/SeedCatalogDto.kt` - `@Serializable` DTOs matching `zomato_siliguri_seed.json`.
- `app/schemas/com.foodgo.app.data.local.FoodGoDatabase/1.json` - KSP-exported Room v1 schema JSON.
- `app/src/main/java/com/foodgo/app/data/seed/CatalogSeeder.kt` - Offline Room pre-populator and idempotent chunked `WriteBatch` Firestore seeder.
- `app/src/main/java/com/foodgo/app/data/repository/CatalogRepository.kt` - Room SSOT repository with 6-hour Spark TTL Firestore sync guard.
- `app/src/main/java/com/foodgo/app/features/foundation/FoundationViewModel.kt` - Initializes local catalog on startup and exposes live catalog counts and Firestore seed trigger.
- `app/src/main/java/com/foodgo/app/MainActivity.kt` - Renders live Room catalog summary card, sample Biryani WebP image via `FoodAssetRegistry`, and guarded seed button.
- `app/src/test/java/com/foodgo/app/core/assets/FoodAssetRegistryTest.kt` - Unit tests for asset key resolution, normalization, and fallback behavior.
- `app/src/test/java/com/foodgo/app/data/seed/CatalogSeedValidationTest.kt` - JVM validation suite enforcing D-01/D-02/D-03 constraints on `zomato_siliguri_seed.json`.

## Decisions Made
- Placed `AppMeta/catalog_seeded` at the end of the write list in `CatalogSeeder.seedFirestoreIfNeeded()` so it commits in the final `<= 450`-op `WriteBatch`, ensuring earlier batches satisfy the `!exists(.../AppMeta/catalog_seeded)` security rule.
- Enforced a 6-hour `syncedAtEpochMs` TTL and bounded `.limit(...)` queries in `CatalogRepository.syncFromFirestoreIfStale()` to stay well within Spark Plan read quotas.
- Used `@param:ApplicationContext` in `CatalogSeeder` to preserve zero-warning Kotlin `2.3.21` compilation.

## Deviations from Plan

None - plan executed as written (minor Kotlin 2.3 `@param:ApplicationContext` annotation target adjustment applied inline during Task 2 before commit to maintain zero compiler warnings).

## Issues Encountered
None.

## User Setup Required

None - no external service configuration required for offline Room catalog execution; live Firestore batch seeding remains gated until `app/google-services.json` and an authenticated Firebase session are present (documented in `FIREBASE_SETUP.md` / `01-USER-SETUP.md`).

## Next Phase Readiness
- Room offline catalog cache, `CatalogSeeder`, `CatalogRepository`, and JVM asset/seed verification suites are complete and passing (`9/9` total unit tests across `FoundationSmokeTest`, `FoodAssetRegistryTest`, and `CatalogSeedValidationTest`).
- Ready for **01-04-PLAN.md** (Pure-Kotlin `core/domain/` validators — `OrderStateMachine`, `CheckoutCalculator`, `CouponValidator` — and `firestore.rules` + unit tests).

---
*Phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog*
*Completed: 2026-11-27*

## Self-Check: PASSED
- All 14 deliverable/modified files verified present on disk (`Missing count: 0`).
- Task commits `eac6873`, `c28b9e9`, and `7d9eb03` verified as `HEAD` ancestors.
- `.\gradlew.bat kspDebugKotlin testDebugUnitTest --tests "*FoodAssetRegistryTest" --tests "*CatalogSeedValidationTest" assembleDebug --no-daemon` passed (6/6 passed), and full `.\gradlew.bat testDebugUnitTest --no-daemon` passed (9/9 passed across `FoundationSmokeTest`, `FoodAssetRegistryTest`, and `CatalogSeedValidationTest`).
