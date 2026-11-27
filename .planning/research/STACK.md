# Stack Research

**Domain:** Android Personal Fitness Tracking Mobile Application (FitTrack)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Recommended Stack

### Core Technologies

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Kotlin | 2.x (K2 compiler) | Primary language | Official Android language; coroutines/Flow first-class for async Health Connect, Room, and Firestore streams |
| Jetpack Compose | BOM `2026.11.01` (Compose `1.12+`) | Declarative UI & Material 3 | Single-codebase reactive UI across all 15 screens; Material 3 adaptive components; requires `compileSdk` 37 and AGP `9.1.1+` |
| Firebase Android BOM | `35.2.0` | Auth, Cloud Firestore, FCM | Unified version alignment across `firebase-auth`, `firebase-firestore`, `firebase-messaging`; offline cache + security rules |
| Room Database | `2.8.5` (`androidx.room`) | Local SQLite persistence | Mature Android offline-first cache with `Flow` queries, KSP codegen, and migration support |
| Android Health Connect | `1.1.0` (`androidx.health.connect:connect-client`) | Standardized step & activity data | Official Android health data platform replacing deprecated Google Fit APIs; handles cross-app step aggregation |

### Supporting Libraries

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| Hilt + `@HiltWorker` | Latest stable (`dagger.hilt.android`) | Dependency Injection | Injecting repositories, Room DAOs, Firebase instances, Health Connect client, and WorkManager workers |
| Navigation Compose | Latest stable (`androidx.navigation:navigation-compose`) | Type-safe screen routing | Navigating the 15 screens with bottom bar / auth / onboarding backstack isolation |
| Vico Charts | `3.3.1` (`compose`, `compose-m3`, `core`) | Native Compose charts | Progress Reports (step trends, workout history, water intake history, goal completion) |
| WorkManager | Latest stable (`androidx.work:work-runtime-ktx`) | Reliable background sync & reminders | Periodic Room-to-Firestore sync, midnight step baseline rollover, local water/workout/sleep reminders |
| Kotlinx Coroutines & Serialization | Latest stable | Async streams & type-safe routes | Combining Room Flows, Health Connect suspending calls, and type-safe Navigation routes |
| DataStore (Preferences) | `androidx.datastore:datastore-preferences` | Lightweight settings/onboarding flags | Storing theme, unit preferences (metric/imperial), onboarding completion, and step sensor boot baseline |

### Development Tools

| Tool | Purpose | Notes |
|------|---------|-------|
| Android Studio + AGP `9.1.1+` | Build & Compose previews | Required for Compose `1.12+` / `compileSdk` 37 |
| KSP (Kotlin Symbol Processing) | Room & Hilt codegen | Prefer KSP over `kapt` for faster incremental builds |
| JUnit 5 / Turbine / MockK / Compose UI Test | Testing stack | Unit-test ViewModels/Flows with Turbine; UI-test Compose screens and Health Connect fake client (`connect-testing`) |
| Firebase Emulator Suite | Local Auth & Firestore rules testing | Verify strict per-user (`userId`) Firestore security rules without hitting production |

## Installation

```kotlin
// Gradle Version Catalog (gradle/libs.versions.toml) concept
dependencies {
    // Compose
    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.navigation:navigation-compose:<latest>")

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-messaging")

    // Room 2.x (Android)
    val roomVersion = "2.8.5"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Health Connect
    implementation("androidx.health.connect:connect-client:1.1.0")

    // Charts (Vico)
    implementation("com.patrykandpatrick.vico:compose:3.3.1")
    implementation("com.patrykandpatrick.vico:compose-m3:3.3.1")
    implementation("com.patrykandpatrick.vico:core:3.3.1")
}
```

## Alternatives Considered

| Recommended | Alternative | When to Use Alternative |
|-------------|-------------|-------------------------|
| Room `2.8.5` (`androidx.room`) | Room `3.0.3` (`androidx.room3`) | Only if targeting Kotlin Multiplatform (KMP) for iOS/Desktop now; FitTrack v1 is Android-only |
| Vico `3.3.1` | Custom Compose `Canvas` charts | Only for bespoke radial/ring gauges (e.g., Dashboard goal rings), where a lightweight custom `Canvas` complements Vico line/bar charts |
| Hilt | Koin | If migrating to KMP later without JVM reflection |
| Firebase Auth + Firestore | Custom REST backend + Postgres | If complex relational server-side joins or non-Google ecosystems are required |

## What NOT to Use

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| Google Fit Android APIs (`Fitness.getHistoryClient`, Recording API) | Deprecated and scheduled for shutdown in favor of Health Connect | `androidx.health.connect:connect-client:1.1.0` |
| `kapt` for Room / Hilt | Slow annotation processing and deprecated path for Kotlin K2 | KSP (`com.google.devtools.ksp`) |
| MPAndroidChart (legacy View-based) inside `AndroidView` | Imperative View lifecycle friction, poor Compose theming/dark-mode ergonomics | Vico `3.3.1` (`compose-m3`) |
| `SharedPreferences` for async sensor baselines / user flags | Synchronous disk reads on main thread; no Flow reactivity | Jetpack DataStore (`datastore-preferences`) |

## Version Compatibility

| Package A | Compatible With | Notes |
|-----------|-----------------|-------|
| Compose BOM `2026.11.01` (`1.12+`) | `compileSdk` 37, AGP `9.1.1+` | Verify `minSdk` (recommend `minSdk 26` for Health Connect compatibility + `java.time` without desugaring overhead) |
| `connect-client:1.1.0` | Android 14+ (system Health Connect) & Android 9–13 (Health Connect APK) | Wrap availability checks via `HealthConnectClient.getSdkStatus(context)` |

## Sources

- Android Developers — Health Connect `1.1.0` & Jetpack Compose `1.12.0` / BOM `2026.11.01` release notes (verified via web search 2026-11-27)
- Firebase Android BOM `35.2.0` documentation (verified via web search 2026-11-27)
- AndroidX Room `2.8.5` vs `3.0.3` release notes (verified via web search 2026-11-27)
- Vico `3.3.1` Compose Multiplatform / Material 3 documentation (verified via web search 2026-11-27)

---
*Stack research for: FitTrack Android Mobile Application*
*Researched: 2026-11-27*
