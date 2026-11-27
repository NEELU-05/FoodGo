# FitTrack

## What This Is

FitTrack is an Android personal fitness tracking mobile application that helps users monitor their daily physical activities and build healthier habits in one place. Users can track steps, distance, activity duration, workouts, calories consumed and burned, water intake, and sleep duration, backed by customizable fitness goals, reminders, and visual progress reports across 15 core screens.

## Core Value

Users can reliably log and monitor their daily fitness activities, workouts, hydration, and progress against personal targets from a single, easy-to-understand dashboard—with strict per-account data isolation and graceful offline/permission-denied handling.

## Requirements

### Validated

(None yet — ship to validate)

### Active

- [ ] Email/password authentication (sign up, log in, log out, password reset, account deletion) via Firebase Authentication
- [ ] Onboarding profile setup and editing (name, age/DOB, height, weight, fitness goal, activity level, preferred measurement units)
- [ ] Unified Dashboard displaying daily steps, distance, calories burned, water consumed, workout duration, sleep duration, and daily goal completion
- [ ] Daily step, walking distance, and active duration tracking via Android Health Connect / device step sensors with manual entry fallback
- [ ] Workout recording and Workout History across 7 categories (Walking, Running, Cycling, Gym, Yoga, Strength Training, Other) with duration, date/time, calories, and notes
- [ ] Calorie tracking distinguishing consumed calories (food entries) from burned calories (workouts and estimated activity expenditure)
- [ ] Daily water intake tracking with quick-add common serving sizes, goal progress, remaining target, and optional reminders
- [ ] Manual sleep tracking (sleep start time, wake-up time, calculated duration, sleep history, manual corrections)
- [ ] Customizable Fitness Goals (daily steps, daily water, weekly workouts, daily activity, sleep duration) with completion progress
- [ ] Progress Reports (daily, weekly, monthly summaries; workout history charts; water intake history; step count trends; goal completion stats)
- [ ] Notification reminders (water, workouts, walking/activity, sleep schedule, goal progress) and Settings / Profile management
- [ ] Offline-first local persistence (Room Database) synced with user-scoped Cloud Firestore records

### Out of Scope

- Smartwatch and wearable device synchronization — deferred to post-v1 (Section 12)
- AI-powered workout recommendations and personalized fitness suggestions — deferred to post-v1
- Camera-based food recognition and barcode-based food logging — deferred to post-v1
- Automatic sleep tracking — deferred to post-v1 (manual entry in v1)
- Social fitness sharing and fitness challenges — deferred to post-v1
- iOS application — Android-only for v1; iOS deferred to future version
- Administrative dashboard — single Registered User role only in v1

## Context

- Full Product Requirements Document saved in [PRD.md](../PRD.md) (16 sections, 15 screens, 9 proposed development phases).
- Target users include beginners, students, working professionals, fitness enthusiasts, and general users seeking a unified, approachable daily tracker.
- Key privacy and reliability principles: explain permissions (activity recognition, Health Connect, notifications) before requesting them; clearly distinguish estimated vs. measured calorie values; prevent duplicate activity/sync records; handle poor connectivity and denied permissions gracefully.
- All personal data must be strictly isolated by authenticated user ID (`userId`) across both Room and Cloud Firestore security rules.

## Constraints

- **Platform**: Android only for v1 — iOS considered for a future version
- **Mobile Stack**: Kotlin + Jetpack Compose — confirmed per PRD Section 9
- **Backend & Auth**: Firebase Authentication, Cloud Firestore, Firebase Cloud Messaging (FCM) — confirmed per PRD Section 9
- **Local Storage**: Room Database — required for offline resilience and restart persistence
- **Activity Data**: Android Health Connect / supported device sensors with manual entry fallback — required for permission-denial and unsupported-device resilience
- **Privacy & Security**: Minimal permissions with rationale prompts, explicit Health Connect consent, strict per-user Firestore access rules, and account deletion support

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Kotlin + Jetpack Compose + Firebase + Room + Health Connect | Confirmed PRD Section 9 proposed stack for native Android performance and offline-capable cloud sync | — Pending |
| Include all 15 PRD screens in v1 (Must-Have + Calorie, Sleep, Notifications) | User confirmed full v1 scope rather than deferring Calorie, Sleep, and Notifications to v2 | — Pending |
| Fine / PRD-aligned phase slicing (8–10 phases) | Aligns roadmap structure closely with PRD Section 14's 9 development phases | — Pending |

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
