# Feature Research

**Domain:** Multi-Role Food Ordering Android Application (Customer, Restaurant Owner, Delivery Partner, Administrator)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Feature Landscape

### Table Stakes (Users Expect These)

Features users assume exist across the 4 FoodGo roles. Missing these makes the academic demo feel incomplete.

| Feature | Why Expected | Complexity | Notes |
|---------|--------------|------------|-------|
| Role-routed Auth (Login, Customer Signup, Reset, Logout, Account Delete) | Core security & role isolation across 4 personas | MEDIUM | Public signup creates `CUSTOMER` only; non-customer accounts created/approved by Admin |
| Manual Delivery Address & Service-Area Match | Users need to know if a restaurant delivers to their pin code/area | LOW | Multiple saved addresses in Firestore + default selection in Room/Firestore |
| Home Discovery, Search & Dietary Filters | Finding restaurants & dishes fast (Veg/Non-Veg, cuisine, price, rating) | MEDIUM | Indian market expects explicit Veg (green square/dot) and Non-Veg (red/brown) indicators |
| Single-Restaurant Cart + Conflict Prompt | Preventing accidental mixed-restaurant carts | MEDIUM | Room-persisted cart; prompts "Clear cart & add from new restaurant?" on mismatch |
| Checkout Revalidation & Tax/Fee Breakdown | Prevents ordering unavailable items or stale prices | MEDIUM | Re-read `FoodItems` & `Restaurants.status` from Firestore before order transaction |
| COD + Clearly Labeled Demo Payment | Satisfies academic demo without real money | LOW | COD sets `Pending`; Demo Payment offers simulated Success (`Demo Paid`) / Failure (`Demo Failed`) |
| 7-Step Order Lifecycle + Terminal States | Live visibility from `Order Placed` to `Delivered` | HIGH | Enforced state machine preventing invalid jumps; preserves `Rejected`, `Cancelled`, `Payment Failed` |
| Restaurant Dashboard, Menu CRUD & Order Processing | Restaurants must manage items, availability & accept/reject/prep orders | HIGH | Includes local asset picker for food images and category management |
| Delivery Partner Assigned Queue & Handoff Flow | Drivers need pickup address, customer address, and Picked Up / Delivered actions | MEDIUM | Scoped strictly to orders assigned to `partnerId` |
| Admin Dashboard, Approvals, Manual Driver Assignment & Reports | Central governance without Cloud Functions | HIGH | Approve/deactivate restaurants, manage users/partners, assign drivers, view stats |
| Offers & Coupons (Admin CRUD + Cart Validation) | Expected discount workflow in food ordering | MEDIUM | Validates active status, expiry date, usage limit, min order amount, max discount cap |
| Ratings & Reviews (Delivered Orders Only) | Trust & feedback loop | LOW | Enforces `order.status == DELIVERED` and one review per order |
| In-App Notifications + Local Android Alerts | Alerts users on order/delivery status updates while app runs | MEDIUM | Firestore `Notifications` collection + `NotificationManager` local notifications |

### Differentiators (Competitive Advantage)

| Feature | Value Proposition | Complexity | Notes |
|---------|-------------------|------------|-------|
| Admin One-Tap Demo Catalog Seeder | Makes academic evaluation effortless on a fresh Firebase project | LOW | Seeds sample Indian restaurants, categories, dishes, and coupons idempotently |
| Secondary FirebaseAuth Instance for Admin Provisioning | Lets Admin create Restaurant/Delivery accounts in-app without signing out | MEDIUM | Uses secondary `FirebaseApp` instance cleanly on Spark Plan |
| Offline-Resilient Room Cache + Recently Viewed | Home/menu browsing stays snappy and survives brief drops | MEDIUM | Caches restaurants & recently viewed items in Room; Firestore remains source of truth |
| Help & Support Complaint Workflow | Closes customer-to-admin feedback loop inside the app | LOW | Customers submit issue tickets; Admin reviews & resolves in Admin Dashboard |

