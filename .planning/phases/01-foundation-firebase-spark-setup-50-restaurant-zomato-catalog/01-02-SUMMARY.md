---
phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog
plan: 02
subsystem: database
tags: [zomato-seed, tf-idf, python, pillow, webp, drawable-assets, android-resources]

# Dependency graph
requires:
  - phase: 01-01
    provides: Compilable Android Gradle scaffold (com.foodgo.app), Material 3 palette, and assets/res directory layout
provides:
  - Deterministic TF-IDF Siliguri Zomato seed generator (scripts/generate_zomato_seed.py) and integrity verifier (scripts/verify_seed.py)
  - Bundled app/src/main/assets/zomato_siliguri_seed.json (50 Siliguri restaurants, 93 categories, 450 dishes, 7 demo coupons)
  - Pillow WebP generator (scripts/generate_food_webp_assets.py) and 26 compressed local WebP drawables (< 6.2 KB each) in res/drawable-nodpi/
  - Static reflection-free FoodAssetRegistry mapping 26 asset keys and 34 Siliguri cuisine aliases with R.drawable.food_placeholder fallback
affects:
  - 01-03-PLAN
  - 01-04-PLAN
  - phase-03
  - phase-04

actuals:
  tokens: 63239
  tasks: 2
  commits: 2
  plan_head_before: 2d5d02377b6d3df027babf8410720a7488a062d9
  plan_head_after: f5ae5da86e3b2a4c07fc92dcbc8410de2b499d24

# Tech tracking
tech-stack:
  added:
    - Python 3.14.2 + Pillow 12.3.0 (build-time seed curation & WebP asset generation)
  patterns:
    - TF-IDF cuisine exclusivity scoring ((cuisine_count^2) / global_count) with majority veg/non-veg vote + keyword safety overrides
    - Zero-reflection static Map<String, @DrawableRes Int> in FoodAssetRegistry with food_placeholder fallback

key-files:
  created:
    - scripts/generate_zomato_seed.py
    - scripts/verify_seed.py
    - scripts/generate_food_webp_assets.py
    - app/src/main/assets/zomato_siliguri_seed.json
    - app/src/main/java/com/foodgo/app/core/assets/FoodAssetRegistry.kt
    - app/src/main/res/drawable-nodpi/cat_biryani.webp
    - app/src/main/res/drawable-nodpi/cat_bengali.webp
    - app/src/main/res/drawable-nodpi/cat_pizza.webp
    - app/src/main/res/drawable-nodpi/cat_chinese.webp
    - app/src/main/res/drawable-nodpi/cat_momos.webp
    - app/src/main/res/drawable-nodpi/cat_north_indian.webp
    - app/src/main/res/drawable-nodpi/cat_tandoor.webp
    - app/src/main/res/drawable-nodpi/cat_mughlai.webp
    - app/src/main/res/drawable-nodpi/cat_south_indian.webp
    - app/src/main/res/drawable-nodpi/cat_burgers.webp
    - app/src/main/res/drawable-nodpi/cat_fast_food.webp
    - app/src/main/res/drawable-nodpi/cat_bakery.webp
    - app/src/main/res/drawable-nodpi/cat_desserts.webp
    - app/src/main/res/drawable-nodpi/cat_ice_cream.webp
    - app/src/main/res/drawable-nodpi/cat_waffle.webp
    - app/src/main/res/drawable-nodpi/cat_beverages.webp
    - app/src/main/res/drawable-nodpi/cat_thali.webp
    - app/src/main/res/drawable-nodpi/cat_seafood.webp
    - app/src/main/res/drawable-nodpi/cat_chaat.webp
    - app/src/main/res/drawable-nodpi/cat_snacks.webp
    - app/src/main/res/drawable-nodpi/cat_continental.webp
    - app/src/main/res/drawable-nodpi/cat_italian.webp
    - app/src/main/res/drawable-nodpi/cat_mexican.webp
    - app/src/main/res/drawable-nodpi/cat_asian.webp
    - app/src/main/res/drawable-nodpi/cat_combo.webp
    - app/src/main/res/drawable-nodpi/food_placeholder.webp
  modified: []

key-decisions:
  - "Mapped all 30 top-50 Siliguri cuisines across 25 distinct cat_* WebP drawables (routing Asian/Malaysian to cat_asian and Tibetan/Nepalese to cat_momos) plus food_placeholder so every bundled drawable is actively referenced"
  - "Filtered non-dish packaging/condiment noise (e.g., sauce bottles, carry bags, cutlery) during TF-IDF menu extraction so every restaurant receives 9 authentic unique dishes (450 total)"

patterns-established:
  - "Deterministic Zomato curation pipeline: raw 130 MB CSVs stay external in scratch; only verified 208.4 KB zomato_siliguri_seed.json ships in APK assets"
  - "All restaurant and food item imageKeys use static cat_* keys resolved through FoodAssetRegistry.resolve() with zero external URLs or reflection"

requirements-completed: [FOUND-02, FOUND-03]

coverage:
  - id: D1
    description: "Bundled zomato_siliguri_seed.json contains 50 top-rated Siliguri Zomato restaurants (45 ACTIVE / 5 INACTIVE, ratings 4.0-4.7, pin codes 734001-734015), 93 categories, 450 unique cuisine-matched dishes, and 7 demo coupons with zero external URLs"
    requirement: "FOUND-02"
    verification:
      - kind: integration
        ref: "python scripts/verify_seed.py -> VERIFIED: 50 restaurants (45 ACTIVE / 5 INACTIVE), 93 categories, 450 dishes, 7 coupons, 208.4 KB, 0 external URLs"
        status: pass
    human_judgment: false
  - id: D2
    description: "26 compressed 480x320 WebP drawables (< 6.2 KB each) in app/src/main/res/drawable-nodpi/ compiled cleanly and mapped statically via FoodAssetRegistry without reflection"
    requirement: "FOUND-03"
    verification:
      - kind: integration
        ref: "python 26-WebP size check (< 51200 bytes) + .\\gradlew.bat assembleDebug --no-daemon (BUILD SUCCESSFUL)"
        status: pass
    human_judgment: false

