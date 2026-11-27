# Phase 2: Customer Authentication, Profile & Delivery Addresses - Research

**Researched:** 2026-11-27
**Domain:** Android (Kotlin, Jetpack Compose Material 3, Navigation Compose 2.9.7, Room 2.8.5, Hilt 2.58, Firebase Auth & Cloud Firestore on Spark Plan)
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions
- **D-01:** Support **Guest browse mode** after Splash: unauthenticated users can browse public `Restaurants` and `FoodItems` catalog data, while Customer-owned actions (`Profile`, `Saved Addresses`, `Favorites`, `Cart`, and `Checkout`) prompt authentication before proceeding — **Reversibility:** costly — affects AuthGate navigation graph and protected route guards across Phases 2–4.
- **D-02:** Display the **Location Selection** screen once on first launch / initial login until the customer confirms a Siliguri PIN code (`734001–734015`) or selects/saves a delivery address; subsequent launches bypass first-run onboarding straight to the main destination — **Reversibility:** reversible — controlled by persisted confirmation flag in Room `UserPrefsEntity`.
- **D-03:** On **Logout (`AUTH-04`)**, clear the Firebase session and user-scoped local state and pop the entire Compose Navigation backstack to **Login**, offering a visible **"Continue as Guest"** button on Login so pressing system Back never navigates back into authenticated `Profile` or `Saved Addresses` screens — **Reversibility:** reversible — encapsulated in top-level `NavHost` logout action.
- **D-04:** When a **Guest** user taps a protected action (`Profile`, `Saved Addresses`, `Favorites`, or `Checkout`), carry the intended target route through `Login` / `Register` so completing authentication returns them directly to that requested destination — **Reversibility:** reversible — handled via typed pending-destination navigation state.

### the agent's Discretion
- **Address Book & Siliguri Validation (`LOC-01`, `LOC-02`):** Standard address fields (`label`: Home/Work/Other, street/flat line, landmark, city, 6-digit PIN code), Siliguri `734001–734015` quick-select chips alongside manual entry, explicit non-serviceable city/PIN warning indicator matching restaurant `serviceAreas`/`pinCodes`, and Room entity + Firestore `Addresses` sync.
- **Account Deletion & Re-authentication (`AUTH-05`):** Inline password confirmation dialog to satisfy Firebase recent-login checks before `FirebaseUser.delete()`, cleaning up customer `Users/{uid}`, `Addresses`, `Carts/{uid}`, `Notifications` (within `firestore.rules` permissions) plus Room cart/favorites/recently-viewed/prefs, then clearing backstack to Login.
- **Form UX & Unconfigured Firebase Guard:** Inline validation, disabled-while-loading submit buttons, and clear banner messaging when `FirebaseModule.provideFirebaseAuth()` returns `null` (when `app/google-services.json` is absent) while keeping Guest catalog browsing functional offline.

### Deferred Ideas (OUT OF SCOPE)
None — discussion stayed within Phase 2 authentication, profile, and delivery address scope.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| AUTH-01 | Customer can register with name, email, phone, and password (strictly assigning `CUSTOMER` role) | `AuthRepository` `createUserWithEmailAndPassword` + `Users/{uid}` write setting `role = "CUSTOMER"` & `status = "ACTIVE"` matching `firestore.rules:52-54`; pure-Kotlin `AuthInputValidator` & `RegisterScreen` UI contract |
| AUTH-02 | Customer can log in with email/password on Login screen and persist session across app restarts via Splash/AuthGate | `SplashAuthGateRoute` checking `FirebaseAuth?.currentUser` + `UserPrefsEntity.locationConfirmed`; `LoginRoute` supporting `pendingDestination` redirect (D-04) & Guest fallback (D-01, D-03) |
| AUTH-03 | Customer can trigger a password reset email from the Forgot Password screen | `FirebaseAuth.sendPasswordResetEmail(email).await()` (`ForgotPasswordRoute`) with inline email validation & post-submit `VegContainer` confirmation |
| AUTH-04 | Customer can log out cleanly with full navigation backstack clearing | `AuthRepository.signOut()` clearing Firebase session + user-scoped Room tables (`addresses`, `favorites`, `recently_viewed`, `cart_items`, `activeAddressId`) + `navController.navigate(LoginRoute()) { popUpTo(0) { inclusive = true } }` (D-03) |
| AUTH-05 | Customer can view/update Profile information (with `role` immutable) and delete their account with personal Firestore/Room data cleanup | Partial `Users/{uid}.update(...)` excluding `role`/`status` (`firestore.rules:55-56`); `EmailAuthProvider.getCredential` + `user.reauthenticate` -> delete Firestore `Addresses`, `Notifications`, `Carts/{uid}`, `CartItems`, `Users/{uid}` -> `user.delete()` -> clear Room -> `popUpTo(0)` |
| LOC-01 | Customer can manually enter and save multiple delivery addresses (street/address line, landmark, city/pin code) on Location Selection and Saved Addresses | Room v1->v2 `AddressEntity` (`addresses` table) + Firestore `Addresses/{addressId}` CRUD (`userId == request.auth.uid`); `ModalBottomSheet` & `LocationSelectionScreen` |
| LOC-02 | Customer can select or switch their active delivery address and see matching city/service-area restaurant availability | `UserPrefsEntity.activeCity`, `activePinCode`, `activeAddressId` + `AddressEntity.isDefault` SSOT synced with `RestaurantDao` live open/total count matcher against `city` and `servicePinCodesCsv` |
</phase_requirements>

## Project Constraints (from GEMINI.md)

- **Budget:** ₹0 total expenditure — Firebase Spark Plan only; no Cloud Functions, Firebase Storage, Maps SDK, or paid APIs.
- **Tech Stack:** Kotlin, Jetpack Compose Material 3, Hilt, Room, Navigation Compose, Firebase Auth, Cloud Firestore, local drawables.
- **Scope:** Strictly Customer app + 50 Zomato restaurants (`role = "CUSTOMER"` immutable).
- **Security:** Firestore Security Rules restrict writes to customer-owned records, immutable `role = "CUSTOMER"`, read-only catalog/coupons, no stored card secrets.
- **Annotation Processing:** Use `KSP` (not `KAPT`) for Room and Hilt.
- **Workflow Enforcement:** Work executes through GSD phases/plans; keep planning artifacts and codebase in sync.

## Summary

Phase 2 replaces `MainActivity`'s direct `FoundationShellScreen()` call with a type-safe Jetpack Navigation Compose `2.9.7` graph anchored at `SplashAuthGateRoute`, enforcing Phase 2's four navigation decisions (`D-01` Guest browse, `D-02` first-launch `locationConfirmed` onboarding gate, `D-03` Logout `popUpTo(0) { inclusive = true }`, and `D-04` typed `pendingDestination` redirect). All required libraries — `navigation-compose:2.9.7`, `kotlinx-serialization-json:1.8.1`, `room-runtime:2.8.5` (`exportSchema = true`), `hilt-android:2.58`, `hilt-navigation-compose:1.3.0`, and `firebase-bom:35.2.0` (`firebase-auth`, `firebase-firestore`) — are already declared and synced in `gradle/libs.versions.toml` and `app/build.gradle.kts`, requiring **zero** new external dependencies.

