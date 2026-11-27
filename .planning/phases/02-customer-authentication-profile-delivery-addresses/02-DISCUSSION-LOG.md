# Phase 2: Customer Authentication, Profile & Delivery Addresses - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-11-27
**Phase:** 02-customer-authentication-profile-delivery-addresses
**Areas discussed:** Splash & Post-Login Routing

---

## Splash & Post-Login Routing

### Q1: Unauthenticated entry from Splash / AuthGate

| Option | Description | Selected |
|--------|-------------|----------|
| Strict Login gate (Recommended) | Splash checks Firebase session; unauthenticated users land on Login/Register before Home | |
| Guest browse mode | Allow browsing Restaurants/Menus before login, then require sign-in for Favorites/Addresses/Cart/Orders | ✓ |
| You decide | Pick the cleanest AuthGate pattern for FoodGo's Spark rules | |

**User's choice:** Guest browse mode
**Notes:** Matches `firestore.rules` public catalog read rules (`Restaurants`, `Categories`, `FoodItems`) while keeping personal collections gated behind `auth.uid`.

### Q2: When Location Selection appears

| Option | Description | Selected |
|--------|-------------|----------|
| Directly to Home with default Siliguri 734001 (Recommended) | Show active location chip in the top bar; open Location Selection anytime or at checkout | |
| First-launch Location Selection screen | Show Location Selection once after Splash/Login until user picks or confirms a Siliguri PIN/address | ✓ |
| Mandatory address creation after Register | Require saving at least one address right after registration before entering Home | |
| You decide | Choose the smoothest flow with UserPrefsEntity defaults | |

**User's choice:** First-launch Location Selection screen
**Notes:** Ensures customers confirm or choose their Siliguri PIN/address on first launch before browsing.

### Q3: Post-Logout destination (`AUTH-04`)

| Option | Description | Selected |
|--------|-------------|----------|
| Clear backstack to Login with 'Continue as Guest' (Recommended) | Pressing Back closes the app instead of returning to Profile/Addresses | ✓ |
| Clear backstack to Guest Home | Drop directly to Home in Guest mode after clearing user state and auth session | |
| You decide | Standard AUTH-04 logout routing behavior | |

**User's choice:** Clear backstack to Login with 'Continue as Guest'
**Notes:** Preserves clean backstack clearing while still giving one-tap Guest re-entry.

### Q4: Redirect after Guest signs in from a protected action

| Option | Description | Selected |
|--------|-------------|----------|
| Redirect back to the protected screen after login (Recommended) | Tapping Profile/Addresses/Favorites as a Guest signs in and opens that screen directly | ✓ |
| Always land on Home after login | Clear backstack to Home regardless of which action triggered Login | |
| You decide | Choose the cleanest navigation flow for Guest-to-Customer upgrades | |

**User's choice:** Redirect back to the protected screen after login
**Notes:** Seamless conversion from Guest browse into Profile, Saved Addresses, Favorites, or Checkout.

---

## the agent's Discretion

- **Address Book & Siliguri PIN Handling:** Standard Indian delivery address form (`Home`/`Work`/`Other` labels, street, landmark, city, 6-digit PIN), Siliguri `734001–734015` matching, non-serviceable warning, and Room + Firestore sync.
- **Account Deletion & Data Cleanup:** Inline password re-authentication confirmation, Firestore + Room customer data cleanup, and clean session/backstack reset.
- **Form UX & Missing `google-services.json` Mode:** Inline validation, duplicate-submit locks, and graceful unavailable-Auth handling when `FirebaseAuth` is `null`.

## Deferred Ideas

None — discussion stayed within Phase 2 scope.
