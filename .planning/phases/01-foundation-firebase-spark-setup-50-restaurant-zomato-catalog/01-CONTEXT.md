# Phase 1: Foundation, Firebase Spark Setup & 50-Restaurant Zomato Catalog - Context

**Gathered:** 2026-11-27
**Status:** Ready for planning

<domain>
## Phase Boundary

Phase 1 delivers the compilable Kotlin + Jetpack Compose + Material 3 + Hilt + Room + Firebase Spark Android project foundation, compressed local drawable `FoodAssetRegistry`, pure-Kotlin domain validators (`OrderStateMachine`, `CheckoutCalculator`, `CouponValidator`), initial `firestore.rules`, and a bundled 50-restaurant Siliguri Zomato seed catalog (`restaurant.csv` + `menu.csv` + `food.csv`). Customer UI flows (Auth, Discovery, Cart, Tracking) belong to Phases 2–5.

</domain>

<decisions>
## Implementation Decisions

### 50-Restaurant Selection & Menus
- **D-01:** Select **50 top-rated Siliguri restaurants** directly from Zomato's `restaurant.csv` (`ShaikhBorhanUddin/Zomato-Data-Analysis`), preserving real restaurant names, numeric Zomato ratings, rating counts, cuisines, cost-for-two, and Siliguri street addresses — **Reversibility:** costly — changing the 50 restaurant IDs after Firestore seeding requires re-seeding `Restaurants` and `FoodItems`.
- **D-02:** Populate each of the 50 Siliguri restaurants with **8–10 curated dishes (~450 total food items)** drawn from Zomato `food.csv` + `menu.csv` matched by the restaurant's exact cuisines, keeping real INR dish prices and `Veg`/`Non-veg` classifications while minimizing Spark Plan reads/writes — **Reversibility:** costly — requires regenerating the bundled seed asset and re-seeding Firestore.
- **D-03:** Configure serviceability across all 50 Siliguri restaurants to serve **Siliguri** (`city = "Siliguri"` + Siliguri pin codes `734001–734015`), retaining individual Siliguri locality tags, and set **45 Open / 5 Closed** availability so discovery filters and closed-restaurant checkout guards can both be demonstrated.

### the agent's Discretion
- **Firebase Setup & Seeding Trigger:** Standard Android `google-services.json` integration docs + idempotent first-run/one-tap catalog seeding when Firestore `Restaurants` collection is empty.
- **Local Food & Restaurant Drawables:** Curated compressed WebP/vector category & dish drawables in `res/drawable-nodpi/` mapped via `FoodAssetRegistry` with zero external image URLs.
- **App Identity, SDK & Pricing Constants:** Package `com.foodgo.app`, `minSdk 24` / `compileSdk 35`, clean Material 3 Indian food-tech color tokens, standard INR delivery fee + 5% GST rules in `CheckoutCalculator`.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Project & Planning Specs
- `.planning/PROJECT.md` — Core value, Customer-only scope, ₹0 Firebase Spark Plan constraints, key architectural decisions
- `.planning/REQUIREMENTS.md` — `FOUND-01`..`FOUND-04` and `ENG-04` acceptance criteria
- `.planning/ROADMAP.md` — Phase 1 goal, dependencies, and success criteria
- `.planning/research/STACK.md` — Pinned library versions (Compose BOM `2026.11.01`, Firebase BoM `35.2.0`, Room `2.8.x`, Hilt `2.60.1`, Navigation Compose `2.9.x`)
- `.planning/research/ARCHITECTURE.md` — Package layout, `FoodAssetRegistry`, Room + Firestore SSOT, domain validators, 15-collection schema
- `.planning/research/PITFALLS.md` — Spark Plan quota guardrails and `firestore.rules` hardening rules

### External Source Data (Scratch Extraction)
- `C:/Users/neelo/.gemini/antigravity/brain/13bbb1dc-ba77-48e3-bf5d-ae5028291cbf/scratch/zomato/restaurant.csv` — Source of 258 Siliguri Zomato restaurants (133 rated)
- `C:/Users/neelo/.gemini/antigravity/brain/13bbb1dc-ba77-48e3-bf5d-ae5028291cbf/scratch/zomato/food.csv` — Source of 371,561 dish names and `Veg`/`Non-veg` tags
- `C:/Users/neelo/.gemini/antigravity/brain/13bbb1dc-ba77-48e3-bf5d-ae5028291cbf/scratch/zomato/menu.csv` — Source of 1.18M cuisine-tagged INR dish prices

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- None in workspace yet — greenfield Android repository (`PTA` contains `.planning/` and `GEMINI.md` only).
- Raw Zomato dataset CSVs are already downloaded and verified in the session scratch folder for deterministic seed JSON generation.

### Established Patterns
- Pure-Kotlin `core/domain/` package for `OrderStateMachine`, `CheckoutCalculator`, and `CouponValidator` so business rules are unit-tested without Android/Firebase dependencies.
- Bundled local assets only (`FoodAssetRegistry`), zero Firebase Cloud Storage or Cloud Functions.

### Integration Points
- Phase 2–5 feature modules will consume `Restaurants` / `FoodItems` / `Coupons` via Room DAOs and Firestore repositories established in Phase 1.

</code_context>

<specifics>
## Specific Ideas

- Use **50 top-rated Siliguri restaurants** specifically (selected from the 133 rated Siliguri restaurants in Zomato `restaurant.csv`) with cuisine-matched real Zomato dishes and INR prices (`8–10` dishes per restaurant).
- Keep **45 Open / 5 Closed** restaurants serving Siliguri pin codes `734001–734015` so normal Siliguri orders succeed while availability filters and out-of-area warnings are still testable.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within phase scope.

</deferred>

---

*Phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog*
*Context gathered: 2026-11-27*