Two structural constraints govern implementation safety. First, `FoodGoDatabase` currently sits at `version = 1` with `exportSchema = true` and `app/schemas/.../1.json` committed; adding `locationConfirmed` + `activeAddressId` to `UserPrefsEntity` and introducing `AddressEntity` requires bumping to `version = 2` with `@AutoMigration(from = 1, to = 2)` (or an explicit `Migration(1, 2)`) and committing the generated `2.json` schema. Second, `firestore.rules` enforces strict ownership and field immutability (`Users/{userId}` forbids touching `role` or `status` on update; `Addresses/{addressId}` requires `userId == request.auth.uid` on every read/write; `Orders`/`OrderItems`/`Payments` forbid deletes). Consequently, Profile updates must use partial `.update(...)` on `name`/`phone`/`updatedAtEpochMs`, Address queries must include `.whereEqualTo("userId", uid)`, and Account Deletion (`AUTH-05`) must re-authenticate first, delete only permitted Firestore customer collections (`Addresses`, `Notifications`, `Carts/{uid}`, `CartItems`, `Users/{uid}`) **before** calling `user.delete()`, and gracefully handle `FirebaseAuth? == null` when `app/google-services.json` is absent.

**Primary recommendation:** Define `@Serializable` routes + `ProtectedDestination` enum in `core/navigation`, evolve `FoodGoDatabase` cleanly to `v2` via `@AutoMigration(from = 1, to = 2)`, isolate Firebase behind interface-backed `AuthRepository` and `AddressRepository` implementations (making all ViewModels and validators 100% JVM-testable without Mockito), and strictly enforce `firestore.rules` field/order invariants on every write and delete.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| AuthGate & Protected Route Guarding | Compose UI / Navigation (`FoodGoNavHost`) | ViewModel (`SplashAuthGateViewModel`, `MainShell`) | `NavController` backstack operations (`popUpTo(0)`, `pendingDestination`) belong in the UI navigation layer driven by `StateFlow` session/prefs state |
| Form & Siliguri PIN Validation | Pure Kotlin Domain (`core/domain/AuthInputValidator`, `AddressValidator`) | ViewModel | Pure functions execute validation rules identically in app runtime and fast JVM unit tests with zero Android/Firebase dependencies |
| Auth Session, Password Reset & Re-Auth | Repository (`AuthRepositoryImpl` -> `FirebaseAuth?`) | ViewModel | Encapsulates nullable `FirebaseAuth?` (`google-services.json` absent guard), Firebase error-code mapping, and `EmailAuthProvider` re-authentication |
| User Profile & Account Cleanup | Repository (`AuthRepositoryImpl` -> `FirebaseFirestore?` + Room DAOs) | ViewModel | Coordinates `Users/{uid}` rules compliance and atomic/ordered Firestore + Room deletion before `user.delete()` |
| Active Location & Delivery Addresses | Local SSOT (`Room`: `UserPrefsDao`, `AddressDao`) | Remote Sync (`Firestore`: `Addresses`) | `UserPrefsEntity` provides instant 0-Firestore-read startup & offline Guest location state, while `Addresses` syncs signed-in customer address books |
| Siliguri Serviceability Matching | Local Query / Domain (`RestaurantDao` + `AddressValidator`) | ViewModel (`LocationSelectionViewModel`, `SavedAddressesViewModel`) | Computes live `openRestaurantCount` and `totalRestaurantCount` directly from the cached 50-restaurant Room catalog at ₹0 Spark read cost |

## Standard Stack

All libraries for Phase 2 are already present in `gradle/libs.versions.toml` `[VERIFIED: gradle/libs.versions.toml:1-62]`; no new packages are introduced in Phase 2.

### Core
| Library | Version | Purpose | Why Standard |
|---------|---------|---------|--------------|
| `androidx.navigation:navigation-compose` | `2.9.7` | Type-safe `@Serializable` Compose `NavHost`, `toRoute<T>()`, `popUpTo` | Declared in `[VERIFIED: gradle/libs.versions.toml:11,34]`: `navigationCompose = "2.9.7"` |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | `1.8.1` | Compile-time route serialization for Navigation Compose | Declared in `[VERIFIED: gradle/libs.versions.toml:12,49]`: `serializationJson = "1.8.1"` |
| `androidx.room:room-runtime` / `room-ktx` / `room-compiler` | `2.8.5` | Local `UserPrefsEntity`, `AddressEntity`, `FavoriteEntity`, `CartItemEntity`, `RecentlyViewedEntity` + schema migration | Declared in `[VERIFIED: gradle/libs.versions.toml:8,40-43]`: `room = "2.8.5"` |
| `com.google.firebase:firebase-bom` (`firebase-auth`, `firebase-firestore`) | `35.2.0` | Email/password Auth, `sendPasswordResetEmail`, `reauthenticate`, `delete`, and `Users`/`Addresses` Firestore persistence | Declared in `[VERIFIED: gradle/libs.versions.toml:7,36-38]`: `firebaseBom = "35.2.0"` |
| `com.google.dagger:hilt-android` + `androidx.hilt:hilt-navigation-compose` | `2.58` / `1.3.0` | DI for Auth/Address repositories and `hiltViewModel()` (`androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel`) | Declared in `[VERIFIED: gradle/libs.versions.toml:9-10,45-47]` & `[VERIFIED: MainActivity.kt:48]` |
| `androidx.compose:compose-bom` (`material3@1.4.0`, `material-icons-extended@1.7.8`) | `2025.12.00` | Material 3 Auth, Profile, Location, and `ModalBottomSheet` UI per `02-UI-SPEC.md` | Declared in `[VERIFIED: gradle/libs.versions.toml:6,27-33]` & `[VERIFIED: 02-UI-SPEC.md:23-24]` |

### Supporting
| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| `org.jetbrains.kotlinx:kotlinx-coroutines-play-services` | `1.10.2` | `.await()` on Firebase Auth & Firestore `Task`s | Every `suspend` Auth/Firestore repository call `[VERIFIED: gradle/libs.versions.toml:13,50]` |
| `junit` + `kotlinx-coroutines-test` + `turbine` | `4.13.2` / `1.10.2` / `1.2.1` | JVM unit tests for validators, repositories (with fakes), and ViewModel `StateFlow` emissions | All Phase 2 unit tests `[VERIFIED: gradle/libs.versions.toml:14-16,51-53]` |

### Alternatives Considered
| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| `@AutoMigration(from = 1, to = 2)` | Manual `Migration(1, 2)` with `execSQL` | `@AutoMigration` generates exact SQL matching Room `2.json` from `1.json` + `@ColumnInfo(defaultValue = "0")`, avoiding manual SQL typos; manual `Migration(1, 2)` is only needed if transforming/splitting existing rows |
| `pendingDestination: String?` backed by `ProtectedDestination` enum | Custom `NavType` for nullable enum | `String?` is natively supported by Navigation Compose `2.9.7` serialization without custom `NavType` registration `[CITED: developer.android.com/guide/navigation/type-safe-destinations]` |

**Installation:** No new Gradle dependencies required; all artifacts are already configured in `gradle/libs.versions.toml` and `app/build.gradle.kts`.

