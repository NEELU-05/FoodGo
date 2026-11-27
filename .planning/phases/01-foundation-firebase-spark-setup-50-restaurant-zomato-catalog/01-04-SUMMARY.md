---
phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog
plan: 04
subsystem: domain-security
tags: [kotlin, junit4, bigdecimal, state-machine, firestore-rules, spark-plan]

# Dependency graph
requires:
  - phase: 01-01
    provides: FirestoreCollections canonical 15-collection + AppMeta constants and Gradle JUnit4 setup
  - phase: 01-03
    provides: SeedCatalogDto coupon schema and Room catalog entities
provides:
  - Pure-Kotlin OrderModels, OrderStateMachine, CouponValidator, CheckoutCalculator, and CurrencyFormatter (zero android.*/firebase.* imports)
  - JVM unit test suite (OrderStateMachineTest, CouponValidatorTest, CheckoutCalculatorTest — 16/16 passing)
  - Hardened Cloud Firestore Security Rules v2 (firestore.rules), firebase.json, and scripts/verify_rules.py guard verifier
affects:
  - phase-02
  - phase-03
  - phase-04
  - phase-05

actuals:
  tokens: 9508
  tasks: 2
  commits: 3
  plan_head_before: 24ae9c67ff795e3b6fb16b418388203232c0f027
  plan_head_after: bee7a14fe192a9a03b5c30e54307ff497f3e7f2e

# Tech tracking
tech-stack:
  added: []
  patterns:
    - Pure-Kotlin core/domain validators using java.math.BigDecimal RoundingMode.HALF_UP (scale 2)
    - Firestore Rules v2 ownership isolation with write-once AppMeta/catalog_seeded bootstrap lock and diff().affectedKeys() immutability

key-files:
  created:
    - app/src/main/java/com/foodgo/app/core/domain/OrderModels.kt
    - app/src/main/java/com/foodgo/app/core/domain/OrderStateMachine.kt
    - app/src/main/java/com/foodgo/app/core/domain/CouponValidator.kt
    - app/src/main/java/com/foodgo/app/core/domain/CheckoutCalculator.kt
    - app/src/main/java/com/foodgo/app/core/domain/CurrencyFormatter.kt
    - app/src/test/java/com/foodgo/app/core/domain/OrderStateMachineTest.kt
    - app/src/test/java/com/foodgo/app/core/domain/CouponValidatorTest.kt
    - app/src/test/java/com/foodgo/app/core/domain/CheckoutCalculatorTest.kt
    - firestore.rules
    - firebase.json
    - scripts/verify_rules.py
  modified: []

key-decisions:
  - "Encapsulated CheckoutCalculator constants (Rs.29 delivery fee waived at >= Rs.499 or FREE_DELIVERY coupon, 5% GST) using BigDecimal HALF_UP precision with zero android/firebase imports"
  - "Locked all 15 PRD collections + AppMeta/catalog_seeded in firestore.rules, separating OrderItems and Payments allow read/create rules and denying DeliveryPartners in Customer-only v1"

patterns-established:
  - "Pure-Kotlin core/domain/ business rules verified by fast JVM JUnit4 tests before UI/repository wiring"
  - "Automated static security-guard verification (scripts/verify_rules.py) cross-checking firestore.rules against FirestoreCollections.kt"

requirements-completed: [ENG-04]

