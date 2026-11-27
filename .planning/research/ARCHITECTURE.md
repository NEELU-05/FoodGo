# Architecture Research

**Domain:** Android Personal Fitness Tracking Mobile Application (FitTrack)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Standard Architecture

### System Overview

```
┌────────────────────────────────────────────────────────────────────┐
│                    Presentation Layer (Jetpack Compose)            │
│  Splash │ Auth │ Onboarding │ Dashboard │ Trackers (5) │ Reports   │
│  Workout History │ Goals │ Notifications │ Profile │ Settings      │
│                         ↕ StateFlow / UiEvents                     │
│                    ViewModels (@HiltViewModel)                     │
├────────────────────────────────────────────────────────────────────┤
│                      Domain Layer (Use Cases & Models)             │
│  GoalProgressCalculator │ CalorieEstimator │ UnitConverter         │
│  ActivityAggregator │ SleepDurationCalculator                      │
├────────────────────────────────────────────────────────────────────┤
│                     Data Layer (Offline-First Repos)               │
│  AuthRepo │ UserRepo │ ActivityRepo │ WorkoutRepo │ CalorieRepo    │
│  WaterRepo │ SleepRepo │ GoalRepo │ NotificationRepo │ SyncEngine  │
├──────────────────────┬───────────────────────┬─────────────────────┤
│   Local Source       │   Remote Source       │  Device / OS        │
│   Room Database      │   Cloud Firestore     │  Health Connect     │
│   (Single Source     │   Firebase Auth       │  Step Sensor        │
│    of Truth for UI)  │   FCM                 │  WorkManager/Alarm  │
└──────────────────────┴───────────────────────┴─────────────────────┘
```

### Component Responsibilities

| Component | Responsibility | Typical Implementation |
|-----------|----------------|------------------------|
| Compose UI + Navigation | 15 screens, Material 3 UI, permission rationale dialogs, Vico charts | Single-activity `MainActivity`, nested `NavHost` (auth graph vs main bottom-nav graph) |
| ViewModels | Expose immutable `StateFlow<UiState>`, validate inputs, trigger use cases | `@HiltViewModel`, `viewModelScope`, `SharingStarted.WhileSubscribed(5_000)` |
| Domain Use Cases | Pure Kotlin business logic (unit conversion, sleep duration across midnight, daily goal %, MET calorie estimation) | Pure Kotlin classes — 100% JVM unit-testable without Android framework |
| Offline-First Repositories | Coordinate Room reads/writes first, queue dirty records for Firestore sync, enforce `userId` scoping | Repository interfaces in domain/data; Room `Flow` as UI source of truth |
| Room Database | Persistent local cache for all 9 PRD entities with `syncStatus` (`SYNCED`, `PENDING`, `DELETED`) and `userId` | Room `2.8.5` with DAOs returning `Flow<List<...>>` |
| Cloud Firestore + Auth | User-scoped cloud backup (`users/{uid}/...`), authentication, password reset, account deletion | Firebase BOM `35.2.0` + strict Firestore Security Rules (`request.auth.uid == userId`) |
| Health Connect & Sensor Adapter | Read aggregated daily steps/distance from Health Connect (`1.1.0`), fallback to `Sensor.TYPE_STEP_COUNTER` or manual input | `HealthConnectManager` checking SDK status, dynamic data source, and permission state |
| Notification & Sync Workers | Scheduled local reminders + background Firestore sync | `@HiltWorker` + `WorkManager` + Android Notification Channels |

## Recommended Project Structure

