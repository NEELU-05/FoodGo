---
phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog
plan: 01
subsystem: infra
tags: [android, kotlin, jetpack-compose, material3, hilt, room, firebase-spark]

# Dependency graph
requires: []
provides:
  - Compilable Android Gradle 8.13 project (com.foodgo.app, AGP 8.13.2, Kotlin 2.3.21, KSP2 2.3.14, Compose BOM 2025.12.00)
  - Material 3 Indian food-tech theme (FoodGoTheme) and interactive Siliguri PIN-code Compose shell
  - Starter Room FoodGoDatabase (UserPrefsEntity, UserPrefsDao) and Hilt DatabaseModule
  - FirebaseModule (100 MB PersistentCacheSettings, nullable FirebaseAuth?/FirebaseFirestore? guard), FirestoreCollections (15 PRD collections + AppMeta), FIREBASE_SETUP.md, and FoundationSmokeTest
affects:
  - 01-02-PLAN
  - 01-03-PLAN
  - 01-04-PLAN
  - phase-02
  - phase-03
  - phase-04
  - phase-05

actuals:
  tokens: 13831
  tasks: 2
  commits: 2
  plan_head_before: 471200a1e854a8140b45241dad5627830473b1df
  plan_head_after: d1c494eca6c88c9dc23f6b0642a1aa8b8e88e43a

# Tech tracking
tech-stack:
  added:
    - Gradle 8.13
    - AGP 8.13.2
    - Kotlin 2.3.21
    - KSP2 2.3.14
    - Jetpack Compose BOM 2025.12.00
    - Material 3
    - Hilt 2.58
    - Room 2.8.5
    - Navigation Compose 2.9.7
    - Firebase Android BoM 35.2.0
    - Kotlinx Serialization 1.8.1
    - JUnit 4.13.2 / Coroutines Test 1.10.2 / Turbine 1.2.1
  patterns:
    - Room Single Source of Truth observed via Hilt ViewModel StateFlow
    - Conditional com.google.gms.google-services plugin application when app/google-services.json exists
    - Nullable FirebaseAuth?/FirebaseFirestore? Hilt providers guarded by FirebaseApp.getApps(context)

key-files:
  created:
    - .gitignore
    - gradle.properties
    - settings.gradle.kts
    - build.gradle.kts
    - gradle/libs.versions.toml
    - gradle/wrapper/gradle-wrapper.properties
    - gradle/wrapper/gradle-wrapper.jar
    - gradlew
    - gradlew.bat
    - app/build.gradle.kts
    - app/proguard-rules.pro
    - app/src/main/AndroidManifest.xml
    - app/src/main/res/values/strings.xml
    - app/src/main/java/com/foodgo/app/FoodGoApplication.kt
    - app/src/main/java/com/foodgo/app/MainActivity.kt
    - app/src/main/java/com/foodgo/app/core/ui/theme/Color.kt
    - app/src/main/java/com/foodgo/app/core/ui/theme/Type.kt
    - app/src/main/java/com/foodgo/app/core/ui/theme/Theme.kt
    - app/src/main/java/com/foodgo/app/data/local/entity/UserPrefsEntity.kt
    - app/src/main/java/com/foodgo/app/data/local/dao/UserPrefsDao.kt
    - app/src/main/java/com/foodgo/app/data/local/FoodGoDatabase.kt
    - app/src/main/java/com/foodgo/app/data/remote/FirestoreCollections.kt
    - app/src/main/java/com/foodgo/app/di/DatabaseModule.kt
    - app/src/main/java/com/foodgo/app/di/FirebaseModule.kt
    - app/src/main/java/com/foodgo/app/features/foundation/FoundationViewModel.kt
    - app/src/test/java/com/foodgo/app/features/foundation/FoundationSmokeTest.kt
    - app/google-services.json.template
    - FIREBASE_SETUP.md
  modified: []

key-decisions:
  - "Aligned Hilt to 2.58 for AGP 8.13.2 + Gradle 8.13 compatibility (Hilt 2.60.1 requires AGP 9.0.0+)"
  - "Aligned Kotlin to 2.3.21 and KSP2 to 2.3.14 so Compose/Kotlin compiles against Firebase BoM 35.2.0 (2.4.0 metadata) while emitting 2.3.0 metadata compatible with Hilt 2.58"
  - "Used androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel and @param:Named target for zero-warning Kotlin 2.3 compilation"

patterns-established:
  - "Version catalog centralization in gradle/libs.versions.toml with KSP2 and non-KTX Firebase BoM 35.2.0 modules"
  - "Pre-credential safety: conditional google-services plugin + FirebaseApp.getApps(context) guard returning nullable Firebase instances"

requirements-completed: [FOUND-01]

