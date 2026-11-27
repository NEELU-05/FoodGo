# Phase 2: Customer Authentication, Profile & Delivery Addresses - Context

**Gathered:** 2026-11-27
**Status:** Ready for planning

<domain>
## Phase Boundary

Phase 2 delivers complete Customer authentication (`Splash / AuthGate`, `Login`, `Register`, `Forgot Password`, `Logout`), Customer `Profile` view/edit & `Account Deletion` with personal Firestore/Room cleanup, and manual `Location Selection` & `Saved Addresses` management with active address switching and Siliguri serviceability matching (`AUTH-01`..`AUTH-05`, `LOC-01`..`LOC-02`). Restaurant discovery/search/menu screens (`Phase 3`), Cart/Checkout (`Phase 4`), and Order Tracking (`Phase 5`) belong to later phases.

</domain>

<decisions>
## Implementation Decisions

### Splash & Post-Login Routing
- **D-01:** Support **Guest browse mode** after Splash: unauthenticated users can browse public `Restaurants` and `FoodItems` catalog data, while Customer-owned actions (`Profile`, `Saved Addresses`, `Favorites`, `Cart`, and `Checkout`) prompt authentication before proceeding — **Reversibility:** costly — affects AuthGate navigation graph and protected route guards across Phases 2–4.
- **D-02:** Display the **Location Selection** screen once on first launch / initial login until the customer confirms a Siliguri PIN code (`734001–734015`) or selects/saves a delivery address; subsequent launches bypass first-run onboarding straight to the main destination — **Reversibility:** reversible — controlled by persisted confirmation flag in Room `UserPrefsEntity`.
- **D-03:** On **Logout (`AUTH-04`)**, clear the Firebase session and user-scoped local state and pop the entire Compose Navigation backstack to **Login**, offering a visible **"Continue as Guest"** button on Login so pressing system Back never navigates back into authenticated `Profile` or `Saved Addresses` screens — **Reversibility:** reversible — encapsulated in top-level `NavHost` logout action.
- **D-04:** When a **Guest** user taps a protected action (`Profile`, `Saved Addresses`, `Favorites`, or `Checkout`), carry the intended target route through `Login` / `Register` so completing authentication returns them directly to that requested destination — **Reversibility:** reversible — handled via typed pending-destination navigation state.

### the agent's Discretion
- **Address Book & Siliguri Validation (`LOC-01`, `LOC-02`):** Standard address fields (`label`: Home/Work/Other, street/flat line, landmark, city, 6-digit PIN code), Siliguri `734001–734015` quick-select chips alongside manual entry, explicit non-serviceable city/PIN warning indicator matching restaurant `serviceAreas`/`pinCodes`, and Room entity + Firestore `Addresses` sync.
- **Account Deletion & Re-authentication (`AUTH-05`):** Inline password confirmation dialog to satisfy Firebase recent-login checks before `FirebaseUser.delete()`, cleaning up customer `Users/{uid}`, `Addresses`, `Carts/{uid}`, `Notifications` (within `firestore.rules` permissions) plus Room cart/favorites/recently-viewed/prefs, then clearing backstack to Login.
- **Form UX & Unconfigured Firebase Guard:** Inline validation, disabled-while-loading submit buttons, and clear banner messaging when `FirebaseModule.provideFirebaseAuth()` returns `null` (when `app/google-services.json` is absent) while keeping Guest catalog browsing functional offline.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Project & Planning Specs
- `.planning/PROJECT.md` — Customer-only v1 scope, ₹0 Firebase Spark Plan constraints, offline/Room strategy
- `.planning/REQUIREMENTS.md` — `AUTH-01`..`AUTH-05` and `LOC-01`..`LOC-02` acceptance criteria
- `.planning/ROADMAP.md` — Phase 2 goal, UI hint (`yes`), and Phase 3 handoff boundary
- `.planning/phases/01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog/01-CONTEXT.md` — Phase 1 locked Siliguri dataset (`734001–734015`, 45 Open / 5 Closed)

### Existing Codebase Contracts (Phase 1)
- `firestore.rules` — `Users/{userId}` (`role == 'CUSTOMER'`, `status == 'ACTIVE'`, immutable `role`/`status` on update), `Addresses/{addressId}` (`userId == request.auth.uid`), public read on `Restaurants`/`Categories`/`FoodItems`
- `app/src/main/java/com/foodgo/app/data/remote/FirestoreCollections.kt` — `USERS`, `ADDRESSES`, `ROLE_CUSTOMER`, `STATUS_ACTIVE` constants
- `app/src/main/java/com/foodgo/app/di/FirebaseModule.kt` — Safe nullable `FirebaseAuth?` / `FirebaseFirestore?` providers when `google-services.json` is absent
- `app/src/main/java/com/foodgo/app/data/local/FoodGoDatabase.kt` — Room database (schema v1, `exportSchema = true`) housing `UserPrefsEntity`, `FavoriteEntity`, `CartItemEntity`, `RecentlyViewedEntity`

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `FirebaseModule.kt` (`provideFirebaseAuth()`, `provideFirebaseFirestore()`, `@Named("firebaseConfigured")`): Handles missing `google-services.json` gracefully without crashing on startup.
- `UserPrefsEntity.kt` & `UserPrefsDao.kt`: Already persists `activeCity` (`"Siliguri"`), `activePinCode` (`"734001"`), `vegOnlyFilter`, and `notificationsEnabled` locally in Room.
- `FirestoreCollections.kt`: Defines exact collection names `Users`, `Addresses`, `Carts`, `Notifications`, and constants `ROLE_CUSTOMER` / `STATUS_ACTIVE`.
- `Theme.kt`, `Color.kt`, `Type.kt` (`FoodGoTheme`): Material 3 theme tokens ready for Auth, Profile, and Address composables.

### Established Patterns
- Kotlin + Compose Material 3 + Hilt (`@HiltViewModel`, `@AndroidEntryPoint`) + Navigation Compose (`androidx.navigation` / `@Serializable` routes configured in Phase 1).
- Room entities & DAOs live under `data/local/entity/` and `data/local/dao/` (`FoodGoDatabase.kt` versioned with `exportSchema = true` — adding an `AddressEntity` or fields to `UserPrefsEntity` requires either a proper Room schema bump/migration or careful local design).

### Integration Points
- `MainActivity.kt` currently renders `FoundationShellScreen()` directly and should transition to a Navigation Compose root host (`Splash / AuthGate` → `Location Selection` → main customer shell containing the Phase 1 catalog/seed diagnostics until Phase 3 Home Dashboard replaces it).
- `FoundationViewModel.kt` / `CatalogSeeder.kt` Firestore catalog seeding remains accessible to signed-in developers until Phase 3/5 integration.

</code_context>

<specifics>
## Specific Ideas

- Allow **Guest browse** immediately after confirming first-launch Siliguri location so users can inspect the 50 Zomato restaurants even before signing up, while cleanly routing back to protected destinations (Profile, Saved Addresses, Favorites, Checkout) after signing in.
- Keep `"Continue as Guest"` easily reachable right on the Login screen after Logout.

</specifics>

<deferred>
## Deferred Ideas

None — discussion stayed within Phase 2 authentication, profile, and delivery address scope.

</deferred>

---

*Phase: 02-customer-authentication-profile-delivery-addresses*
*Context gathered: 2026-11-27*