```
app/src/main/java/com/fittrack/app/
├── FitTrackApp.kt              # @HiltAndroidApp + Configuration.Provider (WorkManager)
├── MainActivity.kt             # SplashScreen API + root Compose NavHost
├── core/
│   ├── designsystem/           # Theme, colors, typography, reusable cards, badges (Estimated/Measured)
│   ├── model/                  # Domain models & enums (WorkoutType, GoalType, UnitSystem, CalorieSource)
│   ├── common/                 # Result wrapper, date/time helpers, UnitConverter
│   └── permissions/            # Health Connect & Notification permission state helpers
├── data/
│   ├── local/
│   │   ├── FitTrackDatabase.kt # Room DB + TypeConverters
│   │   ├── dao/                # DAOs for User, Goal, Activity, Workout, Food, Water, Sleep, Notification
│   │   ├── entity/             # Room @Entity classes (with userId & syncState)
│   │   └── preferences/        # DataStore (onboarding flag, units, sensor boot baseline)
│   ├── remote/
│   │   ├── AuthDataSource.kt   # FirebaseAuth wrapper
│   │   └── FirestoreSyncDataSource.kt # User-scoped Firestore collections
│   ├── health/
│   │   ├── HealthConnectDataSource.kt # HealthConnectClient 1.1.0 queries + permission contract
│   │   └── StepSensorDataSource.kt    # TYPE_STEP_COUNTER fallback
│   └── repository/             # Offline-first repository implementations
├── domain/
│   └── usecase/                # GoalProgress, CalorieEstimator, SleepDuration, Export/Sync
├── worker/
│   ├── FirestoreSyncWorker.kt  # @HiltWorker periodic/one-shot dirty record sync
│   └── ReminderWorker.kt       # Local reminder notification trigger
└── feature/
    ├── splash/
    ├── auth/
    ├── onboarding/
    ├── dashboard/
    ├── activity/
    ├── workout/                # Workout Tracker + Workout History
    ├── calories/
    ├── water/
    ├── sleep/
    ├── goals/
    ├── reports/                # Progress Reports (Vico charts)
    ├── notifications/
    └── profile/                # Profile + Settings
```

## Architectural Patterns

### Pattern 1: Offline-First Single Source of Truth (Room -> UI, Background Sync -> Firestore)

**What:** Every screen observes Room `Flow`s exclusively. User mutations write immediately to Room with `syncState = PENDING` and `updatedAt = epochMillis`, then trigger an expedited `WorkManager` sync to Firestore when connected.
**When to use:** All 9 PRD entities (workouts, food, water, sleep, goals, activity, profile, notifications, progress).
**Trade-offs:** Instant offline UX and zero lost data if the app is killed mid-request; requires deterministic IDs (UUIDs generated client-side) to prevent duplicate records on retry.

### Pattern 2: Strict `userId` Isolation & Account Wipe

**What:** Every Room query includes `WHERE user_id = :userId AND sync_state != 'DELETED'`. On sign-out or account deletion, local user tables are cleared (or scoped safely) and Firestore rules enforce `allow read, write: if request.auth != null && request.auth.uid == userId;`.
**When to use:** Mandatory across all data layers per PRD §6, §8.2, §10.

### Pattern 3: Tiered Activity Data Resolution

**What:** Activity tracking resolves data in priority order: (1) Health Connect aggregated daily steps (`getCurrentDeviceDataSource()`), (2) device `Sensor.TYPE_STEP_COUNTER` delta if Health Connect is unavailable, (3) manual entry fallback — always tagged with `source = MEASURED | SENSOR | MANUAL` so totals never double-count.
**When to use:** Activity Tracker, Dashboard, and Progress Reports.

## Data Flow

### User Mutation Flow (e.g., Log Workout / Water / Sleep)

```
User taps Save
    ↓
ViewModel validates & invokes Repository.save(...)
    ↓
Room DAO inserts/upserts with UUID + userId + syncState=PENDING
    ↓ (instant reactive emission via Flow)
Dashboard / History / Reports UI updates immediately
    ↓ (async via WorkManager when network available)
FirestoreSyncWorker pushes to users/{uid}/{collection}/{id} → marks syncState=SYNCED
```

### Suggested Build Order (Aligned with PRD Phases)

1. **Foundation & Architecture:** Gradle project, Compose theme/design system, Hilt DI, Room schema (all 9 entities), DataStore, navigation skeleton, Firestore security rules design.
2. **Auth & Onboarding:** Splash routing, Firebase Auth (register/login/reset/delete), Onboarding profile capture, Profile/Settings base.
3. **Dashboard & Activity:** Dashboard shell + Activity Tracker (Health Connect + sensor fallback + manual entry).
4. **Core Trackers (Workout, Water, Calories, Sleep):** Workout Tracker + History, Water Tracker, Calories Tracker (Estimated vs Measured), Sleep Tracker.
5. **Goals & Progress Reports:** Fitness Goals CRUD + progress calculation + Vico charts (daily/weekly/monthly).
6. **Notifications & Settings:** WorkManager/Alarm reminders, FCM setup, notification preference controls, full Settings & Account Deletion.
7. **Hardening & Release:** End-to-end tests, offline/conflict verification, permission-denial testing, release build & Play compliance checks.

## Sources

- Android Official App Architecture Guide (Data/Domain/UI + Offline-first pattern)
- FitTrack [PRD.md](../../PRD.md) Sections 4–10, 14

---
*Architecture research for: FitTrack Android Mobile Application*
*Researched: 2026-11-27*
