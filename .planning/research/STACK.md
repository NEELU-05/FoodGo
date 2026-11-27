# Stack Research

**Domain:** Multi-Role Android Food Ordering App (Kotlin, Jetpack Compose, Room, Firebase Spark Plan)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Recommended Stack

### Core Technologies

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Kotlin + KSP | Kotlin 2.2.x + KSP2 | Primary language & annotation processing | Required by modern Compose BOM (`2026.11.01`); KSP replaces KAPT for faster Room & Hilt builds |
| Jetpack Compose BOM + Material 3 | `androidx.compose:compose-bom:2026.11.01` | Declarative UI across all 4 role dashboards | Single-codebase UI toolkit mandated by PRD; Material 3 provides responsive cards, bottom bars, tabs, sheets, and chips |
| Firebase Android BoM | `com.google.firebase:firebase-bom:35.2.0` | Auth + Cloud Firestore on Spark Plan | Version-aligned Firebase SDKs (`firebase-auth`, `firebase-firestore`) operating within ₹0 Spark Plan limits |
| Room Database | `androidx.room:room-runtime:2.8.x` (`room-ktx`, `room-compiler`) | Local cart, cached restaurants, recently viewed, prefs | Battle-tested Android SQLite ORM with `Flow` reactivity and zero KMP migration friction |
| Hilt | `com.google.dagger:hilt-android:2.60.1` + `androidx.hilt:hilt-navigation-compose:1.3.0` | Dependency injection across repositories, DAOs, ViewModels | Standard Android DI; cleanly scopes Auth, Firestore, Room, and Secondary-Auth instances |
| Navigation Compose | `androidx.navigation:navigation-compose:2.9.x` | Type-safe role-based navigation graphs | Mature `@Serializable` route graphs with clean `popUpTo(0)` backstack clearing on role switch/logout |

### Supporting Libraries

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| Kotlinx Coroutines + Play Services | `1.10.x` (`kotlinx-coroutines-play-services`) | Async Task-to-`suspend`/`Flow` bridging | Bridging Firebase Auth/Firestore `Task` and `SnapshotListener` to Compose `StateFlow` |
| Kotlinx Serialization | `1.8.x` | Type-safe Navigation routes & local asset seed parsing | Defining Compose nav routes and parsing bundled JSON demo seed data |
| Material Icons Extended | via Compose BOM | Veg/Non-Veg badges, role icons, status timeline icons | Across all 4 dashboards without external icon downloads |
| AndroidX Core / NotificationCompat | `androidx.core:core-ktx:1.15.x` | Local Android Notification Manager alerts | Firing local order-status notifications when Firestore listeners observe changes |
| JUnit 4/5 + Turbine + Coroutines Test | JUnit4 / `1.2.x` / `1.10.x` | Unit testing order state machine, cart/coupon math, ViewModels | Verifying pricing revalidation, coupon rules, and order status transitions |

### Development Tools

| Tool | Purpose | Notes |
|------|---------|-------|
| Android Studio (AGP 8.10+ / 9.x) | IDE, Compose Previews, Layout Inspector, APK build | Use Gradle Version Catalog (`libs.versions.toml`) for centralized versions |
| Firebase Emulator Suite (Local CLI) | Local Firestore Rules & Auth testing | Zero-cost local testing of `firestore.rules` before deploying to Spark Plan |
| Android Vector/WebP Asset Studio | Compressing bundled dish & restaurant drawables | Convert PNGs to WebP (`<= 600x400`, `< 50 KB` each) to keep APK lean |

## Installation

```kotlin
// gradle/libs.versions.toml + app/build.gradle.kts
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.9.0")

    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    implementation("androidx.room:room-runtime:2.8.0")
    implementation("androidx.room:room-ktx:2.8.0")
    ksp("androidx.room:room-compiler:2.8.0")

    implementation("com.google.dagger:hilt-android:2.60.1")
    ksp("com.google.dagger:hilt-android-compiler:2.60.1")
    implementation("androidx.hilt:hilt-navigation-compose:1.3.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
}
```

## Alternatives Considered

| Recommended | Alternative | When to Use Alternative |
|-------------|-------------|-------------------------|
| Room 2.8.x (`androidx.room`) | Room 3.0.3 (`androidx.room3`) | Only if targeting Kotlin Multiplatform (iOS/WASM); Android-only APK is simpler on 2.8.x |
| Navigation Compose 2.9.x | Navigation 3 (`1.2.0`) | If building custom multi-pane adaptive backstacks; 2.9.x has broader Hilt/Compose docs |
| Hilt `2.60.1` | Koin `4.x` | If avoiding codegen/KSP entirely; Hilt integrates more tightly with `hiltViewModel()` |
| Local WebP Drawables (`res/drawable-nodpi`) | Coil + remote URLs | Only when Firebase Storage / paid CDN is allowed (excluded by ₹0 Spark PRD) |

## What NOT to Use

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| Firebase Cloud Functions | Requires Blaze pay-as-you-go billing plan | Client Firestore Transactions + strict `firestore.rules` |
| Firebase Cloud Storage | Unnecessary egress/setup for academic ₹0 MVP | Compressed local WebP drawables + asset key registry |
| Google Maps / Places SDK | Requires billing account / API key quota | Manual address + pinCode/serviceArea matching |
| Real Payment SDKs (Razorpay/Stripe) | Requires merchant KYC & violates Demo-only PRD §7.9 | Dedicated Demo Payment screen (`Demo Paid` / `Demo Failed`) |
| `KAPT` annotation processing | Deprecated/slow on Kotlin 2.2+ | `KSP` for both Room and Hilt |

## Stack Patterns by Variant

**If testing Firestore Security Rules locally:**
- Run `firebase emulators:start --only auth,firestore` against `firestore.rules`
- Because Spark Plan projects cannot deploy Cloud Functions, rules verification must catch privilege escalation before production deployment.

**If loading bundled restaurant/dish images:**
- Store compressed WebP assets in `res/drawable-nodpi/` and store only string keys (e.g., `"dish_paneer_tikka"`) in Firestore
- Map keys via a single `FoodAssetRegistry` (`Map<String, @DrawableRes Int>`) with a safe fallback placeholder drawable to avoid reflection (`getIdentifier`) overhead.

## Version Compatibility

| Package A | Compatible With | Notes |
|-----------|-----------------|-------|
| Compose BOM `2026.11.01` | Kotlin `2.2+` | Older Kotlin 1.9/2.0 toolchains fail Compose compiler checks |
| Hilt `2.60.1` | KSP2 + Kotlin `2.2+` | Use `com.google.devtools.ksp` matching the exact Kotlin minor version |
| Firebase BoM `35.2.0` | `minSdk 23+` / `compileSdk 35+` | Requires `google-services` plugin and `google-services.json` in `app/` |

## Sources

- Android Developers — Jetpack Compose BOM (`2026.11.01`) & Room (`3.0.3` / `2.8.x`) release docs (HIGH confidence)
- Android Developers — Hilt (`2.60.1`) & Navigation Compose / Navigation 3 docs (HIGH confidence)
- Firebase Documentation — Firebase Android BoM (`35.2.0`) & Cloud Firestore Spark Plan quotas (50k reads/day, 20k writes/day, 1 GiB storage) (HIGH confidence)

---
*Stack research for: FoodGo Android App*
*Researched: 2026-11-27*
