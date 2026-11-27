# Project Research Summary

**Project:** FitTrack — Personal Fitness Tracker Mobile Application
**Domain:** Android Personal Fitness & Wellness Tracking (Kotlin / Jetpack Compose / Firebase / Room / Health Connect)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Executive Summary

FitTrack is a greenfield Android personal fitness tracking application encompassing 15 screens: Splash, Login/Sign Up, Onboarding, Dashboard, Activity Tracker, Workout Tracker, Calories Tracker, Water Tracker, Sleep Tracker, Fitness Goals, Progress Reports, Workout History, Notifications, Profile, and Settings. Research confirms the PRD Section 9 stack—Kotlin with Jetpack Compose (`compose-bom:2026.11.01`), Firebase (`firebase-bom:35.2.0` for Auth, Cloud Firestore, and FCM), Room (`2.8.5`), Health Connect (`1.1.0`), Hilt, WorkManager, and Vico (`3.3.1`)—is the current industry-standard Android architecture for an offline-first fitness tracker.

The recommended approach is an offline-first, single-source-of-truth architecture where Compose ViewModels observe local Room `Flow`s exclusively, client-generated UUIDs prevent duplicate records during offline/online sync retries, and every entity carries `userId` for strict account isolation in both Room queries and Firestore Security Rules. Activity tracking should prioritize Health Connect (`getCurrentDeviceDataSource()`) with a graceful fallback to hardware `Sensor.TYPE_STEP_COUNTER` (tracking reboot baselines) and manual entry when permissions are denied or unsupported.

Key risks identified in research include Health Connect cold-start / Synthetic Package Name step-attribution quirks, `TYPE_STEP_COUNTER` cumulative-since-reboot double counting, WorkManager + `@HiltWorker` misconfiguration, midnight-crossing sleep duration math, and Android 13+ notification permission restrictions. Addressing these in the architecture and phase plan up front keeps execution clean and aligned with PRD acceptance criteria.

## Key Findings

### Recommended Stack

- **UI & Language:** Kotlin (K2) + Jetpack Compose BOM `2026.11.01` (`compileSdk` 37, AGP `9.1.1+`), Material 3, Navigation Compose.
- **Local & Cloud Data:** Room `2.8.5` (offline-first source of truth) + DataStore Preferences + Firebase BOM `35.2.0` (Auth, Cloud Firestore, FCM).
- **Fitness & Charts:** Android Health Connect `1.1.0` (`androidx.health.connect:connect-client`, replacing deprecated Google Fit APIs) + Vico `3.3.1` (`compose-m3`) for daily/weekly/monthly trend charts.
- **DI & Background Work:** Hilt (`@HiltViewModel`, `@HiltWorker` with `Configuration.Provider`) + WorkManager for background Firestore sync and local habit reminders.

### Expected Features

- **Committed v1 Scope (All 15 PRD Screens):** Authentication (register, login, logout, password reset, account deletion), Onboarding, Dashboard, Activity Tracker (steps/distance/duration + manual fallback), Workout Tracker + History (7 categories), Calories Tracker (Consumed vs Burned with clear **Estimated** vs **Measured** labeling), Water Tracker (presets + goal progress), Sleep Tracker (manual start/wake + history + edits), Fitness Goals, Progress Reports (daily/weekly/monthly charts), Notifications (per-category reminders), Profile & Settings.
- **Deferred to v2+ / Out of Scope:** Wearables/smartwatch sync, AI workout/personalized suggestions, camera/barcode food recognition, automatic sleep detection, social challenges/sharing, iOS app, admin panel.

### Architecture Approach

- **Clean Layered MVVM + Offline-First Repositories:** Compose UI → `@HiltViewModel` → Domain Use Cases (unit conversion, goal %, calorie estimation, sleep duration) → Repositories → Room (UI source of truth) + Firestore (remote sync) + Health Connect / Step Sensor adapters.
- **Vertical + PRD-Aligned Phasing:** Fine-grained phase breakdown (9 phases) matching PRD Section 14 while ensuring each phase delivers verifiable, end-to-end testable increments.

