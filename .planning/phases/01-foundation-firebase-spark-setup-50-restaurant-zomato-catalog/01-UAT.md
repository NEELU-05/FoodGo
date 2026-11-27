---
status: testing
phase: 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog
source: [01-VERIFICATION.md]
started: 2026-11-27T13:35:00Z
updated: 2026-11-27T13:35:00Z
---

## Current Test

number: 1
name: Live Firebase Spark Project & Idempotent Firestore Seeding (01-USER-SETUP.md / Backstop Truth)
expected: |
  App banner updates from 'Firebase: Pending google-services.json' to 'Firebase: Ready (Spark)'. Firestore receives 50 Restaurants, 93 Categories, 450 FoodItems, 7 Coupons, and AppMeta/catalog_seeded in <= 450-op WriteBatch commits; tapping again reports AlreadySeeded with 1 read.
awaiting: user response

## Tests

### 1. Live Firebase Spark Project & Idempotent Firestore Seeding (01-USER-SETUP.md / Backstop Truth)
expected: App banner updates from 'Firebase: Pending google-services.json' to 'Firebase: Ready (Spark)'. Firestore receives 50 Restaurants, 93 Categories, 450 FoodItems, 7 Coupons, and AppMeta/catalog_seeded in <= 450-op WriteBatch commits; tapping again reports AlreadySeeded with 1 read.
result: [pending]

### 2. On-Device Material 3 Shell & Offline Room Persistence Check
expected: Screen renders FoodGoTheme, displays '50 Siliguri Restaurants | 450 Dishes | 45 Open / 5 Closed', renders the local Biryani WebP card, and retains the selected Siliguri PIN code (734001-734015) across app restarts.
result: [pending]

### 3. Judgment-Tier Prohibitions Confirmation
expected: Human sign-off on all 7 audited prohibitions (zero paid Blaze/Maps/payment SDKs, zero raw CSVs/HTTP URLs in assets, <= 450-op idempotent batches, offline startup without network, PAYMENT_FAILED terminal lock, and no permissive/mutable-role firestore.rules).
result: [pending]

## Summary

total: 3
passed: 0
issues: 0
pending: 3
skipped: 0
blocked: 0

## Gaps
