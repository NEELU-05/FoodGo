# Requirements: FoodGo

**Defined:** 2026-11-27
**Core Value:** A customer can reliably discover restaurants, manage a validated INR cart, place Cash on Delivery or Demo Payment orders, and watch live order progression through delivery, notifications, and post-delivery reviews—all within ₹0 Firebase Spark Plan limits.

## v1 Requirements

Requirements for the v1.0 Customer-only academic release seeded with 50 direct Zomato restaurants.

### Foundation, 50-Restaurant Seed & Local Assets

- [x] **FOUND-01**: Android project configured with Kotlin, Jetpack Compose Material 3, Hilt, Room, Navigation Compose, and Firebase Spark Plan (`google-services.json` setup & integration)
- [x] **FOUND-02**: Curated 50 direct Zomato restaurants with exact `menu.csv` + `food.csv` dishes (real ratings, cuisines, addresses, INR prices, `Veg`/`Non-veg` tags) bundled as a seed asset and idempotently seeded into Cloud Firestore
- [x] **FOUND-03**: Compressed local restaurant and dish drawable assets mapped via a reusable `FoodAssetRegistry` by cuisine/category (zero Firebase Cloud Storage dependency)
- [x] **FOUND-04**: Room database caches the 50 Zomato restaurants, menus, recently viewed dishes, user preferences, and local cart with offline/reconnect synchronization

### Customer Authentication & Profile

- [ ] **AUTH-01**: Customer can register with name, email, phone, and password (strictly assigning `CUSTOMER` role)
- [ ] **AUTH-02**: Customer can log in with email/password on Login screen and persist session across app restarts via Splash/AuthGate
- [ ] **AUTH-03**: Customer can trigger a password reset email from the Forgot Password screen
- [ ] **AUTH-04**: Customer can log out cleanly with full navigation backstack clearing
- [ ] **AUTH-05**: Customer can view/update Profile information (with `role` immutable) and delete their account with personal Firestore/Room data cleanup

### Location & Delivery Addresses

- [ ] **LOC-01**: Customer can manually enter and save multiple delivery addresses (street/address line, landmark, city/pin code) on Location Selection and Saved Addresses
- [ ] **LOC-02**: Customer can select or switch their active delivery address and see matching city/service-area restaurant availability

### Discovery, Search, Filtering & Menus

- [ ] **DISC-01**: Home Dashboard displays popular, top-rated, newly added, and recommended restaurants, food categories, featured dishes, and active offers
- [ ] **DISC-02**: Restaurant Listing supports filtering by cuisine type, cost-for-two/price band, minimum rating, Veg-only/Non-veg, and availability
- [ ] **DISC-03**: Search screen searches across restaurant names, dish names, and cuisines with fast matching results
- [ ] **DISC-04**: Customer can view Restaurant Details, categorized Food Menu, and Food Details (local image, description, INR price, Veg/Non-veg badge, availability)
- [ ] **DISC-05**: Customer can save/unsave favorite restaurants and manage them on the Favorites screen

### Cart, Coupons & Checkout

- [ ] **CART-01**: Customer can add items to a single-restaurant Room-backed cart, adjust quantities (+/-), remove items, and resolve restaurant-switch conflict prompts
- [ ] **CART-02**: Customer can browse Offers & Coupons and apply/remove a coupon code validated for active status, expiry date, usage limit, minimum order amount, and max discount cap
- [ ] **CART-03**: Cart and Checkout display itemized INR prices, subtotal, delivery fee, applicable taxes, coupon discount, and final payable amount
- [ ] **CART-04**: Before order placement, Checkout revalidates live restaurant status, item availability, and current Firestore prices, and blocks duplicate submissions

### Payment & Order Placement

- [ ] **PAY-01**: Customer can select Cash on Delivery (`COD`), creating the order with payment status `Pending`
- [ ] **PAY-02**: Customer can select Demo Payment on a clearly labeled demonstration screen (no real money processed) and simulate Success (`Demo Paid`, `demoFlag = true`) or Failure (`Demo Failed`)
- [ ] **PAY-03**: Successful placement generates a unique order ID, writes immutable `OrderItems` snapshots (`foodName`, `priceSnapshot`, `quantity`), and opens Order Confirmation
- [ ] **PAY-04**: Simulated payment failure records a `Payment Failed` / `Demo Failed` record for history without advancing an unpaid order as active

### Order Tracking, Lifecycle Simulator & History