coverage:
  - id: D1
    description: "Pure-Kotlin OrderStateMachine, CouponValidator, CheckoutCalculator, and CurrencyFormatter pass JVM unit tests with zero android/firebase imports"
    requirement: "ENG-04"
    verification:
      - kind: unit
        ref: ".\\gradlew.bat testDebugUnitTest --tests \"com.foodgo.app.core.domain.*\" (16/16 passed: OrderStateMachineTest 6, CouponValidatorTest 5, CheckoutCalculatorTest 5)"
        status: pass
    human_judgment: false
  - id: D2
    description: "Hardened firestore.rules (Rules v2), firebase.json, and scripts/verify_rules.py lock all 15 PRD collections + AppMeta/catalog_seeded with zero permissive write rules"
    requirement: "ENG-04"
    verification:
      - kind: unit
        ref: "python scripts/verify_rules.py (17 collections matched, 10 guard clauses present, 0 permissive write rules)"
        status: pass
    human_judgment: false
  - id: D3
    description: "Live Firebase Emulator Suite execution of firestore.rules across Customer auth/order flows"
    requirement: "ENG-04"
    verification: []
    human_judgment: true
    rationale: "Full Firebase Emulator Rules test suite execution is scheduled for Phase 5 hardening once auth/checkout/order flows are wired"

duration: 5 min
completed: 2026-11-27
status: complete
---

# Phase 1 Plan 4: Pure-Kotlin Domain Validators & Hardened Firestore Rules Summary

**Pure-Kotlin `OrderStateMachine`, `CouponValidator`, `CheckoutCalculator`, and `CurrencyFormatter` verified via TDD (16/16 JVM tests passing) alongside hardened `firestore.rules` (Rules v2) locking all 15 PRD collections and `AppMeta/catalog_seeded`**

## Performance

- **Duration:** 5 min
- **Started:** 2026-11-27T13:21:32Z
- **Completed:** 2026-11-27T13:26:20Z
- **Tasks:** 2
- **Files modified:** 11 created

## Accomplishments
- Executed Task 1 under strict TDD (`test(01-04)` RED compilation failure -> `feat(01-04)` GREEN implementation): built `OrderModels`, `OrderStateMachine` (7-step progression, Customer/Restaurant/Delivery/Simulator actor guards, terminal `PAYMENT_FAILED` lock, `DELIVERED`-only review eligibility), `CouponValidator` (active, expiry boundary, usage limit, min-order, `PERCENT` cap, `FLAT` subtotal cap, `FREE_DELIVERY`), `CheckoutCalculator` (`BigDecimal` `HALF_UP` ₹29 delivery fee waived at `>= ₹499`, 5% GST, non-negative total), and `CurrencyFormatter`.
- Verified `0` `android.*` or `com.google.firebase.*` imports across `app/src/main/java/com/foodgo/app/core/domain/*.kt` and confirmed all `16/16` domain unit tests pass (`25/25` across the entire project test suite).
- Authored `firestore.rules` (Rules v2), `firebase.json`, and `scripts/verify_rules.py`, matching all 17 collection constants in `FirestoreCollections.kt`, enforcing `Users.role == 'CUSTOMER'` creation and immutable `role`/`status`, write-once `AppMeta/catalog_seeded` catalog lock, immutable `OrderItems`, separate `OrderItems`/`Payments` `read`/`create` rules, `Orders` `Payment Failed` transition lock, and default-deny fallback.

## Task Commits

Each task was committed atomically:

1. **Task 1 (RED): Failing domain unit tests** - `6c1189f` (test)
2. **Task 1 (GREEN): Pure-Kotlin domain models, validators, calculator & formatter** - `163c240` (feat)
3. **Task 2: Hardened `firestore.rules`, `firebase.json`, and `scripts/verify_rules.py`** - `bee7a14` (feat)

_Note: TDD Task 1 produced RED (`test`) and GREEN (`feat`) commits; no post-GREEN refactor was needed._

