# Architecture Research

**Domain:** Single-APK 4-Role Android App (Kotlin, Jetpack Compose, Room, Cloud Firestore Spark Plan)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Standard Architecture

### System Overview

```
┌─────────────────────────────────────────────────────────────────────────┐
│                    Jetpack Compose UI + Navigation                      │
│  ┌──────────────┐ ┌──────────────┐ ┌──────────────┐ ┌───────────────┐  │
│  │ Customer Flow│ │Restaurant Flw│ │ Delivery Flow│ │  Admin Flow   │  │
│  └──────┬───────┘ └──────┬───────┘ └──────┬───────┘ └───────┬───────┘  │
├─────────┴────────────────┴────────────────┴─────────────────┴──────────┤
│                     ViewModels (StateFlow + MVI/MVVM)                   │
├─────────────────────────────────────────────────────────────────────────┤
│                        Domain / UseCase Layer                           │
│   OrderStateMachine   PriceRevalidator   CouponCalculator   AssetReg    │
├──────────────────────────────┬──────────────────────────────────────────┤
│     Repositories (SSOT)      │      Secondary FirebaseApp Auth          │
├──────────────┬───────────────┴──────────────┬───────────────────────────┤
│  Room DB     │      Cloud Firestore         │   FirebaseAuth (Primary)  │
│  (Cart/Cache)│  (15 Collections + Rules)    │   & NotificationManager   │
└──────────────┴──────────────────────────────┴───────────────────────────┘
```

### Component Responsibilities

| Component | Responsibility | Typical Implementation |
|-----------|----------------|------------------------|
| `AuthGate` & `AppNavHost` | Routes authenticated user to exact role root graph | Watches `AuthState` + `Users/{uid}.role`; clears backstack on role change |
| Domain Validators | Enforces business rules shared across UI & repos | Pure Kotlin `OrderStateMachine`, `CouponValidator`, `CheckoutCalculator` |
| `CartRepository` (Room + Firestore) | Instant local cart persistence + checkout price revalidation | Room `CartItemEntity` for local speed; Firestore transaction at order placement |
| `OrderRepository` | Transactional order creation & status transitions | Creates `Orders` + `OrderItems` + `Payments` + `Notifications` atomically |
| `AdminProvisioningService` | Creates Restaurant/Delivery accounts without signing out Admin | Secondary `FirebaseApp.initializeApp(context, options, "admin_provisioner")` |
| `FoodAssetRegistry` | Zero-cost image resolution from `res/drawable-nodpi/` | Static map of asset keys (`"biryani_hyderabadi"`) -> `@DrawableRes Int` |

## Recommended Project Structure

```
app/src/main/java/com/foodgo/app/
├── core/
│   ├── assets/         # FoodAssetRegistry & curated local drawable mappings
│   ├── auth/           # Primary Auth + Secondary FirebaseApp provisioner
│   ├── domain/         # OrderStateMachine, CouponValidator, PriceCalculator
│   ├── notifications/  # Android NotificationManager helper + Firestore listener
│   └── ui/             # Theme, Veg/Non-Veg badges, INR formatters, shared widgets
├── data/
│   ├── local/          # Room Database, DAOs, Entities (Cart, Cache, RecentlyViewed, Prefs)
│   ├── remote/         # Firestore DTOs & collection constants (15 collections)
│   └── repository/     # Repository interfaces & Firestore+Room implementations
├── features/
│   ├── auth/           # Splash, Login, Register, ForgotPassword
│   ├── customer/       # 26 customer screens (Home, Search, Menu, Cart, Checkout, Tracking...)
│   ├── restaurant/     # 12 restaurant screens (Dashboard, Menu CRUD, Orders...)
│   ├── delivery/       # 9 delivery screens (Dashboard, Assigned, Pickup/Delivery confirm...)
│   └── admin/          # 10 admin screens (Users, Restaurants, Drivers, Coupons, Reports, Seeder)
└── navigation/         # Role-partitioned NavGraphs (Auth, Customer, Restaurant, Delivery, Admin)
```

### Structure Rationale

- **`core/domain/`:** Keeps order state transitions, INR tax/delivery calculations, and coupon validation in pure Kotlin so unit tests verify every rule without Android/Firebase dependencies.
- **`features/<role>/`:** Cleanly isolates the 57 screens across the 4 roles so phases can ship vertical end-to-end slices independently.

## Architectural Patterns

### Pattern 1: Secondary `FirebaseApp` Provisioning (Spark Plan)
**What:** Firebase Auth's `createUserWithEmailAndPassword()` automatically signs in the newly created user on the default `FirebaseApp`. Creating a secondary `FirebaseApp` with the same `FirebaseOptions` lets an Admin create Restaurant Owner or Delivery Partner Auth accounts without interrupting their own Admin session, then immediately writes the corresponding `Users` / `Restaurants` / `DeliveryPartners` documents using the primary Admin Firestore session (and disposes/signs out the secondary instance).

