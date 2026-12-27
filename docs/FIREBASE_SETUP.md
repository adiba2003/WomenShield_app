# Connecting Firebase Real-Time Sync

WomenShield runs cleanly out of the box using `LocalRealtimeSyncProvider` so it builds without requiring `google-services.json`. Follow these steps to stream GPS, Duress escalations, and Audio Evidence live across devices using Firebase:

## 1. Create a Firebase Project
1. Open the Firebase Console and create a project named **WomenShield**.
2. Add an Android app with package name **`com.womenshield.app`**.
3. Download **`google-services.json`** and place it inside `WomenShield/app/google-services.json`.
4. Enable:
   - **Authentication** (Phone or Email/Password)
   - **Realtime Database** (low-latency live GPS breadcrumbs)
   - **Cloud Firestore** (community unsafe/safe pins & session logs)
   - **Cloud Storage** (encrypted `.m4a` audio evidence chunks)
   - **Cloud Messaging (FCM)** (instant push alerts to guardians)

## 2. Add Gradle Plugin & Dependencies
In root `build.gradle.kts`:
```kotlin
id("com.google.gms.google-services") version "4.4.2" apply false
```
In `app/build.gradle.kts`:
```kotlin
plugins {
    // ...
    id("com.google.gms.google-services")
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-database-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("com.google.firebase:firebase-storage-ktx")
    implementation("com.google.firebase:firebase-messaging-ktx")
}
```

## 3. Implement `FirebaseRealtimeSyncProvider`
Create a class implementing `com.womenshield.app.data.sync.RealtimeSyncProvider`:
- `pushSessionStart`: write to `sessions/{sessionId}/meta`
- `pushLocationBreadcrumb`: push to `sessions/{sessionId}/breadcrumbs/{timestamp}`
- `pushAlertModeEscalation`: update `sessions/{sessionId}/meta/alertMode = "DURESS_SILENT"` and trigger an FCM Cloud Function to guardians
- `pushEvidenceMetadata`: upload `.m4a` file to `evidence/{sessionId}/{fileName}` in Storage, then write download URL + `sha256Hash` to Firestore
- `pushSessionEnd`: update `endedAt` timestamp

Then pass `FirebaseRealtimeSyncProvider()` into `ShieldRepository(context, FirebaseRealtimeSyncProvider())`.

## 4. Deploy Security Rules
Upload the rules provided inside `firebase/database.rules.json` and `firebase/firestore.rules`.
