# Phase 1: User Setup Required

**Generated:** 2026-11-27
**Phase:** 01-foundation-firebase-spark-setup-50-restaurant-zomato-catalog
**Status:** Incomplete

Complete these items to enable live Firebase Auth and Cloud Firestore on the Spark Plan. Local builds, Room caching, and JVM unit tests work without these credentials.

## Configuration Files

| Status | File | Source | Add to |
|--------|------|--------|--------|
| [ ] | `app/google-services.json` | Firebase Console → Project Settings → Your apps → Download `google-services.json` | `app/google-services.json` |

## Account & Project Setup

- [ ] **Create a Firebase Spark Plan project**
  - URL: https://console.firebase.google.com/
  - Plan: Spark (₹0 Free Tier — do NOT upgrade to Blaze)

## Dashboard Configuration

- [ ] **Register Android app (`com.foodgo.app`) and download `google-services.json`**
  - Location: Firebase Console → Project Settings → Your apps → Add Android app (`com.foodgo.app`)
  - Place downloaded file at `app/google-services.json` (template at `app/google-services.json.template`)

- [ ] **Enable Email/Password Authentication**
  - Location: Firebase Console → Build → Authentication → Sign-in method → Email/Password

- [ ] **Create Cloud Firestore Database**
  - Location: Firebase Console → Build → Firestore Database → Create database (`Start in production mode`, region `asia-south1`)

- [ ] **Deploy `firestore.rules`** (created in Plan 01-04)
  - Location: Firebase Console → Firestore Database → Rules (or `npx firebase-tools deploy --only firestore:rules`)

## Verification

After placing `app/google-services.json`, verify with:

```powershell
.\gradlew.bat assembleDebug
```

Expected results:
- `app/build.gradle.kts` automatically applies `com.google.gms.google-services`
- Launching the app shows `Firebase: Ready (Spark)` instead of `Firebase: Pending google-services.json`

---

**Once all items complete:** Mark status as "Complete" at top of file.
