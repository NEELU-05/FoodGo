---
phase: "01"
slug: "foundation-firebase-spark-setup-50-restaurant-zomato-catalog"
status: draft
nyquist_compliant: false
wave_0_complete: false
created: "2026-11-27"
---

# Phase 1 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit `4.13.2` + `kotlinx-coroutines-test:1.10.2` + `turbine:1.2.1` |
| **Config file** | `app/build.gradle.kts` (`testOptions { unitTests.isIncludeAndroidResources = false }`) — Wave 0 |
| **Quick run command** | `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.*"` |
| **Full suite command** | `.\gradlew.bat testDebugUnitTest assembleDebug` |
| **Estimated runtime** | ~30 seconds (post-Gradle daemon warmup) |

---

## Sampling Rate

- **After every task commit:** Run `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.*"`
- **After every plan wave:** Run `.\gradlew.bat testDebugUnitTest assembleDebug`
- **Before `/gsd-verify-work`:** Full suite must be green + `python scripts/verify_seed.py`
- **Max feedback latency:** 45 seconds

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 01-01-01 | 01 | 1 | FOUND-01 | T-01-04 | `local.properties` & real `google-services.json` excluded via `.gitignore`; app compiles with Compose/Hilt/Room/Firebase BoM | build | `.\gradlew.bat assembleDebug` | ❌ W0 | ⬜ pending |
| 01-02-01 | 02 | 2 | FOUND-02 | T-01-02 | Seed JSON has 50 Siliguri restaurants (45 Open / 5 Closed), 400–500 dishes, valid INR prices & Veg/Non-veg tags | script / unit | `python scripts/verify_seed.py` | ❌ W0 | ⬜ pending |
| 01-02-02 | 02 | 2 | FOUND-03 | T-01-03 | `FoodAssetRegistry` resolves all cuisines & fallback to valid `@DrawableRes` without reflection or 0/null | unit | `.\gradlew.bat testDebugUnitTest --tests "*FoodAssetRegistryTest"` | ❌ W0 | ⬜ pending |
| 01-03-01 | 03 | 3 | FOUND-04 | — | Room `FoodGoDatabase` entities & DAOs compile and KSP generates schema cleanly | build / unit | `.\gradlew.bat kspDebugKotlin testDebugUnitTest` | ❌ W0 | ⬜ pending |
| 01-04-01 | 04 | 4 | ENG-04 | T-01-01 | `OrderStateMachine`, `CheckoutCalculator`, `CouponValidator` enforce legal transitions, INR totals, coupon caps; `firestore.rules` locks privilege escalation & catalog writes | unit / static | `python scripts/verify_rules.py && .\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.*"` | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Android Gradle scaffold (`settings.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/`, `build.gradle.kts`, `app/build.gradle.kts`, `local.properties`)
- [ ] Seed & WebP asset generation scripts (`scripts/generate_zomato_seed.py`, `scripts/verify_seed.py`, `scripts/generate_food_webp_assets.py`)
- [ ] Unit test suites: `OrderStateMachineTest.kt`, `CheckoutCalculatorTest.kt`, `CouponValidatorTest.kt`, `FoodAssetRegistryTest.kt`, `CatalogSeedValidationTest.kt`

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Live Firebase Spark project & `google-services.json` catalog seeding | FOUND-01 / FOUND-02 | Requires user's Firebase Console project & `google-services.json` | Follow `FIREBASE_SETUP.md`, drop `google-services.json` into `app/`, launch app on emulator/device and verify `Restaurants` (50) + `FoodItems` (~450) + `AppMeta/catalog_seeded` appear in Firestore Console |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 45s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