## Package Legitimacy Audit

> **Phase 2 installs zero new external packages.** All libraries (`navigation-compose:2.9.7`, `room:2.8.5`, `hilt:2.58`, `firebase-bom:35.2.0`, `kotlinx-serialization-json:1.8.1`, `coroutines-play-services:1.10.2`, `turbine:1.2.1`) were resolved and verified in Phase 1 from Google Maven / Maven Central (`./gradlew.bat testDebugUnitTest` exited 0).

**Packages removed due to [SLOP] verdict:** none
**Packages flagged as suspicious [SUS]:** none

## Architecture Patterns

### System Architecture Diagram

```
[MainActivity]
     |
     v
[FoodGoNavHost (Navigation Compose 2.9.7)]
     |-- startDestination: SplashAuthGateRoute
     |        |
     |        +-- reads UserPrefsDao.locationConfirmed + AuthRepository.currentUser
     |        +--> [!locationConfirmed] --> LocationSelectionRoute(isOnboarding = true)
     |        +--> [locationConfirmed]  --> MainShellRoute (Guest or Signed-In)
     |
     |-- MainShellRoute (hosts FoundationShellScreen + Phase 2 Auth/Location header/actions)
     |        |-- Tap Location Chip ---------> LocationSelectionRoute(isOnboarding = false)
     |        |-- Tap Profile / Addresses:
     |        |        +-- [Signed In] ------> ProfileRoute / SavedAddressesRoute
     |        |        +-- [Guest (D-01/D-04)] -> LoginRoute(pendingDestination = "PROFILE"|"SAVED_ADDRESSES")
     |
     |-- LoginRoute(pendingDestination?)
     |        |-- Sign In success ---------> if pendingDestination != null -> popUpTo<LoginRoute>(inclusive=true) -> target
     |        |                              else if !locationConfirmed -> LocationSelectionRoute(isOnboarding=true)
     |        |                              else -> MainShellRoute
     |        |-- "Continue as Guest" -----> MainShellRoute (popUpTo<LoginRoute>(inclusive=true))
     |        |-- "Reset Password" --------> ForgotPasswordRoute(prefilledEmail)
     |        |-- "Create Customer Account" -> RegisterRoute(pendingDestination)
     |
     |-- ProfileRoute (Protected)
     |        |-- "Manage Delivery Addresses" -> SavedAddressesRoute
     |        |-- "Log Out" ---------------> AuthRepository.signOut() -> navigate(LoginRoute) { popUpTo(0) { inclusive = true } }
     |        |-- "Delete Account" --------> Re-auth dialog -> Firestore cleanup -> user.delete() -> Room clear -> popUpTo(0)
     |
     v
[ViewModels] --> [AuthRepository / AddressRepository]
                       |-- Local SSOT: Room (FoodGoDatabase v2: UserPrefsDao, AddressDao, CustomerLocalDao, CartDao, RestaurantDao)
                       |-- Remote (nullable when google-services.json absent): FirebaseAuth?, FirebaseFirestore?
```

### Recommended Project Structure

```
app/src/main/java/com/foodgo/app/
├── core/
│   ├── domain/
│   │   ├── AuthInputValidator.kt         # Pure Kotlin validation: name, email, 10-digit IN phone, password
│   │   └── AddressValidator.kt           # Siliguri 734001-734015, 6-digit PIN, live RestaurantEntity matching
│   └── navigation/
│       └── FoodGoRoutes.kt               # @Serializable routes + ProtectedDestination enum + FoodGoNavHost
├── data/
│   ├── local/
│   │   ├── FoodGoDatabase.kt             # v2 with @AutoMigration(from = 1, to = 2) + AddressEntity
│   │   ├── dao/
│   │   │   ├── AddressDao.kt             # Address CRUD + atomic setDefaultAddress transaction
│   │   │   ├── UserDataDaos.kt           # Add clearFavoritesForUser / clearRecentlyViewed
│   │   │   └── UserPrefsDao.kt           # Add updateLocation(...) / setLocationConfirmed(...) helpers
│   │   └── entity/
│   │       ├── AddressEntity.kt          # Room cached customer delivery addresses
│   │       └── UserPrefsEntity.kt        # + locationConfirmed: Boolean, + activeAddressId: String?
│   ├── remote/
│   │   └── FirestoreCollections.kt       # Existing constants (USERS, ADDRESSES, ROLE_CUSTOMER, STATUS_ACTIVE)
│   └── repository/
│       ├── AuthRepository.kt             # Interface + AuthResult / UserProfile models
│       ├── AuthRepositoryImpl.kt         # FirebaseAuth? + Users/{uid} + cleanup + Room clear
│       ├── AddressRepository.kt          # Interface + ServiceabilityStatus model
│       └── AddressRepositoryImpl.kt      # Room AddressDao + Firestore Addresses sync + RestaurantDao matcher
├── di/
│   └── RepositoryModule.kt               # @Binds AuthRepository & AddressRepository
└── features/
    ├── auth/
    │   ├── SplashAuthGateScreen.kt / SplashAuthGateViewModel.kt
    │   ├── LoginScreen.kt / LoginViewModel.kt
    │   ├── RegisterScreen.kt / RegisterViewModel.kt
    │   └── ForgotPasswordScreen.kt / ForgotPasswordViewModel.kt
    ├── location/
    │   ├── LocationSelectionScreen.kt / LocationSelectionViewModel.kt
    │   └── SavedAddressesScreen.kt / SavedAddressesViewModel.kt
    └── profile/
        └── ProfileScreen.kt / ProfileViewModel.kt
```

### Pattern 1: Type-Safe Navigation Compose 2.9.7 Graph & D-01..D-04 Flows

**What:** Use `@Serializable` objects/data classes with `NavHost`, `composable<Route>`, `backStackEntry.toRoute<Route>()` (or `savedStateHandle.toRoute<Route>()` in Hilt ViewModels), and `popUpTo` with `inclusive = true` `[CITED: developer.android.com/guide/navigation/type-safe-destinations]`.

**Verified API details (from local Gradle AAR `navigation-common-android:2.9.7` `javap` inspection):**
- `NavOptionsBuilder` exposes `popUpTo(id: Int, ...)` (for `popUpTo(0) { inclusive = true }`), `popUpTo<T>(...)` (reified type-safe target), and `launchSingleTop: Boolean` `[VERIFIED: navigation-common-release.aar -> androidx.navigation.NavOptionsBuilder]`.
- `MainActivity.kt` imports `hiltViewModel` from `androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel` `[VERIFIED: MainActivity.kt:48]`.

**Example Route Definitions & Protected-Route Redirect (D-01, D-02, D-03, D-04):**
```kotlin
// Source pattern: developer.android.com/guide/navigation/type-safe-destinations
package com.foodgo.app.core.navigation

import kotlinx.serialization.Serializable

enum class ProtectedDestination {
    PROFILE,
    SAVED_ADDRESSES,
    FAVORITES,
    CHECKOUT;

    companion object {
        fun fromKey(key: String?): ProtectedDestination? =
            entries.firstOrNull { it.name == key }
    }
}

@Serializable data object SplashAuthGateRoute
@Serializable data class LocationSelectionRoute(val isOnboarding: Boolean = false)
@Serializable data class LoginRoute(val pendingDestination: String? = null)
@Serializable data class RegisterRoute(val pendingDestination: String? = null)
@Serializable data class ForgotPasswordRoute(val prefilledEmail: String? = null)
@Serializable data object MainShellRoute
@Serializable data object ProfileRoute
@Serializable data object SavedAddressesRoute
```

