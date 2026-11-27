# Pitfalls Research

**Domain:** Android Personal Fitness Tracking Mobile Application (FitTrack)
**Researched:** 2026-11-27
**Confidence:** HIGH

## Critical Pitfalls

### Pitfall 1: Health Connect Attribution & Cold-Start Empty Steps

**What goes wrong:**
Querying Health Connect steps with a hardcoded `"android"` package filter returns `0` steps on modern Android builds, or Health Connect returns empty data if the app hasn't properly requested `READ_STEPS` on Android 14+.

**Why it happens:**
Recent Android Health Connect updates map built-in system steps to a device-specific Synthetic Package Name (SPN) rather than `"android"`. Additionally, on Android 14+, system step recording into Health Connect only activates once an app requests and is granted `READ_STEPS`.

**How to avoid:**
- Use Health Connect's `getCurrentDeviceDataSource()` / aggregate API without hardcoding `"android"` as the data origin.
- Check availability via `HealthConnectClient.getSdkStatus(context)` (wrapping `SDK_VERSION` / extension checks).
- Provide a clear pre-permission rationale screen explaining why step/activity access is needed, and immediately surface manual entry if permission is denied or Health Connect is unavailable.

**Warning signs:**
- Step count shows `0` on physical devices despite walking while Google Fit / Samsung Health shows steps.

**Phase to address:**
Phase 4 (Dashboard and Activity Tracking) & Phase 1 (Permission Rationale UI design).

---

### Pitfall 2: `Sensor.TYPE_STEP_COUNTER` Cumulative Reboot Value & Double Counting

**What goes wrong:**
Displaying raw `TYPE_STEP_COUNTER` sensor values shows tens of thousands of steps from prior days, resets unexpectedly after a device reboot, or double-counts steps when combined with Health Connect or manual entries.

**Why it happens:**
`Sensor.TYPE_STEP_COUNTER` reports cumulative steps since the **last device reboot**, not steps for the current calendar day. Summing sensor steps on top of Health Connect steps counts the same steps twice.

**How to avoid:**
- Store `(bootId / lastSensorTotal, dailyBaseline, currentDate)` in DataStore/Room and compute `dailySteps = max(0, currentSensorValue - baseline)`. Handle `currentSensorValue < baseline` (reboot occurred) by resetting the baseline.
- Tag every `ActivityRecord` with `source` (`HEALTH_CONNECT`, `DEVICE_SENSOR`, `MANUAL`) and keep Health Connect as primary when authorized, falling back to `DEVICE_SENSOR` only when Health Connect is unavailable, plus explicit manual adjustments.

**Warning signs:**
- Sudden negative step deltas after reboot, or step count jumping by 2x when both Health Connect and sensor listeners are active.

**Phase to address:**
Phase 4 (Dashboard and Activity Tracking).

---

### Pitfall 3: Room + Firestore Sync Duplicates and Missing `userId` Isolation

**What goes wrong:**
Offline retries create duplicate workout/water/calorie entries, or switching accounts on the same phone exposes the previous user's cached Room records on the Dashboard.

**Why it happens:**
Using Firestore auto-generated IDs on retry creates a second document if the first write succeeded remotely before the response reached the client. Querying Room tables without `WHERE user_id = :activeUid` leaks local data across logins.

**How to avoid:**
- Generate deterministic client-side UUIDs (`UUID.randomUUID().toString()`) for every Room entity before sync, and use `.document(entity.id).set(...)` in Firestore.
- Include `userId` in every Room entity, DAO query, and Firestore path (`users/{uid}/...`).
- Enforce Firestore Security Rules (`allow read, write: if request.auth != null && request.auth.uid == uid;`) and purge/isolate local data on sign-out and account deletion.

**Warning signs:**
- Duplicate workout cards appearing after toggling airplane mode; old user's steps flashing briefly after logging into a new account.

**Phase to address:**
Phase 2 (Database Architecture) & Phase 3 (Authentication and User Profile).

---

### Pitfall 4: `@HiltWorker` & Permission Contract Crashes

**What goes wrong:**
Background reminder or sync workers crash at runtime with `IllegalArgumentException: Unable to create Worker`, or Health Connect permission requests crash/drop results when launched from inside nested Navigation Compose lambdas.

**Why it happens:**
WorkManager requires `Application` to implement `Configuration.Provider` with `HiltWorkerFactory` (and disabling the default WorkManager initializer in `AndroidManifest.xml`). Permission launchers bound to unstable/recomposed scopes can lose callbacks on Activity recreation.