### Critical Pitfalls

1. **Health Connect SPN & Cold-Start:** Do not filter steps by `"android"`; use `getCurrentDeviceDataSource()`, wrap availability checks, and provide manual fallback when denied.
2. **Step Counter Reboot Baseline & Double Counting:** Subtract boot-relative `TYPE_STEP_COUNTER` baseline and tag records by source so Health Connect, sensor, and manual entries never double-count.
3. **Sync Duplicates & Data Leaks:** Use client-side UUIDs + `userId` scoping on every Room query and Firestore Security Rule, plus full local/cloud wipe on account deletion.
4. **Sleep Midnight Rollover & Date Bucketing:** Handle `wakeTime <= sleepStartTime` rollover cleanly using `Instant` / `LocalDateTime` and consistent local `LocalDate` bucketing.
5. **Android 13+ Notifications & `@HiltWorker`:** Request `POST_NOTIFICATIONS` with rationale and wire `HiltWorkerFactory` via `Configuration.Provider`.

## Implications for Roadmap

Based on research and the user's choice of fine, PRD-aligned phasing (aligned with PRD Section 14's 9 phases):

1. **Phase 1: Requirement Analysis & UI/UX Design Foundation** — Screen architecture, navigation map (15 screens), design system tokens, permission rationale flows, Estimated vs Measured visual spec.
2. **Phase 2: Project Setup & Database Architecture** — Android Gradle/Compose/Hilt/Firebase/Room setup, all 9 Room entities + DAOs, DataStore, Firestore security rules, offline-first sync foundation.
3. **Phase 3: Authentication & User Profile** — Splash Screen routing, Login/Sign Up, password reset, Onboarding flow, Profile viewing/editing, account isolation.
4. **Phase 4: Dashboard & Activity Tracking** — Unified Dashboard overview + Activity Tracker with Health Connect `1.1.0`, `TYPE_STEP_COUNTER` baseline fallback, and manual entry.
5. **Phase 5: Workout, Water & Calorie Tracking** — Workout Tracker (7 categories) + Workout History, Water Tracker (presets + remaining goal), Calories Tracker (Consumed vs Burned with Estimated/Measured distinction).
6. **Phase 6: Sleep Tracking, Goals & Progress Reports** — Manual Sleep Tracker (start/wake/history/corrections), Fitness Goals CRUD + progress calculation, Progress Reports (Vico daily/weekly/monthly charts).
7. **Phase 7: Notifications & Settings** — Notifications screen, WorkManager/FCM reminders (water, workouts, walking, sleep, goals) with Android 13+ `POST_NOTIFICATIONS` handling, Settings (units, privacy/consent controls, account deletion).
8. **Phase 8: Testing & Bug Fixing** — Unit tests (domain math, ViewModels), Room/Firestore emulator isolation & offline-sync tests, UI tests across all 15 screens, permission-denial & edge-case QA.
9. **Phase 9: Final Deployment & Release Readiness** — ProGuard/R8 rules, release signing config, Health Connect Play declaration checklist, final acceptance criteria verification.

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | Current 2026 Compose BOM, Firebase BOM, Room, Health Connect, Vico versions verified via search |
| Features | HIGH | Directly grounded in FitTrack PRD Sections 4–6, 11–13 |
| Architecture | HIGH | Standard Android Architecture + offline-first Room/Firestore pattern |
| Pitfalls | HIGH | Verified 2026 Health Connect SPN/permissions and Android sensor/WorkManager behaviors |

## Sources

- [STACK.md](./STACK.md)
- [FEATURES.md](./FEATURES.md)
- [ARCHITECTURE.md](./ARCHITECTURE.md)
- [PITFALLS.md](./PITFALLS.md)
- [PRD.md](../../PRD.md)

---
*Research completed: 2026-11-27*
*Ready for roadmap: yes*