**Critical Backstack Transitions:**
1. **Splash -> Onboarding or MainShell (`D-02`):**
   - If `!locationConfirmed`: `navController.navigate(LocationSelectionRoute(isOnboarding = true)) { popUpTo<SplashAuthGateRoute> { inclusive = true } }`
   - Else: `navController.navigate(MainShellRoute) { popUpTo<SplashAuthGateRoute> { inclusive = true } }`
2. **Protected Action from Guest (`D-01`, `D-04`):**
   - `navController.navigate(LoginRoute(pendingDestination = destination.name))`
   - When Login or Register succeeds with `pendingDestination != null`:
     ```kotlin
     val targetRoute: Any = when (ProtectedDestination.fromKey(pendingDestination)) {
         ProtectedDestination.PROFILE -> ProfileRoute
         ProtectedDestination.SAVED_ADDRESSES -> SavedAddressesRoute
         ProtectedDestination.FAVORITES,
         ProtectedDestination.CHECKOUT,
         null -> MainShellRoute
     }
     navController.navigate(targetRoute) {
         popUpTo<LoginRoute> { inclusive = true }
         launchSingleTop = true
     }
     ```
     *Note for Phases 3–4:* `FAVORITES` and `CHECKOUT` resolve to `MainShellRoute` in Phase 2 until Phase 3/4 register those destinations, and `ProtectedDestination` already reserves their keys cleanly.
   - When Login or Register succeeds with `pendingDestination == null`:
     Navigate to `LocationSelectionRoute(isOnboarding = true)` if `!locationConfirmed`, else `MainShellRoute`, with `popUpTo<LoginRoute> { inclusive = true }`.
3. **Logout / Account Deletion (`D-03`, `AUTH-04`, `AUTH-05`):**
   ```kotlin
   navController.navigate(LoginRoute(pendingDestination = null)) {
       popUpTo(0) { inclusive = true }
       launchSingleTop = true
   }
   ```
   Wait: on `LoginRoute`, `"Continue as Guest"` navigates to `MainShellRoute` (or `LocationSelectionRoute(isOnboarding = true)` if `!locationConfirmed`) with `popUpTo<LoginRoute> { inclusive = true }` so system Back exits the app from `MainShellRoute` rather than looping back to `LoginRoute`.

### Pattern 2: Room `FoodGoDatabase` v1 -> v2 Schema Evolution

**What:** Preserve Phase 1's pre-seeded 50 restaurants and user prefs across the v1 -> v2 schema upgrade while adding `locationConfirmed` + `activeAddressId` on `UserPrefsEntity` and a new `addresses` table (`AddressEntity`).

**Current v1 Baseline (`[VERIFIED: FoodGoDatabase.kt:20-34]`, `[VERIFIED: UserPrefsEntity.kt:6-14]`):**
- `FoodGoDatabase.kt` currently sets `version = 1` and `exportSchema = true` `[VERIFIED: FoodGoDatabase.kt:31-32]`.
- `app/schemas/com.foodgo.app.data.local.FoodGoDatabase/1.json` already exists (`user_prefs` columns: `id`, `activeCity`, `activePinCode`, `vegOnlyFilter`, `notificationsEnabled`) `[VERIFIED: 1.json:515-555]`.
- `DatabaseModule.kt` currently calls `.fallbackToDestructiveMigration(dropAllTables = true)` `[VERIFIED: DatabaseModule.kt:31]`.

**Verified Room `2.8.5` Migration Options (`[CITED: developer.android.com/training/data-storage/room/migrating-db-versions]` & `[VERIFIED: room-runtime.aar -> androidx.room.migration.Migration]`):**
- **Recommended (`@AutoMigration(from = 1, to = 2)`):**
  1. Add fields to `UserPrefsEntity` with `@ColumnInfo(defaultValue = ...)`:
     ```kotlin
     @Entity(tableName = "user_prefs")
     data class UserPrefsEntity(
         @PrimaryKey
         val id: Int = 1,
         val activeCity: String = "Siliguri",
         val activePinCode: String = "734001",
         val vegOnlyFilter: Boolean = false,
         val notificationsEnabled: Boolean = true,
         @ColumnInfo(defaultValue = "0")
         val locationConfirmed: Boolean = false,
         @ColumnInfo(defaultValue = "NULL")
         val activeAddressId: String? = null
     )
     ```
  2. Add `AddressEntity` to `@Database(entities = [..., AddressEntity::class], version = 2, autoMigrations = [AutoMigration(from = 1, to = 2)], exportSchema = true)`.
  3. Run `./gradlew.bat kspDebugKotlin` to generate `app/schemas/com.foodgo.app.data.local.FoodGoDatabase/2.json` and commit both `1.json` and `2.json`.
  4. Because `AutoMigration(from = 1, to = 2)` registers a real migration path, Room executes `ALTER TABLE` + `CREATE TABLE` instead of triggering `.fallbackToDestructiveMigration(dropAllTables = true)` on 1 -> 2 upgrades. (Keep `fallbackToDestructiveMigration` only as a last resort or remove it once migrations are covered, though keeping it as fallback for unexpected dev schema jumps does not interfere when `1 -> 2` auto-migration exists.)

### Pattern 3: Firebase Auth + Firestore Security Rules Alignment

**Verified `firestore.rules` Contracts (`[VERIFIED: firestore.rules:50-99]`):**
1. **`Users/{userId}` (`firestore.rules:50-57`):**
   ```
   allow read, delete: if isOwner(userId);
   allow create: if isOwner(userId)
     && request.resource.data.role == 'CUSTOMER'
     && request.resource.data.status == 'ACTIVE';
   allow update: if isOwner(userId)
     && !request.resource.data.diff(resource.data).affectedKeys().hasAny(['role', 'status']);
   ```
   - **Register (`AUTH-01`):** Create Firebase Auth user via `createUserWithEmailAndPassword(email, password).await()`, update `UserProfileChangeRequest` `displayName` (best-effort), then write `Users/{uid}` with `userId = uid`, `name`, `email`, `phone`, `role = FirestoreCollections.ROLE_CUSTOMER` (`"CUSTOMER"`), `status = FirestoreCollections.STATUS_ACTIVE` (`"ACTIVE"`), `createdAtEpochMs = now`, `updatedAtEpochMs = now`.
     - *Edge case:* If the Firestore write fails right after `createUserWithEmailAndPassword` (e.g., transient network drop), delete the newly created Auth user or retry on next login via `ensureUserDocumentExists(user)` so the customer is never stranded without a `Users/{uid}` doc!
   - **Profile Update (`AUTH-05`):** Use partial `.update(mapOf("name" to trimmedName, "phone" to trimmedPhone, "updatedAtEpochMs" to System.currentTimeMillis())).await()` — NEVER overwrite with `.set(...)` containing `role` or `status` unless creating a missing doc.
