---
phase: "02"
slug: "customer-authentication-profile-delivery-addresses"
status: draft
nyquist_compliant: false
wave_0_complete: false
created: "2026-11-27"
---

# Phase 02 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | `JUnit 4.13.2` + `kotlinx-coroutines-test 1.10.2` + `Turbine 1.2.1` |
| **Config file** | `app/build.gradle.kts` (`unitTests.isIncludeAndroidResources = false`) |
| **Quick run command** | `.\gradlew.bat testDebugUnitTest --console=plain` |
| **Compile & KSP gate** | `.\gradlew.bat kspDebugKotlin assembleDebug --console=plain` |
| **Full suite command** | `.\gradlew.bat kspDebugKotlin testDebugUnitTest assembleDebug --console=plain` |
| **Estimated runtime** | ~20 seconds |

---

## Sampling Rate

- **After every task commit:** Run `.\gradlew.bat testDebugUnitTest --console=plain`
- **After every plan wave:** Run `.\gradlew.bat kspDebugKotlin testDebugUnitTest assembleDebug --console=plain`
- **Before `/gsd-verify-work`:** Full suite must be green
- **Max feedback latency:** 30 seconds

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 02-01-W0 | 01 | 1 | AUTH-01..05, LOC-01..02 | — | Shared coroutine rule & fake repositories (no Mockito needed) | unit (Wave 0) | `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.*"` | ❌ W0 | ⬜ pending |
| 02-01-01 | 01 | 1 | AUTH-01, AUTH-05, LOC-01, LOC-02 | T-02-04 | `AuthInputValidator` & `AddressValidator` pure-Kotlin input checks + Siliguri `734001–734015` matching | unit | `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.AuthInputValidatorTest" --tests "com.foodgo.app.core.domain.AddressValidatorTest"` | ❌ W0 | ⬜ pending |
| 02-01-02 | 01 | 1 | LOC-01, LOC-02 | — | Room `FoodGoDatabase` v1->v2 `@AutoMigration`, `2.json` exported schema integrity | unit + KSP | `.\gradlew.bat kspDebugKotlin testDebugUnitTest --tests "com.foodgo.app.data.local.RoomSchemaValidationTest"` | ❌ W0 | ⬜ pending |
| 02-02-01 | 02 | 2 | AUTH-01..05 | T-02-01, T-02-05 | `AuthRepositoryImpl` strict `CUSTOMER` role, partial profile update, ordered delete cleanup, `FirebaseNotConfigured` guard | unit + compile | `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.features.auth.*" --tests "com.foodgo.app.features.profile.*"` | ❌ W0 | ⬜ pending |
| 02-02-02 | 02 | 2 | LOC-01, LOC-02 | T-02-02 | `AddressRepositoryImpl` ownership-scoped `Addresses` CRUD + Room `AddressDao`/`UserPrefsDao` active sync | unit + compile | `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.features.location.*"` | ❌ W0 | ⬜ pending |
| 02-03-01 | 03 | 3 | AUTH-01..04, LOC-02 | T-02-03 | `FoodGoNavHost` type-safe routes, Guest browse, onboarding `LocationSelection`, `popUpTo(0)` Logout, `pendingDestination` redirect | unit + APK build | `.\gradlew.bat testDebugUnitTest assembleDebug --console=plain` | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] `app/src/test/java/com/foodgo/app/testutil/MainDispatcherRule.kt` — JUnit4 rule setting `Dispatchers.setMain(StandardTestDispatcher())`
- [ ] `app/src/test/java/com/foodgo/app/testutil/FakeRepositories.kt` — In-memory `FakeAuthRepository`, `FakeAddressRepository`, `FakeUserPrefsDao`
- [ ] `app/src/test/java/com/foodgo/app/data/local/RoomSchemaValidationTest.kt` — Schema JSON validation for `app/schemas/com.foodgo.app.data.local.FoodGoDatabase/2.json`

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Live Firebase Auth Sign Up, Sign In, Reset Password, Profile Update, and Re-Auth Delete against Cloud Firestore | AUTH-01, AUTH-02, AUTH-03, AUTH-05 | `app/google-services.json` is not in git; Firebase Spark project requires developer setup (`01-USER-SETUP.md`) | Place `app/google-services.json`, install APK on Android device/emulator, register a customer, verify `Users/{uid}.role == "CUSTOMER"`, edit profile, trigger reset email, and test re-auth account deletion. |
| Compose UI rendering, keyboard clearance (`imePadding`), `FlowRow` PIN chips, and long-text ellipsis on 360dp viewport | UI-SPEC `long-text` & `overflow` backstops | `unitTests.isIncludeAndroidResources = false` runs JVM-only tests without Android Compose UI rendering | Launch `app-debug.apk` on emulator, walk through Splash -> Location Selection -> MainShell -> Login -> Register -> Profile -> Saved Addresses Sheet, and confirm zero text truncation overlap or keyboard occlusion. |

---

## Validation Sign-Off

- [x] All tasks have `<automated>` verify or Wave 0 dependencies
- [x] Sampling continuity: no 3 consecutive tasks without automated verify
- [x] Wave 0 covers all MISSING references
- [x] No watch-mode flags
- [x] Feedback latency < 30s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