duration: 5 min
completed: 2026-11-27
status: complete
---

# Phase 1 Plan 2: 50-Restaurant Siliguri Zomato Catalog & Local WebP Asset Pipeline Summary

**Deterministic TF-IDF curation of 50 real Siliguri Zomato restaurants and 450 cuisine-matched INR dishes in `zomato_siliguri_seed.json` (208.4 KB), paired with 26 compressed 480x320 WebP drawables and reflection-free `FoodAssetRegistry`**

## Performance

- **Duration:** 5 min
- **Started:** 2026-11-27T13:04:34Z
- **Completed:** 2026-11-27T13:10:02Z
- **Tasks:** 2
- **Files modified:** 31 created

## Accomplishments
- Extracted the top 50 rated Siliguri restaurants (`4.7` down to `4.0`) from Zomato `restaurant.csv` via `scripts/generate_zomato_seed.py`, preserving real names, rating counts, cost-for-two, addresses, extracted Siliguri localities, `734001`–`734015` service pin codes, and an exact `45 ACTIVE / 5 INACTIVE` split (indices 4, 14, 24, 34, 44).
- Curated 9 unique cuisine-matched dishes per restaurant (450 total dishes across 93 categories) from `food.csv` + `menu.csv` using TF-IDF exclusivity scoring `(cuisine_count^2) / global_count`, median valid INR prices, majority `Veg`/`Non-veg` consensus with non-veg keyword safety overrides, and 7 demo coupons (`WELCOME50`, `SILIGURI20`, `FLAT75`, `FREEDEL`, `FEAST150`, `EXPIRED10`, `MAXEDOUT`).
- Generated 26 compressed `480x320` WebP culinary illustration drawables (`max = 6,106` bytes, well under the 50 KB limit) via `scripts/generate_food_webp_assets.py` in `app/src/main/res/drawable-nodpi/`, wired statically via `FoodAssetRegistry.kt` (`resolve`, `allKeys`) and verified with `.\gradlew.bat assembleDebug --no-daemon`.

## Task Commits

Each task was committed atomically:

1. **Task 1: Curate 50 Siliguri Zomato Restaurants & ~450 Cuisine-Matched Dishes via TF-IDF Seed Pipeline** - `44d0397` (feat)
2. **Task 2: Generate Compressed Local WebP Drawables & Reflection-Free FoodAssetRegistry** - `f5ae5da` (feat)

## Files Created/Modified
- `scripts/generate_zomato_seed.py` - Deterministic TF-IDF Zomato Siliguri seed extractor (`restaurant.csv`, `food.csv`, `menu.csv`).
- `scripts/verify_seed.py` - Automated integrity checker enforcing D-01, D-02, D-03, asset-key parity, and zero external URLs.
- `app/src/main/assets/zomato_siliguri_seed.json` - Bundled 208.4 KB JSON catalog (50 Siliguri restaurants, 93 categories, 450 dishes, 7 coupons).
- `scripts/generate_food_webp_assets.py` - Pillow `12.3.0` generator creating 26 `480x320` WebP drawables (`quality=80`).
- `app/src/main/res/drawable-nodpi/*.webp` - 26 compressed local WebP category and placeholder drawables (`<= 6,106` bytes each).
- `app/src/main/java/com/foodgo/app/core/assets/FoodAssetRegistry.kt` - Static reflection-free `Map<String, Int>` mapping all 26 asset keys and 34 cuisine aliases with `R.drawable.food_placeholder` fallback.

## Decisions Made
- Filtered obvious non-dish condiment/packaging rows (e.g., sauce bottles, carry bags, cutlery) during TF-IDF ranking so every restaurant menu contains 9 genuine dishes.
- Mapped all 30 distinct Siliguri cuisines across the 25 `cat_*` drawables (including `asian`/`malaysian` -> `cat_asian` and `tibetan`/`nepalese` -> `cat_momos`) so all 26 WebP assets are actively used and testable.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered
None.

## User Setup Required

None - no external service configuration required for this plan.

## Next Phase Readiness
- `app/src/main/assets/zomato_siliguri_seed.json` and `FoodAssetRegistry.kt` are verified and compiled into `app-debug.apk`.
- `FOUND-02` and `FOUND-03` remain `Pending` in `.planning/REQUIREMENTS.md` per the shared-ID gate (`requirements.ready-ids` reported both blocked until `01-03-PLAN.md` completes).
- Ready for **01-03-PLAN.md** (Room `FoodGoDatabase` catalog schema, offline seed pre-population, idempotent Firestore `WriteBatch` seeder, and JVM unit tests).

---
*Phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog*
*Completed: 2026-11-27*

## Self-Check: PASSED
- All 31 deliverable files verified present on disk (`Missing: []`).
- Task commits `44d0397` and `f5ae5da` verified in git history (`HEAD` ancestors).
- `python scripts/verify_seed.py`, 26-WebP size check (`max=6106 bytes < 51200`), and `.\gradlew.bat assembleDebug --no-daemon` (`BUILD SUCCESSFUL`) all exited 0.