2. **`Addresses/{addressId}` (`firestore.rules:60-66`):**
   ```
   allow read, delete: if isSignedIn() && resource.data.userId == request.auth.uid;
   allow create: if isSignedIn() && request.resource.data.userId == request.auth.uid;
   allow update: if isSignedIn()
     && resource.data.userId == request.auth.uid
     && request.resource.data.userId == request.auth.uid;
   ```
   - Every query MUST include `.whereEqualTo("userId", uid)`.
   - Every create/update payload MUST include `"userId" to uid`.
   - Switching active/default address updates `"isDefault" to true` on the target doc and `"isDefault" to false` on any previously default doc in a single `WriteBatch` (only 1 write batch = <=2 writes, Spark-friendly), while updating Room `AddressDao.setDefaultAddress(uid, addressId)` + `UserPrefsDao` immediately.
3. **Account Deletion (`AUTH-05`) Sequence (`[CITED: firebase.google.com/docs/auth/android/manage-users]` & `[VERIFIED: firestore.rules:50-142]`):**
   1. Re-authenticate first:
      ```kotlin
      val email = user.email ?: return AuthResult.Error("Email missing on account")
      val credential = EmailAuthProvider.getCredential(email, currentPassword)
      user.reauthenticate(credential).await()
      ```
   2. Delete permitted customer-owned Firestore documents **while `request.auth` is still valid**:
      - Query & batch-delete `Addresses` where `userId == uid`
      - Query & batch-delete `Notifications` where `userId == uid`
      - Query & batch-delete `Carts/{uid}/items` subcollection + `Carts/{uid}` doc
      - Query & batch-delete `CartItems` where `userId == uid`
      - Delete `Users/{uid}`
      - **NEVER** attempt to delete `Orders`, `OrderItems`, or `Payments` (`firestore.rules:121,128,141` set `allow delete: if false;`).
   3. Delete Firebase Auth account: `user.delete().await()`.
   4. Clear local Room user-scoped tables (`addresses`, `favorites`, `recently_viewed`, `cart_items`) and reset `UserPrefsEntity` (`activeAddressId = null`, reset city/PIN to `"Siliguri"` / `"734001"`).
   5. Pop backstack to `LoginRoute` with `popUpTo(0) { inclusive = true }`.

### Pattern 4: Unconfigured Firebase Guard (`google-services.json` Absent)

**Verified Existing Behavior (`[VERIFIED: FirebaseModule.kt:26-60]`, `[VERIFIED: app/build.gradle.kts:12-14]`):**
- `app/build.gradle.kts` conditionally applies `google-services` only when `app/google-services.json` exists (`if (file("google-services.json").exists())`).
- `FirebaseModule` provides `FirebaseAuth? = null` and `FirebaseFirestore? = null` plus `@Named("firebaseConfigured") Boolean = false` when `FirebaseApp.getApps(context).isEmpty()`.
- Every Auth and Address remote call in `AuthRepositoryImpl` and `AddressRepositoryImpl` must check `val auth = firebaseAuth ?: return AuthResult.FirebaseNotConfigured` so the app **never** crashes with `IllegalStateException("Default FirebaseApp is not initialized")`.
- Meanwhile, `LocationSelectionScreen` and `MainShellRoute` remain 100% functional offline using Room (`UserPrefsEntity` + 50 pre-seeded `RestaurantEntity` rows)!

### Pattern 5: Siliguri Serviceability Matching (`LOC-01`, `LOC-02`)

**Verified Seed Data (`[VERIFIED: CatalogSeedValidationTest.kt:34-56]` & Python inspection of `zomato_siliguri_seed.json`):**
- All 50 bundled restaurants have `city == "Siliguri"` and `servicePinCodes == ["734001".."734015"]`; 45 have `status == "ACTIVE"` (Open) and 5 have `status == "INACTIVE"` (Closed).
- In `RestaurantEntity`, `servicePinCodesCsv` stores comma-separated PIN codes (`"734001,734002,...,734015"`) `[VERIFIED: CatalogSeeder.kt:60]`.
- Pure Kotlin matcher `AddressValidator.evaluateServiceability(city, pinCode, restaurants)`:
  - Matches `restaurant.city.equals(city.trim(), ignoreCase = true)` AND `pinCode.trim() in restaurant.servicePinCodesCsv.split(",")`.
  - Computes `openCount` (`status == FirestoreCollections.STATUS_ACTIVE`) and `totalCount`.
  - Returns `isServiceable = totalCount > 0`.
  - Note: For any Siliguri PIN `734001..734015`, returns `isServiceable = true`, `openCount = 45`, `totalCount = 50`; for non-Siliguri cities or PINs like `700001`, returns `isServiceable = false`, `openCount = 0`, `totalCount = 0`, rendering the `SaffronSecondary` warning banner from `02-UI-SPEC.md:183`.

### Anti-Patterns to Avoid
- **Using `.set(map)` on `Users/{uid}` during Profile Edit:** Could inadvertently trigger `affectedKeys().hasAny(['role', 'status'])` or accidentally overwrite `createdAtEpochMs`. Always use `.update(mapOf("name" to ..., "phone" to ..., "updatedAtEpochMs" to ...))` on existing docs.
- **Querying `Addresses` without `.whereEqualTo("userId", uid)`:** Fails immediately with `PERMISSION_DENIED` under `firestore.rules:61`.
- **Calling `user.delete()` before Firestore cleanup:** Once `user.delete()` completes, `request.auth` becomes invalid and subsequent Firestore deletes fail with `PERMISSION_DENIED`.
- **Trying to delete `Orders` / `OrderItems` / `Payments` on Account Deletion:** `firestore.rules:121,128,141` explicitly disallow deletes; attempting it aborts account deletion.
- **Injecting concrete `FirebaseAuth` / `FirebaseFirestore` without nullable `?`:** Crashes Hilt graph construction or runtime whenever `app/google-services.json` is absent.
- **Relying on `popBackStack()` on Logout:** Leaves `MainShellRoute`, `ProfileRoute`, or `SavedAddressesRoute` in the backstack; always use `navController.navigate(LoginRoute()) { popUpTo(0) { inclusive = true } }`.

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Password hashing / session token storage | Custom SharedPreferences token cache or SHA-256 password store | `FirebaseAuth` (`currentUser`, `reauthenticate`, `sendPasswordResetEmail`) | Firebase Auth handles salted scrypt/bcrypt, token refresh, and password reset emails securely |
| Route string concatenation & Bundle arg parsing | Manual `"login?pending=$dest"` route strings | Navigation Compose `2.9.7` `@Serializable` routes + `toRoute<T>()` | Compile-time type safety and automatic SavedStateHandle restoration |
| Manual `ALTER TABLE` SQL for adding columns/tables | Hand-written `SQLite` DDL strings prone to affinity/nullability mismatch | Room `@AutoMigration(from = 1, to = 2)` + `exportSchema = true` | Room compiler verifies column types and generates exact migration DDL against `1.json` and `2.json` |
| Task-to-coroutine callback bridges | Nested `addOnSuccessListener` / `addOnFailureListener` callbacks | `kotlinx-coroutines-play-services` `.await()` inside `suspend` functions | Eliminates callback leaks and preserves structured concurrency / `CancellationException` |
| Custom currency / state / email regex reinvented in Composables | Inline regexes inside UI `@Composable` functions | `core/domain/AuthInputValidator.kt` & `AddressValidator.kt` (`android.util.Patterns` avoided in pure Kotlin so JVM tests run!) | Keeps validation pure Kotlin and 100% unit-testable without Robolectric |