coverage:
  - id: D1
    description: "Compilable Android Gradle 8.13 scaffold, Material 3 FoodGoTheme, Hilt DI, and Room UserPrefsEntity/UserPrefsDao vertical slice"
    requirement: "FOUND-01"
    verification:
      - kind: integration
        ref: ".\\gradlew.bat assembleDebug --no-daemon -> app/build/outputs/apk/debug/app-debug.apk"
        status: pass
    human_judgment: false
  - id: D2
    description: "Spark-ready FirebaseModule (100 MB PersistentCacheSettings, nullable guard), FirestoreCollections (15 PRD collections + AppMeta), setup docs, and FoundationSmokeTest"
    requirement: "FOUND-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/com/foodgo/app/features/foundation/FoundationSmokeTest.kt (3/3 passed)"
        status: pass
    human_judgment: false
  - id: D3
    description: "MainActivity renders FoodGoTheme and persists interactive Siliguri PIN code selection via Room on an Android device/emulator"
    requirement: "FOUND-01"
    verification: []
    human_judgment: true
    rationale: "Visual Material 3 layout rendering and interactive Room persistence behavior on an Android emulator/device require human visual inspection"

duration: 19 min
completed: 2026-11-27
status: complete
---

# Phase 1 Plan 1: Walking Skeleton & Firebase Spark Foundation Summary

**Compilable FoodGo Android walking skeleton (`com.foodgo.app`) with Jetpack Compose Material 3, Room `UserPrefsEntity` persistence, Hilt DI, Spark-ready `FirebaseModule` (100 MB cache + safe unconfigured guard), 15-collection `FirestoreCollections`, and passing `FoundationSmokeTest` suite**

## Performance

- **Duration:** 19 min
- **Started:** 2026-11-27T12:42:59Z
- **Completed:** 2026-11-27T13:02:00Z
- **Tasks:** 2
- **Files modified:** 28 committed (+ gitignored `local.properties`)

## Accomplishments
- Generated Gradle `8.13` wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) and centralized `gradle/libs.versions.toml` with AGP `8.13.2`, Compose BOM `2025.12.00`, Room `2.8.5`, Navigation Compose `2.9.7`, Firebase BoM `35.2.0` (non-KTX), Hilt `2.58`, Kotlin `2.3.21`, and KSP2 `2.3.14`.
- Implemented the vertical walking skeleton from `FoodGoTheme` (`Color.kt`, `Type.kt`, `Theme.kt`) and `MainActivity` -> `FoundationViewModel` (`@HiltViewModel`) -> `UserPrefsDao` -> `FoodGoDatabase` (`UserPrefsEntity` defaulting to `Siliguri` / `734001`, interactive PIN chip cycling `734001`–`734015`).
- Wired `FirestoreCollections` (all 15 PRD collections + `AppMeta/catalog_seeded`), `FirebaseModule` (nullable `FirebaseAuth?` / `FirebaseFirestore?` guarded by `FirebaseApp.getApps(context)`, 100 MB `PersistentCacheSettings`), `app/google-services.json.template`, `FIREBASE_SETUP.md`, and `FoundationSmokeTest` (3 unit tests passing).

## Task Commits

Each task was committed atomically:

1. **Task 1: Walking Skeleton — Android Gradle Scaffold, Material 3 Theme, Room UserPrefs & Compose Shell** - `a83cbd7` (feat)
2. **Task 2: Firebase Spark Wiring, 15-Collection Constants, Setup Template & Foundation Smoke Test** - `d1c494e` (feat)