### Anti-Features (Commonly Requested, Often Problematic)

| Feature | Why Requested | Why Problematic | Alternative |
|---------|---------------|-----------------|-------------|
| Live Google Maps / GPS Tracking | Familiar from Zomato/Swiggy | Requires Google Cloud billing/API keys, violating ₹0 Spark constraint | Clear step-by-step status timeline + structured address/landmark view |
| Server-side FCM Push via Cloud Functions | Background push when app is killed | Cloud Functions require Blaze billing plan & external keys | Firestore real-time listeners + `NotificationManager` + In-App Notifications |
| Multi-Restaurant Split Checkout | Ordering drinks + dinner together | Complicates delivery partner assignment, fees, and coupon math | Single-restaurant cart with clear conflict switch dialog |
| Real UPI/Card Payment Gateway | Feels "production" | Requires merchant KYC, business registration, and server webhooks | Transparent Demo Payment screen with simulated Success/Failure states |

## Feature Dependencies

```
Role Auth & Users Collection
    ├──requires──> Role-Routed Navigation (Customer / Restaurant / Delivery / Admin)
    ├──requires──> Admin Restaurant Approval & Demo Seeder
                       └──requires──> Restaurant Menu & Categories
                                          └──requires──> Customer Discovery, Search & Favorites
                                                             └──requires──> Room Cart & Coupon Validation
                                                                                └──requires──> Checkout + Payment (COD / Demo)
                                                                                                   └──requires──> Order Lifecycle (Restaurant -> Admin Assign -> Delivery)
                                                                                                                      └──requires──> Reviews (Delivered Only) + Notifications
```

## MVP Definition

### Launch With (v1)
All 4 roles and 57 PRD screens covering:
- [x] Customer: Auth, Addresses, Discovery/Filters/Search, Menu/Details, Favorites, Cart, Coupons, Checkout/COD/Demo Payment, Tracking, History, Reviews, Notifications, Help & Support, Settings
- [x] Restaurant Owner: Profile/Service Area, Categories, Menu CRUD + Local Asset Picker, Availability Toggle, Incoming Orders (Accept/Reject/Preparing/Ready), History, Settings
- [x] Delivery Partner: Assigned Deliveries, Pickup/Customer Details, Pickup & Delivery Confirmation, History, Profile, Settings
- [x] Administrator: Customer/Restaurant/Delivery Management, Restaurant Approval, Controlled Account Provisioning, Platform Orders, Manual Delivery Assignment, Coupons, Reviews/Complaints Moderation, Reports, Demo Seeder

### Future Consideration (v2+)
- Automated Cloud Function push notifications (FCM server triggers)
- Google Maps & live GPS driver tracking
- Real payment gateway (Razorpay/UPI) & automated driver dispatch

## Feature Prioritization Matrix

| Feature | User Value | Implementation Cost | Priority |
|---------|------------|---------------------|----------|
| Role Auth + Navigation + Firestore Rules | HIGH | MEDIUM | P1 |
| Customer Discovery + Menu + Room Cart | HIGH | MEDIUM | P1 |
| Checkout + Revalidation + COD/Demo Payment | HIGH | MEDIUM | P1 |
| Restaurant Menu & Order Management | HIGH | HIGH | P1 |
| Admin Approvals + Manual Driver Assignment | HIGH | HIGH | P1 |
| Delivery Partner Pickup/Delivery Flow | HIGH | MEDIUM | P1 |
| Coupons, Reviews & In-App Notifications | MEDIUM | MEDIUM | P2 (included in v1) |
| Demo Seeder & Help/Support | MEDIUM | LOW | P2 (included in v1) |

## Sources

- FoodGo PRD v1.0 (§4–§9, §16–§18)
- Indian food-tech UX conventions (Veg/Non-Veg indicators, INR `₹`, pin-code delivery checks)

---
*Feature research for: FoodGo Android App*
*Researched: 2026-11-27*