**Key insight:** Avoid `android.util.Patterns.EMAIL_ADDRESS` inside pure-Kotlin validators (`AuthInputValidator`), because `android.util.Patterns` is null/stubbed in JVM unit tests when `unitTests.isIncludeAndroidResources = false` (`app/build.gradle.kts:50`). Use a standard Kotlin `Regex` instead!

## Common Pitfalls

### Pitfall 1: `android.util.Patterns` NullPointerException in JVM Unit Tests
**What goes wrong:** Using `android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()` in `AuthInputValidator` compiles fine, but throws `NullPointerException` or `RuntimeException: Method ... not mocked` in `./gradlew.bat testDebugUnitTest`.
**Why it happens:** `app/build.gradle.kts:50` sets `unitTests.isIncludeAndroidResources = false`, and Android framework static fields aren't populated on the JVM.
**How to avoid:** Use a pure Kotlin `Regex` (e.g., `^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$`) in `core/domain/AuthInputValidator.kt`.
**Warning signs:** Unit tests pass in Android Studio instrumented tests but fail on CI/Gradle `testDebugUnitTest`.

### Pitfall 2: Room Schema Version Mismatch / Missing `2.json`
**What goes wrong:** Changing `UserPrefsEntity` or adding `AddressEntity` without incrementing `version = 2` throws `IllegalStateException: Room cannot verify the data integrity`; adding `@AutoMigration(from = 1, to = 2)` without `@ColumnInfo(defaultValue = "0")` on non-null new columns fails KSP compilation.
**Why it happens:** Room `exportSchema = true` validates schema hashes and requires default values for new `NOT NULL` columns in auto-migrations.
**How to avoid:** Bump `FoodGoDatabase` to `version = 2`, annotate `locationConfirmed` with `@ColumnInfo(defaultValue = "0")`, add `AutoMigration(from = 1, to = 2)`, run `./gradlew.bat kspDebugKotlin`, and inspect/commit `app/schemas/com.foodgo.app.data.local.FoodGoDatabase/2.json`.
**Warning signs:** KSP build error mentioning `New NOT NULL column 'locationConfirmed' added with no default value`.

### Pitfall 3: Firestore `PERMISSION_DENIED` on Account Deletion or Address Read
**What goes wrong:** Account deletion fails mid-flow or Address sync returns permission errors.
**Why it happens:** Calling `user.delete()` before deleting Firestore docs; attempting to delete `Orders`; querying `Addresses` without `.whereEqualTo("userId", uid)`; or calling `.set(...)` on `Users/{uid}` without matching `role`/`status` constraints.
**How to avoid:** Strictly order `AUTH-05`: `reauthenticate` -> delete `Addresses`, `Notifications`, `Carts/{uid}/items`, `Carts/{uid}`, `CartItems`, `Users/{uid}` -> `user.delete()` -> clear Room -> `popUpTo(0)`.
**Warning signs:** `FirebaseFirestoreException: PERMISSION_DENIED` in logcat during profile save, address load, or account deletion.

### Pitfall 4: `PopUpTo` Leaving Guest/Auth Screens on Backstack
**What goes wrong:** Pressing hardware Back after logging in returns to `LoginRoute`/`RegisterRoute`, or pressing Back after Logout returns to `ProfileRoute`.
**Why it happens:** Calling `navController.navigate(ProfileRoute)` without `popUpTo<LoginRoute> { inclusive = true }`, or logging out without `popUpTo(0) { inclusive = true }`.
**How to avoid:** Encapsulate all auth-gate transitions in `FoodGoNavHost` using explicit `popUpTo` blocks matching D-01..D-04.
**Warning signs:** Pressing system Back after Logout opens `ProfileRoute` or shows a blank screen.

### Pitfall 5: Duplicate Submits & Stale UI During Async Auth/Firestore Calls
**What goes wrong:** Double-tapping `Create Customer Account` or `Confirm Account Deletion` triggers concurrent Firebase requests or double navigation calls.
**Why it happens:** ViewModels allow re-entrant clicks while an operation is already in flight.
**How to avoid:** Guard every submit function with `if (_uiState.value.isLoading) return`, disable CTA buttons (`enabled = !state.isLoading`), and drive navigation via one-shot `Channel` / `SharedFlow` events or idempotent navigation flags.

### Pitfall 6: Room `FavoriteEntity` Primary Key & Multi-User Isolation
**What goes wrong:** Look at `UserDataEntities.kt:43-48`: `FavoriteEntity` has `@PrimaryKey val restaurantId: String` and `val userId: String`. While `observeFavoriteIds(userId)` filters by `userId`, if User A logs out without clearing `favorites` and User B logs in and favorites the same `restaurantId`, `OnConflictStrategy.REPLACE` overwrites User A's row.
**Why it happens:** `restaurantId` is the sole primary key on `FavoriteEntity` `[VERIFIED: UserDataEntities.kt:44-46]`.
**How to avoid:** Clear `favorites` (for the outgoing user or all rows), `recently_viewed`, `addresses`, and `cart_items` on Logout (`AUTH-04`) and Account Deletion (`AUTH-05`). No schema change to `FavoriteEntity` is needed when Logout cleanly clears user-scoped Room data.

## Code Examples

Verified patterns from official sources and existing repo conventions:

### Room `UserPrefsEntity` + `AddressEntity` + `FoodGoDatabase` v2
```kotlin
// Follows existing Room 2.8.5 conventions in UserPrefsEntity.kt & FoodGoDatabase.kt
@Entity(tableName = "user_prefs")
data class UserPrefsEntity(
    @PrimaryKey
    val id: Int = 1,
    val activeCity: String = "Siliguri",
    val activePinCode: String = "734001",
    val vegOnlyFilter: Boolean = false,
    val notificationsEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val locationConfirmed: Boolean = false,
    @ColumnInfo(defaultValue = "NULL")
    val activeAddressId: String? = null
)

@Entity(
    tableName = "addresses",
    indices = [Index(value = ["userId"])]
)
data class AddressEntity(
    @PrimaryKey
    val addressId: String,
    val userId: String,
    val label: String,         // "Home" | "Work" | "Other"
    val addressLine: String,   // Street / Flat / Building
    val landmark: String,      // Optional ("" when omitted)
    val city: String,          // e.g., "Siliguri"
    val pinCode: String,       // 6-digit PIN string
    val isDefault: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Database(
    entities = [
        RestaurantEntity::class,
        CategoryEntity::class,
        FoodItemEntity::class,
        CouponEntity::class,
        CartItemEntity::class,
        RecentlyViewedEntity::class,
        FavoriteEntity::class,
        UserPrefsEntity::class,
        AddressEntity::class
    ],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true
)
abstract class FoodGoDatabase : RoomDatabase() {
    // ... existing DAOs ...
    abstract fun addressDao(): AddressDao
}
```

