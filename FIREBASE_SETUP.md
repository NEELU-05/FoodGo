# FoodGo — Firebase Spark Plan Setup Guide (₹0 Budget)

FoodGo runs strictly on the **Firebase Spark (Free) Plan** with **zero Cloud Functions, zero Cloud Storage, and zero paid APIs**. The Android project compiles and runs local Room/unit tests even before `google-services.json` is added, and automatically enables live Firebase Auth + Cloud Firestore once you drop in your project credentials.

---

## 1. Create a Firebase Spark Plan Project

1. Open the [Firebase Console](https://console.firebase.google.com/) and click **Add project**.
2. Name the project (e.g. `foodgo-siliguri-spark`) and keep **Spark Plan** (Free). You do **not** need Google Analytics or Blaze billing.
3. Click **Create project**.

---

## 2. Register the Android App (`com.foodgo.app`)

1. In **Project Overview -> Project Settings -> Your apps**, click the **Android** icon.
2. Enter **Android package name**: `com.foodgo.app` (must match `applicationId` in `app/build.gradle.kts`).
3. Optional nickname: `FoodGo Customer Android`.
4. Click **Register app**, download **`google-services.json`**, and place it at:
   ```
   app/google-services.json
   ```
   *(See `app/google-services.json.template` for the expected JSON schema. `app/google-services.json` is gitignored so credentials are never committed.)*

---

## 3. Enable Email/Password Authentication

1. In Firebase Console, open **Build -> Authentication -> Get started**.
2. Under **Sign-in method**, enable **Email/Password** (keep Email link/passwordless off unless desired).
3. Click **Save**.

---

## 4. Create Cloud Firestore Database (`asia-south1`)

1. Open **Build -> Firestore Database -> Create database**.
2. Choose **Start in production mode** (we will deploy hardened `firestore.rules`).
3. Select Cloud Firestore location **`asia-south1` (Mumbai)** for lowest latency in India (Siliguri).
4. Click **Enable**.

---

## 5. Deploy `firestore.rules`

Once `firestore.rules` is in the repository root (created in Plan 01-04):

### Option A — Firebase CLI (`npx firebase-tools`)
```powershell
npx firebase-tools login
npx firebase-tools use --add <your-firebase-project-id>
npx firebase-tools deploy --only firestore:rules
```

### Option B — Firebase Console
1. Open **Firestore Database -> Rules** in Firebase Console.
2. Paste the contents of `firestore.rules` from the project root and click **Publish**.

---

## 6. Verify Live Wiring in the App

1. Rebuild the Android debug APK after placing `app/google-services.json`:
   ```powershell
   .\gradlew.bat assembleDebug
   ```
   (`app/build.gradle.kts` detects `app/google-services.json` and automatically applies `com.google.gms.google-services`.)
2. Launch FoodGo on an emulator/device — the Foundation banner changes from:
   - `Firebase: Pending google-services.json`
   to:
   - `Firebase: Ready (Spark)`
3. Cloud Firestore uses `PersistentCacheSettings` with a `100 MB` disk cache (`FirebaseModule.kt`) and Room `FoodGoDatabase` as the local catalog Single Source of Truth to stay well within Spark Plan quotas (`50k reads/day`, `20k writes/day`).