**How to avoid:**
- Configure `Configuration.Provider` + `HiltWorkerFactory` in `FitTrackApp.kt` and remove `androidx.work.WorkManagerInitializer` in `AndroidManifest.xml`.
- Hoist `rememberLauncherForActivityResult` at a stable screen/scaffold level and persist pending permission state in the ViewModel.

**Warning signs:**
- Crash only when `WorkManager` executes a background job, or nothing happens after returning from the Health Connect permissions screen.

**Phase to address:**
Phase 2 (Project Setup), Phase 4 (Activity Permissions), Phase 7 (Notifications).

---

### Pitfall 5: Sleep Duration Midnight-Crossing & Timezone Bugs

**What goes wrong:**
Logging sleep from `23:15` to `06:45` computes `-16.5 hours` instead of `7h 30m`, or DST transitions shift daily buckets.

**Why it happens:**
Subtracting `LocalTime` directly without associating wake-up with the next day when `wakeTime <= sleepStartTime`, or storing local-time strings without `Instant` / `ZoneId`.

**How to avoid:**
- Represent sleep start/end as epoch millis (`Instant`) or `LocalDateTime` with explicit next-day rollover when `wakeLocalTime <= bedLocalTime`.
- Bucket daily stats (steps, water, calories, workouts, sleep) consistently using the user's local `LocalDate` (`ZoneId.systemDefault()`).

**Warning signs:**
- Negative durations or workouts logged at 11:30 PM appearing on tomorrow's Progress Report.

**Phase to address:**
Phase 5/6 (Sleep & Progress Reports).

---

### Pitfall 6: Android 13+ Notification Permissions & Exact Alarm Restrictions

**What goes wrong:**
Water/workout/sleep reminders silently never appear on Android 13+ devices.

**Why it happens:**
Android 13 (API 33+) requires runtime `POST_NOTIFICATIONS` permission, and Android 12+/14+ restricts `SCHEDULE_EXACT_ALARM`.

**How to avoid:**
- Request `POST_NOTIFICATIONS` only when the user enables reminders (with rationale), and use `WorkManager` periodic/flex reminders or `setInexactRepeating` / `AlarmManager` with `canScheduleExactAlarms()` fallback rather than requiring restricted exact alarms.

**Warning signs:**
- Reminders work on Android 11 emulator but fail silently on Android 14 physical devices.

**Phase to address:**
Phase 7 (Notifications and Settings).

## "Looks Done But Isn't" Checklist

- [ ] **Calorie Tracking:** Often mixes user-entered food estimates with sensor-derived burned calories — verify UI explicitly displays **Estimated** vs **Measured** badges (PRD §5.6).
- [ ] **Account Deletion:** Often deletes Firebase Auth user only, leaving orphaned Firestore documents and Room rows — verify Auth + Firestore subcollections + Room tables + DataStore are all purged (PRD §8.2).
- [ ] **Health Connect:** Often tested only with permissions granted — verify denied, permanently-denied, and Health-Connect-not-installed flows fall back cleanly to manual entry (PRD §13).
- [ ] **Offline Sync:** Often tested only online — verify creating workouts/water/sleep in Airplane Mode persists across app restart and syncs without duplicates once online.

## Pitfall-to-Phase Mapping

| Pitfall | Prevention Phase | Verification |
|---------|------------------|--------------|
| Room/Firestore duplicates & `userId` leaks | Project Setup & DB Architecture | Emulator rules test + Airplane Mode retry test + account switch test |
| Health Connect SPN & cold-start empty steps | Dashboard & Activity Tracking | Real device/Health Connect Toolbox test + permission-denied UI test |
| `TYPE_STEP_COUNTER` reboot baseline & double counting | Dashboard & Activity Tracking | Unit tests for reboot rollover + source precedence (`HEALTH_CONNECT` vs `SENSOR` vs `MANUAL`) |
| `@HiltWorker` & Manifest initializer | Project Setup / Notifications | Instrumented WorkManager test executing `StepSyncWorker` / `ReminderWorker` |
| Sleep midnight rollover & date bucketing | Sleep & Progress Reports | Unit tests for `23:30 -> 07:00`, `00:30 -> 07:30`, and boundary timestamps |
| Android 13+ notification permissions | Notifications & Settings | Test on API 33+ with `POST_NOTIFICATIONS` denied and granted |

## Sources

- Android Developers — Health Connect `getCurrentDeviceDataSource()` & Android 14+ step permission activation (verified via web search 2026-11-27)
- Android Developers — SensorManager `TYPE_STEP_COUNTER`, WorkManager + Hilt `@HiltWorker`, Android 13+ `POST_NOTIFICATIONS`

---
*Pitfalls research for: FitTrack Android Mobile Application*
*Researched: 2026-11-27*