### Firebase Re-Authentication + Ordered Account Deletion (`AUTH-05`)
```kotlin
// Source pattern: firebase.google.com/docs/auth/android/manage-users + firestore.rules
suspend fun deleteCustomerAccount(currentPassword: String): AuthActionResult {
    val auth = firebaseAuth ?: return AuthActionResult.FirebaseNotConfigured
    val db = firestore ?: return AuthActionResult.FirebaseNotConfigured
    val user = auth.currentUser ?: return AuthActionResult.Error("No signed-in customer session.")
    val email = user.email ?: return AuthActionResult.Error("Account email is unavailable.")
    val uid = user.uid

    return try {
        val credential = EmailAuthProvider.getCredential(email, currentPassword)
        user.reauthenticate(credential).await()

        // Delete permitted customer-owned Firestore data BEFORE user.delete()
        deleteUserOwnedCollectionDocs(db, FirestoreCollections.ADDRESSES, uid)
        deleteUserOwnedCollectionDocs(db, FirestoreCollections.NOTIFICATIONS, uid)
        deleteUserOwnedCollectionDocs(db, FirestoreCollections.CART_ITEMS, uid)
        deleteCartSubcollectionAndDoc(db, uid)
        db.collection(FirestoreCollections.USERS).document(uid).delete().await()

        user.delete().await()
        clearLocalUserScopedData(uid, resetLocationConfirmed = false)
        AuthActionResult.Success
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: FirebaseAuthInvalidCredentialsException) {
        AuthActionResult.Error(
            "Incorrect current password. Re-enter your password to verify account ownership before deleting your FoodGo account."
        )
    } catch (e: Exception) {
        AuthActionResult.Error(mapFirebaseAuthError(e))
    }
}
```

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| String-based Compose routes (`"profile/{id}"`) | `@Serializable` object/class routes with `toRoute<T>()` | Navigation 2.8.0+ (using `2.9.7`) | Compile-time route checking, zero missing-arg runtime crashes |
| Manual `Migration(from, to)` boilerplate for simple column/table additions | `@AutoMigration(from = 1, to = 2)` with `exportSchema = true` | Room 2.4.0+ (using `2.8.5`) | Eliminates hand-written DDL mismatches between Entity and SQLite |
| `androidx.hilt.navigation.compose.hiltViewModel` | `androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel` | Hilt Navigation Compose `1.3.0` | Matches existing `MainActivity.kt:48` import cleanly |

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| A1 | `locationConfirmed` remains `true` on Logout (`AUTH-04`) so `"Continue as Guest"` on Login navigates straight to `MainShellRoute` without re-showing first-launch onboarding, while `activeAddressId` is cleared. | Architecture Patterns / Pattern 1 | Low — D-02 notes `locationConfirmed` is reversible in `UserPrefsEntity`; if user expects Logout to reset onboarding, one boolean flag toggles it. |
| A2 | On `RegisterScreen` / `AuthRepositoryImpl`, if `createUserWithEmailAndPassword` succeeds and the immediate `Users/{uid}` Firestore write fails, rolling back (`user.delete()`) or lazily creating `Users/{uid}` on next login prevents a missing profile document. | Architecture Patterns / Pattern 3 | Medium — Without fallback, a user whose network drops between Auth creation and Firestore `set()` would sign in with no `Users/{uid}` profile doc. |
| A3 | `Carts/{uid}/items` subcollection cleanup is best-effort alongside `Carts/{uid}` and top-level `CartItems` during Account Deletion (`AUTH-05`), anticipating Phase 4 cart sync schema. | Architecture Patterns / Pattern 3 | Low — `firestore.rules:85-99` permits owner read/delete on both `Carts/{uid}/items` and `CartItems`; querying empty collections costs 1 read each. |

## Open Questions

1. **MainShellRoute Phase 2 Entry Points (`MainActivity.kt` / `FoundationShellScreen`)**
   - What we know: Phase 2 plans replace `MainActivity`'s direct `FoundationShellScreen()` call with `FoodGoNavHost`, hosting `FoundationShellScreen` inside `MainShellRoute` until Phase 3 replaces it with Home Dashboard (`02-CONTEXT.md` Integration Points).
   - What's unclear: Exact UI controls on `FoundationShellScreen` to reach `ProfileRoute`, `SavedAddressesRoute`, `LocationSelectionRoute`, and `LoginRoute` (for Guest) during Phase 2 UAT.
   - Recommendation: Add clean TopAppBar / header action buttons on `MainShellRoute` (`Location` chip -> `LocationSelectionRoute`, `Profile` icon -> protected `ProfileRoute`, `Saved Addresses` action -> protected `SavedAddressesRoute`, and visible `Sign In` / `Guest` status pill) without altering Phase 1's catalog diagnostic cards.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|------------|-----------|---------|----------|
| Gradle Wrapper (`./gradlew.bat`) | Build, KSP, Unit Tests | ✓ | `Gradle 8.13` | — |
| JDK | Android/Kotlin compilation | ✓ | `OpenJDK 21.0.12.1` | — |
| `app/google-services.json` | Live Firebase Auth & Firestore | ✗ | — | `FirebaseModule` returns `null` `FirebaseAuth?`/`FirebaseFirestore?`; Guest catalog & local Room features work offline |
| Firebase CLI (`firebase`) | Local Firestore Rules Emulator (`AUTH-01..05` rules tests) | ✗ | — | Verify rules alignment via code review / unit tests; install `firebase-tools` later in Phase 5 hardening if local emulator testing is desired |

**Missing dependencies with no fallback:**
- None that block Phase 2 implementation, compilation, or JVM unit testing.

**Missing dependencies with fallback:**
- `app/google-services.json` is absent (`Test-Path app/google-services.json` returned `False`): Live Firebase Auth/Firestore calls gracefully short-circuit via `FirebaseModule` (`FirebaseNotConfigured` banner per `02-UI-SPEC.md:182`) until the developer drops `google-services.json` into `app/`.

## Validation Architecture

### Test Framework
| Property | Value |
|----------|-------|
| Framework | `JUnit 4.13.2` + `kotlinx-coroutines-test 1.10.2` + `Turbine 1.2.1` `[VERIFIED: gradle/libs.versions.toml:14-16]` |
| Config file | `app/build.gradle.kts` (`unitTests.isIncludeAndroidResources = false`) `[VERIFIED: app/build.gradle.kts:49-51]` |
| Quick run command | `./gradlew.bat testDebugUnitTest --console=plain` |
| Compile & KSP gate | `./gradlew.bat kspDebugKotlin assembleDebug --console=plain` |
| Full suite command | `./gradlew.bat testDebugUnitTest assembleDebug --console=plain` |

