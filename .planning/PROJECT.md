# FoodGo

## What This Is

FoodGo is a customer-facing Android mobile food ordering application for the Indian market, built with Kotlin, Jetpack Compose, Firebase, Google Maps Platform, and Razorpay Test Mode. It enables customers to discover nearby restaurants, browse menus seeded from internet food datasets, customize and manage their cart, pay via Cash on Delivery or Razorpay sandbox, and track live order progress end-to-end.

## Core Value

A customer can reliably discover restaurants, place an order with validated INR pricing, pay via Cash on Delivery or Razorpay Test Mode, and track their order status end-to-end.

## Business Context

- **Customer**: Consumers in India ordering food online via Android smartphones
- **Revenue model**: Platform commission / delivery fee per completed order (simulated in v1 sandbox)
- **Success metric**: Order completion rate, payment verification reliability, and end-to-end checkout-to-delivery flow stability
- **Strategy notes**: v1 focuses exclusively on a polished Customer Android app backed by real Firebase services and automated Cloud Function order lifecycle simulation so the full ordering experience can be demonstrated without separate Restaurant or Delivery apps

## Requirements

### Validated

(None yet — ship to validate)

### Active

- [ ] Customer authentication with email/password registration, login, logout, password reset, and profile management
- [ ] Location selection and saved delivery addresses integrated with Google Maps Platform and restaurant delivery availability validation
- [ ] Internet-seeded restaurant and food catalog in Cloud Firestore (sourced from TheMealDB / Unsplash Indian dishes) with INR (`₹`) pricing, availability flags, and Pure-Veg / dietary metadata
- [ ] Home discovery (nearby, popular, top-rated, recommended, recently viewed, Order Again) with cuisine, price range, rating, Pure-Veg, and delivery time filters
- [ ] Search across restaurant names, food items, and cuisines, plus Restaurant Details, Food Menu, and Food Details screens
- [ ] Cart management with add/remove/quantity controls, single-restaurant cart conflict handling, server-side price/availability revalidation, and itemized INR subtotal, delivery fee, and GST calculation
- [ ] Checkout and Payment supporting Cash on Delivery (COD) and Razorpay Test Mode Android SDK with Firebase Cloud Function signature verification and payment status tracking
- [ ] Order lifecycle management with unique order IDs, immutable order-item price/name snapshots, automated Cloud Function order-status progression for end-to-end demos, Order Tracking, Order History, and Order Details
- [ ] Push notifications via Firebase Cloud Messaging (FCM) for order/payment updates plus in-app Notifications screen with promotional notification preferences
- [ ] Customer engagement and support screens: Favorites, Ratings & Reviews (restricted to eligible delivered orders), Help & Support, and Settings

### Out of Scope

- Restaurant Management Android app / screens (10 screens in PRD §5.2) — deferred to v2; v1 uses seeded Firestore catalogs and Cloud Function order lifecycle simulation
- Delivery Partner Android app / screens (8 screens in PRD §5.3) — deferred to v2; delivery assignment and progression simulated via Cloud Functions
- Administrator management portal / screens (PRD §4.4) — deferred to v2; administration handled via Firebase Console in v1
- Offers and Coupons system (Screen 17 & PRD Could Have) — deferred to v2 to keep v1 checkout and pricing validation focused
- Live GPS delivery partner tracking, AI food recommendations, scheduled/group ordering, loyalty points, subscriptions, multi-language support, and voice search (PRD §13) — deferred to v2+

## Context

- **Target market**: India — currency formatted in INR (`₹`), Pure-Veg / non-veg indicators expected by Indian users, UPI/Card via Razorpay Test Mode alongside Cash on Delivery.
- **Data sourcing**: Because this is a self-contained project without live restaurant partners, restaurant listings and dish catalogs are seeded into Cloud Firestore from internet food sources (TheMealDB API + Unsplash food imagery / curated Indian dishes) via a repeatable seed pipeline.
- **Order simulation**: Cloud Functions validate cart totals, verify Razorpay test signatures, and run an automated demo order-progression pipeline (`Order Placed → Restaurant Accepted → Food Preparing → Ready for Pickup → Picked Up → Out for Delivery → Delivered`) so tracking and FCM notifications work live on a single device.
- **Workspace state**: Greenfield repository (`PTA`) starting fresh with no existing Android or backend codebase yet.

## Constraints

- **Tech stack (Android)**: Kotlin with Jetpack Compose — mandatory per PRD §10
- **Tech stack (Backend & Services)**: Firebase (Authentication, Cloud Firestore, Firebase Storage, Firebase Cloud Messaging, Cloud Functions), Google Maps Platform, Razorpay Android SDK (Test Mode) — mandatory per PRD §10 & user scoping
- **Security**: Role-based Firestore security rules, customers restricted to own orders/carts/addresses, no payment secrets stored in the Android client, server-side price revalidation and Razorpay signature verification in Cloud Functions
- **Data integrity**: Order items must snapshot food name and price at purchase time so later catalog edits never alter historical orders
- **Reliability**: Prevent duplicate order submissions, handle payment failures and network interruptions gracefully

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Customer-only Android app in v1 (defer Restaurant, Delivery, Admin screens to v2) | Delivers a complete, polished end-to-end customer ordering experience faster without multi-app UI overhead | — Pending |
| Include all Customer screens except Offers/Coupons (keep Favorites, Notifications, Help & Support, Settings) | Covers 23 of 24 PRD customer screens while keeping checkout free of coupon complexity in v1 | — Pending |
| Seed Cloud Firestore from internet food datasets (TheMealDB + Unsplash Indian dishes) | Provides realistic dish photos, categories, and INR menus reliably without rate-limit or missing-price issues | — Pending |
| Razorpay Test Mode SDK + Firebase Cloud Function verification (alongside COD) | Enables authentic Indian UPI/Card checkout UX without requiring live merchant KYC; server-side verification preserves security architecture | — Pending |
| Cloud Function automated order lifecycle simulation | Allows full real-time Order Tracking and FCM push notifications to be tested and demoed without separate Restaurant/Delivery apps | — Pending |

## Evolution

This document evolves at phase transitions and milestone boundaries.

**After each phase transition** (via `/gsd-transition`):
1. Requirements invalidated? → Move to Out of Scope with reason
2. Requirements validated? → Move to Validated with phase reference
3. New requirements emerged? → Add to Active
4. Decisions to log? → Add to Key Decisions
5. "What This Is" still accurate? → Update if drifted

**After each milestone** (via `/gsd-complete-milestone`):
1. Full review of all sections
2. Core Value check — still the right priority?
3. Audit Out of Scope — reasons still valid?
4. Update Context with current state

---
*Last updated: 2026-11-27 after initialization*
