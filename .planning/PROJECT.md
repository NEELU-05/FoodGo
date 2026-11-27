# FoodGo

## What This Is

FoodGo is a zero-cost, customer-facing multi-restaurant food ordering Android application built for the Indian market using Kotlin and Jetpack Compose on the Firebase Spark Plan. It enables customers to discover 50 real Zomato-sourced restaurants with authentic menus and INR prices, manage a Room-backed cart, apply coupons, check out with Cash on Delivery or Demo Payment, and track order progression end-to-end on a single APK.

## Core Value

A customer can reliably discover restaurants, manage a validated INR cart, place Cash on Delivery or Demo Payment orders, and watch live order progression through delivery, notifications, and post-delivery reviews—all within ₹0 Firebase Spark Plan limits.

## Requirements

### Validated

(None yet — ship to validate)

### Active

- [ ] Customer-only authentication (email/password login, registration assigning `CUSTOMER` role, password reset, logout with backstack clear, profile management, account deletion)
- [ ] Curated 50-restaurant catalog sourced directly from `ShaikhBorhanUddin/Zomato-Data-Analysis` (`restaurant.csv` + `menu.csv` + `food.csv`) with real ratings, cuisines, INR dish prices, and `Veg`/`Non-veg` tags, paired with bundled local drawable assets
- [ ] Location selection & saved delivery addresses (manual entry with landmark and pin code, active address switching, service-area/city matching)
- [ ] Customer discovery & search (Home Dashboard with popular/top-rated/recommended restaurants and categories, Restaurant Listing with cuisine/price/rating/veg/availability filters, unified Search, Restaurant Details, categorized Food Menu, Food Details, Favorites)
- [ ] Single-restaurant Room-backed cart with quantity controls, conflict dialog, Offers & Coupons validation, itemized INR subtotal/delivery/GST/discount breakdown, and live Firestore price/availability checkout revalidation
- [ ] Dual payment options: Cash on Delivery (COD, status `Pending`) and clearly labeled Demo Payment (simulated `Demo Paid` / `Demo Failed` with `demoFlag = true` and zero real money)
- [ ] End-to-end order lifecycle with unique IDs, immutable `OrderItems` snapshots, `OrderStateMachine` transitions, live Order Tracking, client-side Demo Order Lifecycle Simulator (replacing separate Restaurant/Delivery apps & Cloud Functions on Spark Plan), Order History, and Order Details
- [ ] Customer engagement: Reviews & Ratings (restricted to eligible `Delivered` orders), In-App Notifications + local Android `NotificationManager` alerts via Firestore listeners, Help & Support, Settings, and Room offline caching
- [ ] Cloud Firestore Security Rules enforcing customer data isolation, read-only public catalog, immutable `role` fields, and Spark-Plan quota discipline

### Out of Scope

- Restaurant Owner Android dashboard & 12 screens (PRD §6.2) — excluded per user decision to build Customer-only app in v1
- Delivery Partner Android dashboard & 9 screens (PRD §6.3) — excluded per user decision to build Customer-only app in v1
- Administrator Android dashboard & 10 screens (PRD §6.4) — excluded per user decision to build Customer-only app in v1
- Paid Google Cloud / Firebase Blaze integrations (Cloud Functions, Cloud Storage, server-triggered FCM pushes) — excluded to guarantee ₹0 Firebase Spark Plan compliance
- Google Maps API, live GPS tracking, and real payment gateways — manual address + Demo Payment used in v1

## Context

- **Dataset source**: Direct Zomato dataset (`ShaikhBorhanUddin/Zomato-Data-Analysis`) — selecting **50** top restaurants from the 12,013 restaurants that have complete matching `menu.csv` + `food.csv` rows (real dish names, INR prices, `Veg`/`Non-veg` tags, ratings, addresses).
- **Image strategy**: Food and restaurant images are bundled inside the Android app as compressed local WebP drawable assets mapped by cuisine/dish category via `FoodAssetRegistry` — zero Firebase Cloud Storage usage.
- **Demo lifecycle without multi-role apps**: Because v1 is strictly the Customer app on ₹0 Spark Plan (no Cloud Functions, no separate Restaurant/Delivery UIs), a client-side Demo Order Lifecycle Simulator advances placed orders cleanly through `Order Placed → Restaurant Accepted → Preparing → Ready for Pickup → Picked Up → Out for Delivery → Delivered` in Firestore so Order Tracking, local notifications, and Delivered-only reviews work live on one device.
- **Workspace state**: Greenfield repository (`PTA`) with `.planning/config.json` and `.planning/research/` initialized.

## Constraints

- **Budget**: ₹0 total expenditure — Firebase Spark Plan only; no paid APIs, cloud functions, maps, or payment gateways
- **Tech Stack**: Kotlin, Jetpack Compose, Android Studio, Firebase Authentication, Cloud Firestore, Room Database, Android Notification Manager, local drawable assets
- **Scope**: Strictly the **Customer app** (26 customer screens from PRD §6.1) + **50 direct Zomato restaurants**
- **Security**: Firestore Security Rules restricting writes to customer-owned records, immutable `role = "CUSTOMER"`, read-only catalog/coupons, no stored card secrets
- **Data Integrity**: `OrderItems` snapshot food name & price at checkout; checkout revalidates live availability/prices; duplicate submits blocked; `Payment Failed` orders excluded from active progression

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Customer-only Android app in v1 (omit Restaurant, Delivery, Admin UIs) | Explicit user scope narrowing to focus on a complete, polished Customer experience | — Pending |
| 50 direct Zomato restaurants + exact `menu.csv`/`food.csv` menus | Every selected restaurant has authentic dishes, INR prices, Veg/Non-veg tags, and ratings while staying far under Spark Plan write/read limits | — Pending |
| Client-side Demo Order Lifecycle Simulator for Tracking & Reviews | Enables full 7-step tracking, notifications, and Delivered-only reviews on Spark Plan without Restaurant/Delivery apps or Cloud Functions | — Pending |
| Bundled local WebP drawables via `FoodAssetRegistry` | Zero Firebase Cloud Storage cost; works offline with Room cache | — Pending |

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
*Last updated: 2026-11-27 after scope update (Customer-only app + 50 direct Zomato restaurants)*