- [ ] **ORD-01**: Order Tracking displays live 7-step progress (`Order Placed → Restaurant Accepted → Preparing → Ready for Pickup → Picked Up → Out for Delivery → Delivered`) via Firestore listeners
- [ ] **ORD-02**: Client-side Demo Order Lifecycle Simulator (for single-APK academic demonstration on Spark Plan) advances active orders safely through legal `OrderStateMachine` transitions and updates COD payment status on delivery
- [ ] **ORD-03**: Customer can cancel an eligible `Order Placed` order and view all historical orders (`Delivered`, `Rejected`, `Cancelled`, `Payment Failed`) in Order History and Order Details

### Reviews, Notifications, Support & Security

- [ ] **ENG-01**: Customer can rate restaurants and submit written reviews exclusively for eligible `Delivered` orders and view previous reviews
- [ ] **ENG-02**: Customer receives In-App Notification records and local Android `NotificationManager` alerts on order/payment updates while connected
- [ ] **ENG-03**: Customer can report issues on Help & Support and configure application preferences on Settings
- [x] **ENG-04**: Cloud Firestore Security Rules enforce customer ownership isolation (`customerId == auth.uid`), read-only catalog/coupons, immutable `role` fields, valid order transitions, and Spark-Plan read discipline

## v2 Requirements

Deferred beyond the Customer-only v1.0 release.

### Multi-Role & Paid Integrations

- **FUT-01**: Restaurant Owner Android module & screens (12 screens in PRD §6.2)
- **FUT-02**: Delivery Partner Android module & screens (9 screens in PRD §6.3)
- **FUT-03**: Administrator Android module & screens (10 screens in PRD §6.4)
- **FUT-04**: Real payment gateway integration, Google Maps live GPS tracking, and server-triggered FCM Cloud Functions

## Out of Scope

| Feature | Reason |
|---------|--------|
| Restaurant Owner, Delivery Partner & Admin UI modules | Explicitly excluded in v1 per user scoping ("only customer app") |
| Paid Cloud Functions / Cloud Storage / Google Maps | Violates ₹0 budget & Firebase Spark Plan constraint |
| Real payment gateway & card storage | Simulated Demo Payment + COD only in v1 |
| Multi-restaurant single cart | Excluded by PRD §7.7; single-restaurant cart per order |
| Full 40,953 / 12,013 dataset bulk upload | Spark Plan 20k/day write cap; curated 50 Zomato restaurants used instead |

## Traceability

| Requirement | Phase | Status |
|-------------|-------|--------|
| FOUND-01 | Phase 1 | Complete |
| FOUND-02 | Phase 1 | Complete |
| FOUND-03 | Phase 1 | Complete |
| FOUND-04 | Phase 1 | Complete |
| AUTH-01 | Phase 2 | Pending |
| AUTH-02 | Phase 2 | Pending |
| AUTH-03 | Phase 2 | Pending |
| AUTH-04 | Phase 2 | Pending |
| AUTH-05 | Phase 2 | Pending |
| LOC-01 | Phase 2 | Pending |
| LOC-02 | Phase 2 | Pending |
| DISC-01 | Phase 3 | Pending |
| DISC-02 | Phase 3 | Pending |
| DISC-03 | Phase 3 | Pending |
| DISC-04 | Phase 3 | Pending |
| DISC-05 | Phase 3 | Pending |
| CART-01 | Phase 4 | Pending |
| CART-02 | Phase 4 | Pending |
| CART-03 | Phase 4 | Pending |
| CART-04 | Phase 4 | Pending |
| PAY-01 | Phase 4 | Pending |
| PAY-02 | Phase 4 | Pending |
| PAY-03 | Phase 4 | Pending |
| PAY-04 | Phase 4 | Pending |
| ORD-01 | Phase 5 | Pending |
| ORD-02 | Phase 5 | Pending |
| ORD-03 | Phase 5 | Pending |
| ENG-01 | Phase 5 | Pending |
| ENG-02 | Phase 5 | Pending |
| ENG-03 | Phase 5 | Pending |
| ENG-04 | Phase 1 & Phase 5 | Complete |

**Coverage:**
- v1 requirements: 31 total
- Mapped to phases: 31
- Unmapped: 0 ✓

---
*Requirements defined: 2026-11-27*
*Last updated: 2026-11-27 after Customer-only + 50 Zomato restaurants scoping*
