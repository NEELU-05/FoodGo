# Feature Research

**Domain:** Personal Fitness Tracker Mobile Application (FitTrack)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Feature Landscape

### Table Stakes (Users Expect These)

Features users assume exist across the 15 PRD screens. Missing these makes FitTrack feel incomplete.

| Feature | Why Expected | Complexity | Notes |
|---------|--------------|------------|-------|
| Splash & Persistent Session Routing | Instant launch into Dashboard when authenticated, or Login when signed out | LOW | Use Android SplashScreen API + Auth state observer |
| Email/Password Auth + Password Reset | Standard account security and cross-device recovery | LOW | Firebase Auth (`signUp`, `signIn`, `sendPasswordResetEmail`, `signOut`, `delete`) |
| Onboarding Profile Setup | Personalizes goals, calorie estimates, distance stride, and units (`metric`/`imperial`) | LOW | Name, age/DOB, height, weight, fitness goal, activity level, preferred units; editable in Profile |
| Daily Fitness Dashboard | Single-glance daily status across all pillars | MEDIUM | Displays steps, distance, burned calories, water, workout duration, sleep duration, goal completion + quick navigation |
| Step, Distance & Active Duration Tracking | Core passive fitness value; must work even if Health Connect is denied | MEDIUM | Health Connect `StepsRecord` / `DistanceRecord` + `Sensor.TYPE_STEP_COUNTER` fallback + manual entry |
| Workout Recording & History | Users want to log exercises and inspect past sessions | MEDIUM | 7 PRD categories (Walking, Running, Cycling, Gym, Yoga, Strength Training, Other), duration, date/time, calories, notes, filterable history |
| Water Intake Tracking | Daily hydration habit with zero-friction logging | LOW | Quick-add serving presets (e.g., 250ml, 500ml, 750ml / oz equivalents), daily goal, remaining calculation |
| Fitness Goals Management | Targets drive motivation and Dashboard completion rings | LOW | Daily steps, daily water, weekly workouts, daily active minutes, sleep duration; live % completion |
| Progress Reports (Charts) | Visual feedback over daily/weekly/monthly windows | MEDIUM | Step trends, workout history charts, water intake history, goal completion stats via Vico |
| Calorie Tracking (Consumed vs Burned) | Users expect energy-in / energy-out clarity | MEDIUM | Food name + estimated calories + quantity; workout/activity burned calories; explicit **Estimated** vs **Measured** badge |
| Manual Sleep Tracking | Sleep duration completes the daily wellness picture | LOW | Sleep start & wake-up time picker, midnight-crossing duration calc, history list, manual edits |
| Reminders & Notification Preferences | Habit consistency depends on timely nudges | MEDIUM | Per-category toggles & schedules (water, workout, walking/activity, sleep, goal progress) |
| Profile, Settings & Account Deletion | Required for privacy compliance and user control | MEDIUM | Unit switching, notification prefs, Health Connect consent toggle, account deletion (Auth + Firestore + Room purge) |

### Differentiators (Competitive Advantage in v1)

| Feature | Value Proposition | Complexity | Notes |
|---------|-------------------|------------|-------|
| Transparent "Estimated vs. Measured" Calorie Tagging | Builds user trust (explicitly required by PRD §5.6) instead of pretending manual/MET guesses are lab-accurate | LOW | Visual tag/badge distinguishing Health Connect / sensor data vs MET/user estimates |
| Graceful Permission-Denial & Manual Fallback Mode | App stays 100% usable on devices without Health Connect or when users decline sensors | MEDIUM | Explicit rationale sheets + seamless manual entry fallback on Activity Tracker |
| Offline-First Room Cache with Conflict-Free Sync | Instant UI updates on spotty gym/outdoor connectivity with zero data loss | HIGH | Local Room writes first, background WorkManager sync to Firestore |

### Anti-Features (Commonly Requested, Often Problematic for v1)

| Feature | Why Requested | Why Problematic | Alternative |
|---------|---------------|-----------------|-------------|
| Full Nutrition Macro Database / Barcode Scanner | Seems natural next to Calorie Tracker | Huge external API cost, regional food DB maintenance, scope explosion | Simple food name + estimated calories + quantity in v1; defer barcode/AI camera to v2 |
| Continuous Background GPS Map Tracking | Runners like route maps | Battery drain, foreground location permissions, map SDK billing | Use step-derived / Health Connect distance in v1 |
| Social Feeds, Leaderboards & Challenges | Drives engagement in mature apps | Requires moderation, public user profiles, abuse/privacy controls | Keep strict single-user data isolation in v1; defer social to v2 |
| Admin Web Dashboard | Habitual in multi-role specs | Explicitly excluded in PRD §6; adds auth/hosting surface area | Registered User role only |

## Feature Dependencies

```
Auth & Account Isolation
    ├──> Onboarding & Profile (units, height, weight, targets)
    │       ├──> Fitness Goals (targets)
    │       ├──> Activity Tracker (stride/distance & unit formatting)
    │       └──> Calories Tracker (MET/profile-based estimates)
    ├──> Workout Tracker ──> Workout History ──> Progress Reports
    ├──> Water Tracker ──> Notifications (water reminders)
    └──> Dashboard (aggregates Activity + Workouts + Calories + Water + Sleep + Goals)
```

## MVP Definition

Per user confirmation, **all 15 PRD screens** (Must-Have + Calorie Tracking, Sleep Tracking, and Notifications) are committed for **v1**, while PRD Section 12 enhancements (smartwatch/wearables, AI recommendations, camera/barcode food logging, automatic sleep tracking, social challenges) are **v2+ / Out of Scope**.

## Sources

- FitTrack [PRD.md](../../PRD.md) Sections 4, 5, 6, 11, 12, 13
- Standard Android Health Connect & consumer fitness app UX patterns

---
*Feature research for: FitTrack Android Mobile Application*
*Researched: 2026-11-27*