### Phase Requirements → Test Map
| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| AUTH-01 | Name/email/10-digit Indian phone/password validation & `Users/{uid}` `ROLE_CUSTOMER` / `STATUS_ACTIVE` payload | unit | `./gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.AuthInputValidatorTest"` | ❌ Wave 0 |
| AUTH-01, AUTH-02 | `RegisterViewModel` & `LoginViewModel` loading/error/unconfigured-Firebase/pendingDestination states | unit | `./gradlew.bat testDebugUnitTest --tests "com.foodgo.app.features.auth.*"` | ❌ Wave 0 |
| AUTH-03 | `ForgotPasswordViewModel` email validation, reset dispatch, unconfigured-Firebase guard | unit | `./gradlew.bat testDebugUnitTest --tests "com.foodgo.app.features.auth.ForgotPasswordViewModelTest"` | ❌ Wave 0 |
| AUTH-04, AUTH-05 | `ProfileViewModel` partial update (no `role`/`status`), re-auth password validation, ordered cleanup & Logout event | unit | `./gradlew.bat testDebugUnitTest --tests "com.foodgo.app.features.profile.ProfileViewModelTest"` | ❌ Wave 0 |
| LOC-01, LOC-02 | `AddressValidator` Siliguri `734001–734015` validation, non-serviceable city/PIN warning, open/total restaurant matching | unit | `./gradlew.bat testDebugUnitTest --tests "com.foodgo.app.core.domain.AddressValidatorTest"` | ❌ Wave 0 |
| LOC-01, LOC-02 | `LocationSelectionViewModel` & `SavedAddressesViewModel` active address switching, deletion fallback, Room `2.json` schema verification | unit | `./gradlew.bat testDebugUnitTest --tests "com.foodgo.app.features.location.*" --tests "com.foodgo.app.data.local.RoomSchemaValidationTest"` | ❌ Wave 0 |

### Sampling Rate
- **Per task commit:** `./gradlew.bat testDebugUnitTest --console=plain` (completed in ~19s on cold daemon, <5s warm)
- **Per wave merge:** `./gradlew.bat kspDebugKotlin testDebugUnitTest assembleDebug --console=plain`
- **Phase gate:** Full suite + `assembleDebug` green before `/gsd-verify-work`

### Wave 0 Gaps
- [ ] `app/src/test/java/com/foodgo/app/testutil/MainDispatcherRule.kt` — JUnit4 rule setting `Dispatchers.setMain(StandardTestDispatcher())` for ViewModel tests
- [ ] `app/src/test/java/com/foodgo/app/testutil/FakeRepositories.kt` — In-memory `FakeAuthRepository`, `FakeAddressRepository`, `FakeUserPrefsDao` (avoiding Mockito/MockK since none is in `libs.versions.toml`)
- [ ] `app/src/test/java/com/foodgo/app/data/local/RoomSchemaValidationTest.kt` — JVM JSON assertion verifying `app/schemas/com.foodgo.app.data.local.FoodGoDatabase/2.json` contains `user_prefs.locationConfirmed`, `user_prefs.activeAddressId`, and `addresses` table (because `isIncludeAndroidResources = false` prevents Robolectric/SQLite JNI execution on JVM)

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | yes | Firebase Auth email/password (`min 6` chars), `sendPasswordResetEmail`, `EmailAuthProvider.getCredential` re-authentication before account deletion |
| V3 Session Management | yes | Firebase Auth SDK persisted token + clean `signOut()` + Room user-scoped wipe + `popUpTo(0) { inclusive = true }` |
| V4 Access Control | yes | `firestore.rules` `isOwner(uid)`, `role == 'CUSTOMER'` / `status == 'ACTIVE'` immutable on update, `Addresses` `userId == request.auth.uid`, Guest route guards in Navigation |
| V5 Input Validation | yes | Pure-Kotlin `AuthInputValidator` & `AddressValidator` enforcing email, 10-digit Indian phone, 6-digit PIN, and required street/label fields before any remote write |
| V6 Cryptography | no | Delegated entirely to Firebase Auth SDK & Android Keystore/HTTPS transport; no custom crypto or stored passwords/cards |

### Known Threat Patterns for Android + Firebase Spark Stack

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Privilege escalation (`role` -> `"ADMIN"` on register/update) | Elevation of Privilege | `firestore.rules:52-56` enforces `role == 'CUSTOMER'` on create and forbids `role`/`status` in `affectedKeys()` on update; client uses partial `.update(name, phone, updatedAtEpochMs)` |
| Cross-user address read/tamper | Information Disclosure / Tampering | `firestore.rules:60-66` enforces `resource.data.userId == request.auth.uid`; client always filters `.whereEqualTo("userId", uid)` |
| Backstack bypass after Logout | Elevation of Privilege | `popUpTo(0) { inclusive = true }` clears every authenticated route from `NavController` backstack (`D-03`) |
| Orphaned customer PII after `user.delete()` | Information Disclosure / Repudiation | Re-authenticate first, delete `Addresses`/`Notifications`/`Carts`/`Users/{uid}` while `request.auth != null`, then call `user.delete()` and wipe Room |
| Missing `google-services.json` crash | Denial of Service | `FirebaseModule` returns nullable `FirebaseAuth?`/`FirebaseFirestore?`; repositories surface `FirebaseNotConfigured` gracefully |

## Sources

### Primary (HIGH confidence)
- Google Developer Knowledge (`documents/developer.android.com/guide/navigation/design/type-safety`, `documents/developer.android.com/guide/navigation/type-safe-destinations`, `documents/developer.android.com/guide/navigation/backstack`) — Type-safe `@Serializable` Compose routes, `toRoute<T>()`, `popUpTo` with `inclusive = true`
- Google Developer Knowledge (`documents/developer.android.com/training/data-storage/room/migrating-db-versions`, `documents/developer.android.com/training/data-storage/room/v2`) — Room `@AutoMigration(from = 1, to = 2)`, `exportSchema = true`, `@ColumnInfo(defaultValue = ...)`
- Google Developer Knowledge (`documents/firebase.google.com/docs/auth/android/manage-users`, `documents/firebase.google.com/docs/firestore/manage-data/delete-data`) — `EmailAuthProvider.getCredential`, `reauthenticate`, `user.delete()`, `sendPasswordResetEmail`, Firestore document deletion
- Local Gradle AAR `javap` inspection (`room-runtime-android:2.8.5`, `navigation-common-android:2.9.7`) — Verified `Migration` and `NavOptionsBuilder` method signatures
- Repository files read directly: `firestore.rules`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `FoodGoDatabase.kt`, `UserPrefsEntity.kt`, `UserPrefsDao.kt`, `UserDataEntities.kt`, `UserDataDaos.kt`, `DatabaseModule.kt`, `FirebaseModule.kt`, `FirestoreCollections.kt`, `MainActivity.kt`, `CatalogSeeder.kt`, `CatalogSeedValidationTest.kt`, `app/schemas/.../1.json`

### Secondary (MEDIUM confidence)
- WebSearch (`developer.android.com`, `firebase.google.com`) cross-checked against Google Developer Knowledge MCP docs

### Tertiary (LOW confidence)
- None

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — All versions verified in `gradle/libs.versions.toml` and compiled via `./gradlew.bat testDebugUnitTest`
- Architecture: HIGH — Navigation, Room v2 migration, and `firestore.rules` constraints verified against actual source files and official docs
- Pitfalls: HIGH — Identified directly from `app/build.gradle.kts`, `firestore.rules`, `UserDataEntities.kt`, and `FirebaseModule.kt`

**Research date:** 2026-11-27
**Valid until:** 2026-12-27 (stable AndroidX / Firebase BoM stack)
