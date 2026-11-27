# Pitfalls Research

**Domain:** Multi-Role Android Food Ordering App on Firebase Spark Plan (No Cloud Functions)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Critical Pitfalls

### Pitfall 1: Admin Creating Restaurant/Delivery Accounts Signs Out the Admin
**What goes wrong:** Calling `FirebaseAuth.getInstance().createUserWithEmailAndPassword()` while logged in as Admin immediately replaces the active auth session with the newly created Restaurant or Delivery user.
**Why it happens:** Firebase Client Auth SDK maintains a single active user per `FirebaseApp` instance, and there are no Cloud Functions Admin SDK calls on Spark Plan.
**How to avoid:** Initialize a dedicated secondary `FirebaseApp` (`FirebaseApp.initializeApp(context, defaultApp.options, "ProvisionerApp")`) to create the user, read its `uid`, immediately sign out the secondary instance, and write the `Users/{uid}` document from the primary Admin Firestore session.
**Warning signs:** Admin gets redirected to Login or Restaurant Dashboard right after clicking "Create Partner".
**Phase to address:** Phase 2 (Auth & Role Provisioning) and Admin User/Partner Management.

---

### Pitfall 2: Role Self-Escalation & Unchecked Client Writes in `firestore.rules`
**What goes wrong:** Without Cloud Functions, all writes come from the Android client. Permissive rules allow a customer to edit `Users/{uid}.role` to `"ADMIN"`, forge `total = 1.0`, mark an order `"DELIVERED"`, or read another restaurant's orders.
**Why it happens:** Developers rely on UI hiding instead of Firestore Security Rules validation.
**How to avoid:** Enforce strict `firestore.rules`:
- Public user create only allowed if `request.resource.data.role == "CUSTOMER"` and `status == "ACTIVE"`.
- Users cannot update their own `role` or `status` fields (`!request.resource.data.diff(resource.data).affectedKeys().hasAny(['role', 'status'])`).
- Only `ADMIN` can create/modify non-customer `Users`, `Coupons`, `Deliveries` assignment, and `Restaurants.status`.
- Only `RESTAURANT` owner (`resource.data.ownerId == request.auth.uid`) can mutate their menu or transition order `Order Placed -> Accepted/Rejected -> Preparing -> Ready for Pickup`.
- Only assigned `DELIVERY` partner can transition `Ready for Pickup -> Picked Up -> Out for Delivery -> Delivered`.
**Warning signs:** Any `allow write: if request.auth != null;` rule in `firestore.rules`.
**Phase to address:** Phase 1/2 (initial rules) and Phase 6 (full rules audit + emulator verification).

---

### Pitfall 3: Firebase Spark Plan Quota Exhaustion (50k Reads / 20k Writes Daily)
**What goes wrong:** Unbounded `addSnapshotListener` calls inside Compose `@Composable` functions or unpaginated full-collection fetches burn thousands of reads during testing/demo.
**Why it happens:** Listeners attached on recomposition or never removed on navigation/background re-fetch entire collections repeatedly.
**How to avoid:**
- Attach Firestore `callbackFlow` listeners strictly inside ViewModel/Repository scopes using `SharingStarted.WhileSubscribed(5_000)`.
- Cache restaurants & menus in Room with TTL/explicit refresh and use `limit()` pagination on listings and order history.
- Keep `OrderItems` scoped by `orderId` or subcollection/query index rather than reading all platform `OrderItems`.
**Warning signs:** Rapidly climbing Firestore read counts in Firebase Console during single-device testing.
**Phase to address:** Phase 1 (repository/Room caching architecture) and every feature phase.

---

### Pitfall 4: Stale Room Cart Prices / Availability & Duplicate Order Submissions
**What goes wrong:** Customer adds an item to Room cart at ₹180; restaurant disables the item or changes price to ₹220; customer checks out and creates an order with stale price, or double-taps "Place Order" creating two identical orders.
**Why it happens:** Trusting local Room cache at checkout and lacking idempotency/loading-lock on the Place Order button.
**How to avoid:**
- Disable button immediately on submit (`isPlacingOrder` state) and generate a deterministic/client-supplied `orderId` per checkout session.
- Re-read `Restaurants/{id}` and every `FoodItems/{id}` from Firestore right before committing the order batch; abort and notify customer if availability or price changed.
**Warning signs:** Double orders in Firestore or unavailable items appearing in Restaurant Incoming Orders.
**Phase to address:** Phase 4 (Cart & Checkout).

---

### Pitfall 5: Navigation Backstack Leaks Across Role Switches / Logout
**What goes wrong:** User logs out from Restaurant/Admin and logs in as Customer, and pressing Android Back returns to an Admin screen.
**Why it happens:** Navigating to a new role destination without clearing the entire backstack (`popUpTo(graph.id) { inclusive = true }`).
**How to avoid:** Use a top-level `AuthGate` switching between disjoint `NavHost` roots (or clearing backstack with `launchSingleTop = true` and `popUpTo(0) { inclusive = true }`) driven by reactive `AuthUiState`.
**Warning signs:** Back button exposes previous user's dashboard after logout.
**Phase to address:** Phase 2 (Role-Based Navigation).

---

### Pitfall 6: Demo Payment Flag Ambiguity & Invalid Payment State Transitions
**What goes wrong:** A `Demo Failed` payment leaves an active order in `Order Placed`, or Demo Payment records look indistinguishable from settled transactions.
**Why it happens:** Order creation and payment simulation aren't coupled cleanly.
**How to avoid:** If user picks Demo Payment and triggers simulated Failure, either do not advance order past `Payment Failed` (immutable terminal failure record for history) and keep cart or allow retry as a fresh order; always set `demoFlag = true` and `paymentStatus = "DEMO_PAID" | "DEMO_FAILED"` on `Payments` and `Orders`.
**Warning signs:** Restaurant sees orders whose payment actually failed.
**Phase to address:** Phase 4 & Phase 5.

## Pitfall-to-Phase Mapping

| Pitfall | Prevention Phase | Verification |
|---------|------------------|--------------|
| Admin sign-out on user creation | Phase 2 | Admin creates Restaurant/Delivery user and stays signed in as Admin |
| Firestore Rules privilege escalation | Phase 1 & Phase 6 | Emulator / Rules unit check denies customer role edit & cross-restaurant reads |
| Spark Plan read explosion | Phase 1 & Phase 3 | Listeners scoped to `WhileSubscribed`; Room serves cached catalog |
| Stale cart price / duplicate order | Phase 4 | Checkout aborts on unavailable item; double-tap creates only 1 order |
| Backstack leak on role switch | Phase 2 | Press hardware Back after logout -> exits app, never returns to prior role |
| Demo payment failure leaking to kitchen | Phase 4 & Phase 5 | Restaurant Incoming Orders filters out `Payment Failed` orders |

## Sources

- Firebase Auth & Cloud Firestore official documentation (multi-app auth, Spark Plan quotas, Security Rules)
- Android Jetpack Compose & Navigation best practices

---
*Pitfalls research for: FoodGo Android App*
*Researched: 2026-11-27*