## Files Created/Modified
- `.gitignore` - Excludes build outputs, `local.properties`, `app/google-services.json`, `.idea/`, and keystores.
- `local.properties` - Local Windows Android SDK path (gitignored).
- `gradle.properties`, `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml` - Gradle 8.13 & Version Catalog build setup.
- `gradlew`, `gradlew.bat`, `gradle/wrapper/*` - Gradle 8.13 wrapper.
- `app/build.gradle.kts`, `app/proguard-rules.pro` - App module config with conditional `google-services` plugin, Compose, Hilt, Room, and KSP2.
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml` - Manifest (`INTERNET`, `POST_NOTIFICATIONS`, `FoodGoApplication`, `MainActivity`).
- `app/src/main/java/com/foodgo/app/core/ui/theme/{Color,Type,Theme}.kt` - Zomato-inspired Material 3 palette & typography (`FoodGoTheme`).
- `app/src/main/java/com/foodgo/app/data/local/{entity/UserPrefsEntity,dao/UserPrefsDao,FoodGoDatabase}.kt` - Starter Room persistence.
- `app/src/main/java/com/foodgo/app/data/remote/FirestoreCollections.kt` - Canonical 15-collection + `AppMeta` constants.
- `app/src/main/java/com/foodgo/app/di/{DatabaseModule,FirebaseModule}.kt` - Hilt DI modules for Room and Spark-guarded Firebase.
- `app/src/main/java/com/foodgo/app/{FoodGoApplication,MainActivity}.kt`, `app/src/main/java/com/foodgo/app/features/foundation/FoundationViewModel.kt` - `@HiltAndroidApp`, Siliguri PIN-code shell UI, and `StateFlow` ViewModel.
- `app/src/test/java/com/foodgo/app/features/foundation/FoundationSmokeTest.kt` - Unit smoke tests for defaults, Siliguri PIN codes, and 15-collection constants.
- `app/google-services.json.template`, `FIREBASE_SETUP.md` - Firebase Spark setup template and guide.

## Decisions Made
- **Hilt `2.58` over `2.60.1`**: Selected Hilt `2.58` because Hilt `2.60.1` rejects AGP `8.13.2` (requires AGP `9.0.0+`), while `01-01-PLAN.md` pins Gradle `8.13` and AGP `8.13.2`.
- **Kotlin `2.3.21` + KSP2 `2.3.14` over `2.2.0` / `2.2.0-2.0.2`**: Required to resolve Kotlin metadata version mismatch (`firebase-auth-25.0.0` in `firebase-bom:35.2.0` ships `2.4.0` Kotlin metadata, unreadable by Kotlin `2.2.0`, while Kotlin `2.3.21` reads `2.4.0` and emits `2.3.0` metadata accepted by Hilt `2.58`).

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Adjusted Hilt from `2.60.1` to `2.58` for AGP `8.13.2` compatibility**
- **Found during:** Task 1 (Gradle wrapper generation & `assembleDebug`)
- **Issue:** `com.google.dagger.hilt.android` `2.60.1` threw `The Hilt Android Gradle plugin is only compatible with Android Gradle plugin (AGP) version 9.0.0 or higher (found Android Gradle Plugin version 8.13.2)`.
- **Fix:** Updated `hilt` version in `gradle/libs.versions.toml` to `2.58`, which supports AGP `8.13.2` + Gradle `8.13`.
- **Files modified:** `gradle/libs.versions.toml`
- **Verification:** `.\gradlew.bat assembleDebug --no-daemon` succeeded with exit code 0.
- **Committed in:** `a83cbd7` (Task 1 commit)

**2. [Rule 3 - Blocking] Upgraded Kotlin to `2.3.21` and KSP2 to `2.3.14` for Firebase BoM `35.2.0` compatibility**
- **Found during:** Task 1 (`compileDebugKotlin`)
- **Issue:** `firebase-auth-25.0.0-api.jar` (from `firebase-bom:35.2.0`) contains Kotlin `2.4.0` metadata, failing Kotlin `2.2.0` compilation (`expected version is 2.2.0`). Testing Kotlin `2.4.0` then hit Hilt `2.58`'s `kotlin-metadata-jvm` max supported version (`2.3.0`).
- **Fix:** Set `kotlin = "2.3.21"` and `ksp = "2.3.14"` in `gradle/libs.versions.toml` (Kotlin `2.3.21` reads `2.4.0` dependencies and emits `2.3.0` metadata for Hilt `2.58`), updated `hiltViewModel` import to `androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel` in `MainActivity.kt`, and added `@param:Named` in `FoundationViewModel.kt`.
- **Files modified:** `gradle/libs.versions.toml`, `app/src/main/java/com/foodgo/app/MainActivity.kt`, `app/src/main/java/com/foodgo/app/features/foundation/FoundationViewModel.kt`
- **Verification:** `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.features.foundation.*" assembleDebug --no-daemon` passed cleanly (0 errors, 0 Kotlin source warnings, 3/3 unit tests passing).
- **Committed in:** `a83cbd7` (Task 1 commit) & `d1c494e` (Task 2 commit)

---

**Total deviations:** 2 auto-fixed (2 blocking build/toolchain compatibility issues)
**Impact on plan:** Both auto-fixes were strictly required for `AGP 8.13.2` + `Firebase BoM 35.2.0` + `Hilt` to compile cleanly together. No scope creep; all planned libraries, architectures, and contracts are intact.

## Issues Encountered
- Initial Gradle wrapper command evaluated `app/build.gradle.kts` before generating wrapper scripts, surfacing the Hilt/AGP and Firebase/Kotlin metadata version mismatches immediately; resolved cleanly via Rule 3 toolchain alignment.

## User Setup Required

**External services require manual configuration.** See [01-USER-SETUP.md](./01-USER-SETUP.md) and [FIREBASE_SETUP.md](../../../FIREBASE_SETUP.md) for:
- Creating a Firebase Spark Plan project (`com.foodgo.app`)
- Downloading `app/google-services.json` (gitignored)
- Enabling Email/Password Auth and Cloud Firestore (`asia-south1`)
- Deploying `firestore.rules` (added in Plan 01-04)

## Next Phase Readiness
- Walking skeleton compiles to `app/build/outputs/apk/debug/app-debug.apk` and JVM unit tests execute in seconds.
- Ready for **01-02-PLAN.md** (50-restaurant Siliguri Zomato seed JSON + 26 compressed WebP drawables + `FoodAssetRegistry`).

---
*Phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog*
*Completed: 2026-11-27*

## Self-Check: PASSED
- All 30 deliverable/verification files exist on disk (`Missing count: 0`).
- Task commits `a83cbd7` and `d1c494e` verified in git history (`evaluation-scope` resolved).
- `.\gradlew.bat testDebugUnitTest --tests "com.foodgo.app.features.foundation.*" assembleDebug --no-daemon` passed (`FoundationSmokeTest` 3/3 passed, `app-debug.apk` built).
