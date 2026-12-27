# W-Shield (WomenShield) — Real-Time Android Safety App

[![Build & Deploy APK](https://github.com/adiba2003/WomenShield_app/actions/workflows/build-apk.yml/badge.svg)](https://github.com/adiba2003/WomenShield_app/actions/workflows/build-apk.yml)
[![Latest Release](https://img.shields.io/github/v/release/adiba2003/WomenShield_app?label=Download%20APK&color=E6396E)](https://github.com/adiba2003/WomenShield_app/releases/latest)
[![Language](https://img.shields.io/badge/Language-Java-orange.svg)](https://github.com/adiba2003/WomenShield_app)
[![Platform](https://img.shields.io/badge/Platform-Android%20XML-7C4DFF.svg)](https://github.com/adiba2003/WomenShield_app)

A **real-time, multi-user Android safety application** built with **Pure Java + Android XML + Material Design 3 + ViewBinding + Room Database (v4) + OpenStreetMap (OSMDroid)**.

> **Live Project Showcase:** https://adiba2003.github.io/WomenShield_app/  
> **Download Latest APK:** https://github.com/adiba2003/WomenShield_app/releases/latest

---

## Core Highlights

- **100% Pure Java + Android XML** — zero Kotlin/KSP overhead, fast builds, fully aligned with **CSE 318: System Analysis and Design Lab**.
- **Strict Multi-User Isolation** — every user account has completely separate **Trusted Guardians, Audio Evidence, SOS Session Logs, Incident Reports, Dual-PINs, Stealth Code, Fake Caller ID, and Trigger Settings** (`userId`-scoped Room DB v4 + `u_<id>_*` namespaced preferences).
- **No Demo Mode — Real-Time Only** — real SHA-256 account authentication, real `LocationManager` GPS/Network tracking (`getLastKnownLocation` + live updates), real emergency SMS/Call intents, and safe **Sign Out** with full memory reset.
- **Automated Cloud Deployment** — every push to `main` builds and publishes **`WomenShield-v1.0.0.apk`** automatically to **GitHub Releases** via GitHub Actions.

---

## Complete Feature List

| Category | Feature | Description |
| --- | --- | --- |
| **Onboarding & Auth** | Welcome (`GET STARTED`) | Warm pastel landing screen with animated W-Shield hero artwork & tagline *"Living Without Fear"*. |
| | Sign Up / Login / Sign Out | Real Room DB authentication (salted SHA-256 passwords) + Sign Out in both Home header & Vault tab. |
| **Emergency Response** | PANIC / SOS Button | Real-time GPS broadcast, speed/accuracy/battery telemetry, live breadcrumbs & multi-guardian SMS fallback. |
| | SMS Alert Center | Dedicated **START SMS ALERTS / STOP SMS ALERTS / HELPLINES** page with live GPS link preview. |
| | Loud Emergency Siren | Alternating high-volume alarm tone + pulsing vibration with 1-tap toggle. |
| | Walk With Me Timer | Smart ETA countdown; auto-triggers SOS at `00:00` unless cancelled with PIN (`+10 min` extend supported). |
| **Unique Stealth & Safety** | Dual-PIN Duress Mode | Real Cancel PIN (`1234`) stops SOS. **Duress PIN (`9999`)** looks cancelled on screen while silently streaming GPS & audio with a `DURESS_SILENT` guardian alert. |
| | Calculator Disguise | Switches launcher icon to a working dark **Calculator** (`activity-alias`). Type `911=` to unlock; **long-press `=`** for silent SOS. |
| | Hands-Free Triggers | **Shake-to-SOS** (sensitivity `1–10`), **Volume Button 3×**, **Quick Settings Tile**, and **Home Screen SOS Widget**. |
| | Evidence Vault | 20s chunked `.m4a` ambient audio recordings sealed with **SHA-256 tamper-proof hashes**, GPS & playback/share export. |
| | Low-Battery Beacon | Automatic *"Last Breath"* GPS alert when battery drops to `≤ 5%` or `ACTION_BATTERY_LOW`. |
| | Fake Incoming Call | Realistic full-screen call with ringtone, vibration, custom caller name/number & active call timer. |
| **Information & Community** | Women Laws | 6 Bangladesh women's protection laws + 1-tap **National Legal Aid (`16430`)** call. |
| | National Helplines | 1-tap calling for `109` (Women In Distress), `10921` (Domestic Abuse), `999` (Police), `1098` (Student/Child), `199` (Ambulance), `16430` (Legal Aid). |
| | Self-Defense Guide | **2 embedded YouTube training videos** + 6 illustrated step-by-step escape moves. |
| | Nearby Help (Haversine) | Police Stations, Hospitals & 24/7 Pharmacies sorted by real **Haversine distance** with call & map navigation. |
| | Safe Map & Incident Report | Free **OSMDroid (OpenStreetMap)** live radar with filters, Area Safety Score, and **Anonymous Incident Reporting**. |
| | Guardian Live Monitor | Real-time tracking view displaying route polyline, speed, battery, audio chunks & covert duress warnings. |

---

## Default Per-User Security Codes *(Editable in Vault → Dual-PIN & Code)*

Each newly registered account starts with its own isolated copy of:
- **Real Cancel PIN:** `1234`
- **Duress Fake-Cancel PIN:** `9999`
- **Calculator Stealth Unlock Code:** `911` then `=`

---

## Project Structure

```text
WomenShield_app/
├── .github/workflows/build-apk.yml     # Automated JDK 17 + Gradle 8.9 APK build & Release deploy
├── app/
│   ├── build.gradle                    # Pure Java Android Gradle configuration (compileSdk 35, minSdk 24)
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/womenshield/app/
│       │   ├── WomenShieldApp.java
│       │   ├── core/LiveShieldState.java
│       │   ├── data/
│       │   │   ├── db/                 # Room v4 DB + userId-scoped DAOs
│       │   │   ├── model/              # TrustedContact, EvidenceRecord, SafetyPin, SosSessionLog, UserAccount, IncidentReport
│       │   │   ├── prefs/ShieldPreferences.java
│       │   │   ├── repository/ShieldRepository.java
│       │   │   └── sync/               # RealtimeSyncProvider interface
│       │   ├── receiver/ShieldSystemReceiver.java
│       │   ├── service/                # ShieldForegroundService, SosTileService
│       │   ├── ui/                     # Welcome, Auth, Main, Home, Map, Contacts, Vault, Laws, Helplines, Defense, SMS, Nearby, Report, SOS, Stealth, FakeCall, Walk, Tracker
│       │   ├── utils/                  # GeoUtils (Haversine), HashUtils (SHA-256), SirenManager, SosShareHelper, StealthModeHelper, ShakeDetector, VolumePatternDetector
│       │   └── widget/SosWidgetProvider.java
│       └── res/                        # 86 Android XML layouts, sunset/pastel gradients, drawables & menus
├── docs/
│   ├── index.html                      # Live GitHub Pages showcase & APK download website
│   └── FIREBASE_SETUP.md               # Guide to connect live Firebase cloud sync
└── firebase/                           # Realtime DB & Firestore security rules
```

---

## How to Install / Run

1. **Download APK directly:** Visit [Releases → Latest](https://github.com/adiba2003/WomenShield_app/releases/latest) and download **`WomenShield-v1.0.0.apk`**.
2. **On Android Phone:** Open the APK, allow *"Install unknown apps"* if prompted, and grant Location, Microphone, SMS, Phone, and Notification permissions.
3. **Without a Phone (Browser Demo):** Upload the APK to [Appetize.io](https://appetize.io/upload) or open in BlueStacks / Android Studio.
4. **Optional Cross-Device Cloud Sync:** Follow [docs/FIREBASE_SETUP.md](docs/FIREBASE_SETUP.md).

---

## Team — CSE 318 (BUBT)

- **Syeda Adiba Noshin** (22235103149)
- **Farzia Tasnim** (22235103157)
- **Jebunnesa Jamal** (22235103160)
- **Jannatul Ferdous** (22235103173)
- **Jannatul Mahjabin Mithi** (22235103184)

*Supervised by Shampa Banik, Lecturer, Department of CSE, Bangladesh University of Business and Technology (BUBT).*
