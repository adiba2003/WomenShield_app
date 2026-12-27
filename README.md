# WomenShield — Real-Time Android XML Safety App

A modern, offline-first, real-time women's safety Android application built with **Android XML + Material Design 3 + Kotlin + ViewBinding + MVVM + Room + OpenStreetMap (OSMDroid)**.

Runs **out-of-the-box** in Android Studio with zero billing card or API key required, and includes a clean `RealtimeSyncProvider` interface to plug in Firebase Realtime Database / Firestore / Storage anytime.

---

## Unique Features Implemented

| Feature | How It Works |
| --- | --- |
| **Live SOS Broadcast** | Pulsing SOS button starts `ShieldForegroundService` with live GPS breadcrumbs, SMS fallback, speed, accuracy, and battery telemetry. |
| **Dual-PIN Duress Mode (Fake Cancel)** | Real Cancel PIN (`1234`) truly stops SOS. **Duress PIN (`9999`)** makes the screen look *completely cancelled* while silently keeping GPS + audio recording running and escalating guardian alerts to `DURESS_SILENT`! |
| **Calculator Stealth Camouflage** | Swaps launcher icon & entry screen to a fully working dark **Calculator** (`activity-alias`). Type `911=` to unlock WomenShield; **long-press `=`** for silent panic SOS. |
| **Shake-to-SOS** | Accelerometer detector with configurable sensitivity (`1–10`) and false-trigger cooldown. |
| **Volume Button 3× Pattern** | Pressing Volume Up/Down 3 times within 1.5s triggers silent SOS. |
| **20s Chunked Audio Evidence Vault** | Records timestamped `.m4a` ambient audio chunks during SOS, seals each with a **SHA-256 tamper-proof hash**, GPS coordinates, and playback/share export. |
| **"Last Breath" Low-Battery Beacon** | Broadcasts final GPS coordinates automatically when battery hits `≤ 5%` or `ACTION_BATTERY_LOW`. |
| **Community Safe/Unsafe Map (OSMDroid)** | Free live OpenStreetMap radar with filterable **Unsafe, Safe Zones, Police, Hospital, Pharmacy** pins + tap FAB to drop new reports + live SOS polyline. |
| **Smart "Walk With Me" Timer** | Set destination & ETA; extend by `+10 min` or check in with PIN. Reaching `00:00` fires auto-SOS! |
| **Fake Incoming Call Escape** | Realistic full-screen incoming call with ringtone, vibration, custom caller name/number, and working in-call timer. |
| **Quick Settings Tile & Home Widget** | 1-tap SOS right from the Android notification shade (`SosTileService`) and Home Screen (`SosWidgetProvider`). |
| **Guardian Live Monitor** | Dedicated live tracker screen showing what a guardian sees in real time — including covert `DURESS_SILENT` warning badges! |

---

## Default Demo Codes (Editable Inside *Vault → Dual-PIN & Code*)

- **Real Cancel PIN**: `1234`
- **Duress Fake-Cancel PIN**: `9999`
- **Calculator Stealth Unlock Code**: `911` then press `=`

---

## Project Structure

```
WomenShield/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/womenshield/app/
│       │   ├── WomenShieldApp.kt
│       │   ├── core/LiveShieldState.kt
│       │   ├── data/
│       │   │   ├── db/ (ShieldDatabase, ShieldDao)
│       │   │   ├── model/Entities.kt
│       │   │   ├── prefs/ShieldPreferences.kt
│       │   │   ├── repository/ShieldRepository.kt
│       │   │   └── sync/RealtimeSyncProvider.kt
│       │   ├── receiver/ShieldSystemReceiver.kt
│       │   ├── service/ (ShieldForegroundService, SosTileService)
│       │   ├── ui/
│       │   │   ├── contacts/ContactsFragment.kt
│       │   │   ├── fakecall/FakeCallActivity.kt
│       │   │   ├── home/HomeFragment.kt
│       │   │   ├── main/MainActivity.kt
│       │   │   ├── map/SafeMapFragment.kt
│       │   │   ├── sos/SosActiveActivity.kt
│       │   │   ├── stealth/CalculatorDisguiseActivity.kt
│       │   │   ├── tracker/GuardianLiveTrackerActivity.kt
│       │   │   ├── vault/VaultMoreFragment.kt
│       │   │   └── walk/WalkWithMeActivity.kt
│       │   ├── utils/ (HashUtils, ShakeDetector, SosShareHelper, StealthModeHelper, VolumePatternDetector)
│       │   └── widget/SosWidgetProvider.kt
│       └── res/ (XML layouts, Material 3 dark theme, drawables, menus, widget config)
├── docs/FIREBASE_SETUP.md
└── firebase/ (database.rules.json, firestore.rules)
```

---

## How to Open & Run

1. Open **Android Studio** (Koala / Ladybug / Meerkat or newer).
2. Click **Open** and select this `WomenShield` folder.
3. Let Gradle sync automatically (downloads dependencies; uses JDK 17, compileSdk 35, minSdk 24).
4. Run on an Android device (best for testing SMS, mic, shake, battery) or Emulator (use Extended Controls → Location to stream live coordinates).
5. Grant Location, Microphone, SMS, Phone, and Notification permissions when prompted.

> To plug in real cloud sync across two devices, follow [docs/FIREBASE_SETUP.md](docs/FIREBASE_SETUP.md).