## Files Created/Modified
- `app/src/main/java/com/foodgo/app/core/domain/OrderModels.kt` - `OrderStatus`, `ActorRole`, `PaymentMethod`, `PaymentStatus`, `CouponDiscountType`, `LineItemInput`, `CouponSpec`, `CouponValidationResult`, and `CheckoutBreakdown`.
- `app/src/main/java/com/foodgo/app/core/domain/OrderStateMachine.kt` - 7-step progression, actor transition guards, terminal state locks, and review eligibility.
- `app/src/main/java/com/foodgo/app/core/domain/CouponValidator.kt` - Active, expiry, usage-limit, min-order, and discount cap validator using `BigDecimal`.
- `app/src/main/java/com/foodgo/app/core/domain/CheckoutCalculator.kt` - `BigDecimal` `HALF_UP` subtotal, discount, ₹29/free delivery fee, 5% GST, and total calculator.
- `app/src/main/java/com/foodgo/app/core/domain/CurrencyFormatter.kt` - Locale-independent INR `₹` formatter.
- `app/src/test/java/com/foodgo/app/core/domain/OrderStateMachineTest.kt` - 6 unit tests covering progression, role guards, invalid jumps, terminal locks, and review eligibility.
- `app/src/test/java/com/foodgo/app/core/domain/CouponValidatorTest.kt` - 5 unit tests covering inactive, expiry boundary, usage limit, min order, and cap math.
- `app/src/test/java/com/foodgo/app/core/domain/CheckoutCalculatorTest.kt` - 5 unit tests covering standard fee, `>= ₹499` waiver, `FREE_DELIVERY`, floating-point precision, and `CurrencyFormatter`.
- `firestore.rules` - Cloud Firestore Security Rules v2 baseline enforcing customer isolation and immutability across all 15 PRD collections + `AppMeta`.
- `firebase.json` - Firebase CLI configuration pointing `firestore.rules` to `firestore.rules`.
- `scripts/verify_rules.py` - Automated static verifier asserting guard clauses, collection coverage, separated `OrderItems`/`Payments` rules, and zero permissive write rules.

## Decisions Made
- Encapsulated INR pricing constants (`STANDARD_DELIVERY_FEE = 29.0`, `FREE_DELIVERY_THRESHOLD = 499.0`, `GST_RATE = 0.05`) in `CheckoutCalculator` using `BigDecimal` `HALF_UP` math and treating `FREE_DELIVERY` coupons as `freeDelivery = true` with `discountAmount = 0.0` so delivery fee waiver is never double-counted.
- Explicitly locked `DeliveryPartners` (`allow read, write: if false;`) and `Deliveries` (customer read-only, `allow write: if false;`) in `firestore.rules` so every collection constant in `FirestoreCollections.kt` has an explicit rule above the default-deny catch-all.

## Deviations from Plan

None - plan executed as written.

## Issues Encountered
None.

## User Setup Required

None for Phase 1 local unit/rules verification; deploying `firestore.rules` to Firebase Spark (`npx firebase-tools deploy --only firestore:rules`) happens once the user creates their Firebase project and `app/google-services.json` per `FIREBASE_SETUP.md` / `01-USER-SETUP.md`.

## Next Phase Readiness
- **Phase 1 complete (4/4 plans)**: Android Gradle scaffold, 50-restaurant Zomato Siliguri seed JSON, 26 compressed WebP drawables + `FoodAssetRegistry`, Room offline cache (`FoodGoDatabase`), pure-Kotlin `core/domain` validators, and `firestore.rules` are all verified (`25/25` JVM unit tests + `verify_rules.py` passing).
- Ready to plan and execute **Phase 2: Customer Authentication, Profile & Delivery Addresses**.

---
*Phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog*
*Completed: 2026-11-27*

## Self-Check: PASSED
- All 11 created files verified present on disk (`Missing count: 0`).
- Task commits `6c1189f` (TDD RED), `163c240` (TDD GREEN), and `bee7a14` (Task 2 security rules) verified as `HEAD` ancestors.
- `python scripts/verify_rules.py` passed (`17 collections matched, all 10 guard clauses present, 0 permissive write rules`).
- `.\gradlew.bat testDebugUnitTest --no-daemon` passed (`25/25` total tests passing across `OrderStateMachineTest` 6/6, `CouponValidatorTest` 5/5, `CheckoutCalculatorTest` 5/5, `FoodAssetRegistryTest` 3/3, `CatalogSeedValidationTest` 3/3, `FoundationSmokeTest` 3/3).