### Pattern 2: Immutable `OrderItems` Snapshot + Checkout Revalidation
**What:** Before writing an order, `OrderRepository.placeOrder()` fetches live `Restaurants/{id}` (must be `ACTIVE`) and every `FoodItems/{id}` (must be `available == true`), recomputes `subtotal`, `discount` (if valid coupon), `deliveryFee`, `tax`, and `total` from live Firestore prices, and commits `Orders` + `OrderItems` (storing `foodName` and `priceSnapshot`) + `Payments` + `Coupons` usage increment inside a Firestore `WriteBatch` / `Transaction`.

### Pattern 3: Strict Order State Machine
**What:** Both Kotlin domain logic (`OrderStateMachine.canTransition(from, to, actorRole)`) and `firestore.rules` enforce legal transitions:
- Customer: `Order Placed -> Cancelled` (before preparation)
- Restaurant Owner: `Order Placed -> Restaurant Accepted | Rejected`, `Restaurant Accepted -> Preparing`, `Preparing -> Ready for Pickup`
- Delivery Partner: `Ready for Pickup -> Picked Up`, `Picked Up -> Out for Delivery`, `Out for Delivery -> Delivered`
- Payment Failed: terminal state on Demo Payment failure (or retry flow creating a new attempt).

## Data Flow

### Firestore 15-Collection Model & Ownership
1. `Users/{userId}` — `name, email, phone, role (CUSTOMER|RESTAURANT|DELIVERY|ADMIN), status`
2. `Addresses/{addressId}` — `userId, address, landmark, pinCode, isDefault`
3. `Restaurants/{restaurantId}` — `ownerId, name, description, address, servicePinCodes[], imageKey, cuisine, ratingAvg, ratingCount, status (PENDING|ACTIVE|INACTIVE)`
4. `Categories/{categoryId}` — `restaurantId, categoryName, sortOrder`
5. `FoodItems/{foodId}` — `restaurantId, categoryId, name, description, price, imageKey, availability, isVeg`
6. `Carts/{userId}` & `CartItems/{itemId}` — synced/mirrored with Room `CartItemEntity`
7. `Orders/{orderId}` — `customerId, restaurantId, partnerId?, subtotal, deliveryFee, tax, discount, total, status, paymentMethod, paymentStatus, addressSnapshot, createdAt`
8. `OrderItems/{orderItemId}` — `orderId, foodId, foodName, priceSnapshot, quantity`
9. `Payments/{paymentId}` — `orderId, customerId, amount, method (COD|DEMO), status (PENDING|DEMO_PAID|DEMO_FAILED), demoFlag: true`
10. `DeliveryPartners/{partnerId}` — `userId, name, phone, availability, status`
11. `Deliveries/{deliveryId}` — `orderId, partnerId, customerId, restaurantId, deliveryStatus, timestamps`
12. `Coupons/{couponId}` — `code, discountType, discountValue, minOrderAmount, maxDiscount, expiryDate, usageLimit, usedCount, status`
13. `Reviews/{reviewId}` — `userId, restaurantId, orderId, rating, comment, createdAt`
14. `Notifications/{notificationId}` — `userId, title, message, readStatus, createdAt`
15. `Complaints/{complaintId}` (for Help & Support §4.4 & §6.1.25) — `userId, orderId?, subject, message, status, adminNote`

## Suggested Build Order

1. **Foundation & Firebase/Room Core** (Gradle, Hilt, Compose Theme, Asset Registry, Room DB, Firebase Auth + Firestore Security Rules, Seed Schema)
2. **Auth & Role-Based Navigation** (Splash, Login, Customer Register, Forgot Password, Role Router + 4 empty/shell dashboards, Admin Secondary Auth Provisioner)
3. **Catalog, Discovery & Restaurant Menu** (Admin Demo Seeder, Restaurant Profile/Category/Menu CRUD, Customer Home/Search/Filters/Details/Favorites)
4. **Customer Cart, Addresses, Coupons & Checkout** (Room Cart + conflict guard, Addresses + service-area check, Coupon validator, Checkout revalidation, COD + Demo Payment)
5. **Multi-Role Order Lifecycle & Delivery** (Restaurant Incoming Orders & Prep status, Admin Platform Orders & Manual Delivery Assignment, Delivery Partner Queue & Pickup/Delivered confirmations, Customer Live Tracking)
6. **Engagement, Hardening & Academic Polish** (Order History, Reviews restricted to Delivered orders, In-App + Local Notifications, Help & Support, Admin Reports, Account Deletion, Security Rules emulator tests, APK release verification)

---
*Architecture research for: FoodGo Android App*
*Researched: 2026-11-27*
