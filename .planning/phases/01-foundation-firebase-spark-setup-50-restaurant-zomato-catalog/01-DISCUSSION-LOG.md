# Phase 1: Foundation, Firebase Spark Setup & 50-Restaurant Zomato Catalog - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-11-27
**Phase:** 1-Foundation, Firebase Spark Setup & 50-Restaurant Zomato Catalog
**Areas discussed:** 50-Restaurant Selection & Menus

---

## 50-Restaurant Selection & Menus

### Turn 1 — City Distribution
| Option | Description | Selected |
|--------|-------------|----------|
| Bangalore + Ahmedabad mix (25 each) | Dense sub-areas make address/area filtering realistic | |
| Bangalore only (50 restaurants) | All 50 across Bangalore localities | |
| Multi-city Indian showcase | Spread 50 across top cities | |
| You decide | Pick best city split | |
| Siliguri (custom) | Requested Siliguri / Bagdogra West Bengal | ✓ |

**User's choice:** `use kolkata` -> narrowed to `use siliguri,bagdogra` -> finalized as **50 top-rated Siliguri only (cuisine-matched dishes from food.csv/menu.csv)**.
**Notes:** Verified that Siliguri has 258 restaurants (133 rated) in `restaurant.csv` and 0 rows in `menu.csv`, whereas Bagdogra has 76 restaurants in `menu.csv`. User explicitly chose 50 top-rated Siliguri restaurants paired with cuisine-matched real Zomato dishes and INR prices from `food.csv` + `menu.csv`.

### Turn 2 — Dishes per Restaurant
| Option | Description | Selected |
|--------|-------------|----------|
| 12–16 curated dishes per restaurant (~700 total) | Balanced menu across 3–4 categories | |
| 8–10 dishes per restaurant (~450 total) | Ultra-lean catalog for faster browsing and minimal Firestore reads/writes | ✓ |
| 20–25 dishes per restaurant (~1,100 total) | Richer menus per restaurant | |

**User's choice:** `8–10 dishes per restaurant (~450 total items) — Ultra-lean catalog for faster browsing and minimal Firestore reads/writes`.

### Turn 3 — Service Area & Open/Closed Availability
| Option | Description | Selected |
|--------|-------------|----------|
| All 50 serve Siliguri (734001–734015) + 45 Open / 5 Closed | Customers can order from any Siliguri address while testing availability & out-of-area checks | ✓ |
| Strict locality/pincode split | Restaurants only deliver to immediate zone pin codes | |
| All 50 always Open and serve every address | Never blocks checkout on availability or area | |

**User's choice:** `All 50 serve Siliguri (city + Siliguri pin codes 734001–734015) with locality tags & 45 Open / 5 Closed`.

---

## the agent's Discretion

User left the remaining Phase 1 gray areas (Firebase Setup & Seeding Trigger, Local Food & Restaurant Images, App Identity/SDK/Theme/Pricing constants) to standard best-practice defaults.

## Deferred Ideas

None.
