# BikePlay — Complete Technical & Implementation Plan

> **Role:** Lead Technical Specialist  
> **Target Platform:** Android Head Unit App + Android Companion App (`minSdk 26`, `targetSdk 35`)  
> **Status:** Spec Finalized — Ready for Phase 1 Development

---

## 1. Executive Summary & Vision

**BikePlay** transforms any Android smartphone or tablet into a dedicated **CarPlay-style smart head unit** optimized for both **cars** and **two-wheelers (motorcycles & bicycles)**. It connects wirelessly via **Bluetooth** and **Wi-Fi / Wi-Fi Direct** to a user's primary phone (kept safely in a pocket, tank bag, or console) and provides a large-target, distraction-free, glanceable cockpit interface.

### Key Architectural Reality
Apple's proprietary CarPlay protocol requires MFi hardware authentication chips and private iAP2 keys, which cannot be legally or technically emulated on standard Android hardware. To deliver **all CarPlay-grade functionality** reliably across devices:
1. **Standard Bluetooth Profiles (Works with both iOS & Android source phones):** Hands-Free Calling (HFP), Media Control & Metadata (AVRCP), Audio Streaming (A2DP), Contacts (PBAP), and Notifications/Messages (ANCS/MAP or Companion Bridge).
2. **Wi-Fi Direct / Local Hotspot High-Speed Channel (Android-to-Android / Companion App):** Low-latency sync for route handoff, notification actions, media album art, battery/signal telemetry, and optional screen/app projection.
3. **Native Cockpit & Dual-Mode Navigation Engine:** Runs directly on the Android Head Unit device so maps, split-screen dashboard, and Car/Bike routing remain ultra-responsive without video compression lag.

---

## 2. System Architecture

```
+-------------------------------------------------------------------+
|                  DEVICE B: PRIMARY / SOURCE PHONE                 |
|                  (In pocket / bag — Android or iOS)               |
|                                                                   |
|  - Cellular Data / Personal Hotspot                               |
|  - Bluetooth Classic (HFP, A2DP, AVRCP, PBAP, MAP)                |
|  - BikePlay Companion Service (Android) / BLE + BT (iOS)          |
+-------------------------------+-----------------------------------+
                                |
          Bluetooth (Control, Calls, Audio, Discovery)
          Wi-Fi / Wi-Fi Direct (Data, Sync, Route Handoff, Stream)
                                |
+-------------------------------v-----------------------------------+
|                  DEVICE A: BIKEPLAY HEAD UNIT                     |
|                  (Mounted Android Phone / Tablet)                 |
|                                                                   |
|  +-------------------------------------------------------------+  |
|  | Presentation Layer (Jetpack Compose - Cockpit UI)           |  |
|  |  - Split-Screen Dashboard  - App Dock / Launcher            |  |
|  |  - Car & Bike Maps UI      - Media / Call / Message Overlays|  |
|  +-------------------------------------------------------------+  |
|  | Domain Layer (Use Cases & State Machines)                   |  |
|  |  - NavigationRouter (Car / Motorcycle / Bicycle)            |  |
|  |  - ConnectionManager (BT + Wi-Fi Direct Auto-Reconnect)     |  |
|  |  - AudioFocus & Helmet/Car BT Routing Manager               |  |
|  +-------------------------------------------------------------+  |
|  | Data & Hardware Layer                                       |  |
|  |  - Map Engine (MapLibre / Google Maps / OSRM-Valhalla)      |  |
|  |  - Bluetooth Stack (HFP Client, A2DP Sink, AVRCP, BLE GATT) |  |
|  |  - Wi-Fi P2P Socket Server (WebSocket / gRPC / H.264)       |  |
|  |  - Room DB (Offline Maps, Favorites, Recent Routes, Logs)   |  |
|  +-------------------------------------------------------------+  |
+-------------------------------------------------------------------+
```

---

## 3. Core CarPlay-Equivalent Feature Matrix

Every feature is designed with **large touch targets (min 48dp–64dp)**, **high-contrast Day/Night/OLED themes**, **landscape & portrait lock**, and **glove-friendly** spacing for riders.

| Module | CarPlay-Equivalent Functionality | BikePlay Implementation Details |
| :--- | :--- | :--- |
| **1. Split-Screen Dashboard** | Home screen showing live Map + Turn-by-Turn card + Now Playing media widget + Upcoming Calendar/Alerts | Adaptive 2-pane or 3-pane Compose layout; quick-toggle between **Car** and **Bike** mode right from the top/side dock. |
| **2. Persistent Dock / Sidebar** | Quick access to Home, Maps, Phone, Music, Messages, Voice Assistant, and Status Bar (Time, Signal, Battery, BT/Wi-Fi) | Left-hand dock (landscape) or bottom dock (portrait); displays both Head Unit & Companion Phone battery/signal. |
| **3. App Launcher Grid** | Paginated grid of driving/riding-safe apps | Built-in apps (Maps, Phone, Music, Messages, Settings, Trip Computer) + configurable shortcuts to installed media/navigation apps. |
| **4. Phone & Calls** | Dialer, Recent Calls, Favorites, Contacts search, Incoming Call banner, Mute/Hold/Speaker/BT Headset switch | Uses Bluetooth HFP Client + PBAP contact sync (or Companion Bridge); one-tap Answer/Decline with large buttons or voice. |
| **5. Messages & Notifications** | Incoming SMS/WhatsApp/Telegram banner, Text-to-Speech (TTS) read-aloud, Voice-to-Text quick reply, preset quick replies ("I'm driving/riding, call you soon") | Notification Listener on Companion Phone (or BT MAP/ANCS) synced over BLE/Wi-Fi; auto-silences non-urgent alerts while moving. |
| **6. Media & Music** | Now Playing screen, Play/Pause/Skip, Scrubbing, Album Art, Playlist/Queue browser (Spotify, YouTube Music, Apple Music, Podcasts, Local) | Bluetooth AVRCP Controller + A2DP Sink (or Companion MediaSession sync over Wi-Fi for rich queue/playlist browsing). |
| **7. Voice Assistant** | Hands-free "Hey..." / Mic button for navigation, calling, messaging, and music control | Triggers Android SpeechRecognizer / Gemini / Google Assistant / Siri (via HFP Voice Recognition command) with audio routed cleanly. |
| **8. Calendar & Reminders** | Next event card with one-tap "Navigate to location" | Syncs calendar events with location metadata from Companion Phone or local account. |
| **9. Settings & Customization** | Wallpaper, Day/Night auto-switch, Dock position (Left/Right for RHD/LHD), Driving/Riding Focus (DND), Connected Devices | Includes **Glove Mode** (extra-large buttons), **Screen Wake Lock**, **Auto-Launch on BT Connect**, and **Speed-based UI lock**. |

---

## 4. Maps & Dual-Mode Navigation (Car + Motorcycle)

A core differentiator of BikePlay is first-class support for **Car Navigation** alongside **Motorcycle Navigation**, selectable with a single tap on the map or dashboard.

### 4.1 Map & Routing Provider Strategy (Open-Source Primary + Google Maps Backup)
- **Primary Engine (Open-Source):** **MapLibre GL Native** (vector map rendering + offline tile caching) paired with **Valhalla / OSRM** routing (supports custom `auto` and `motorcycle` costing profiles, offline/cached routing, zero per-MAU licensing fees).
- **Backup / Fallback Engine:** **Google Maps SDK + Routes API** — seamlessly available as a fallback when a specific POI/address is missing in OpenStreetMap or when the user toggles "Backup Maps" for areas with sparse OSM coverage.

### 4.2 Supported Navigation Modes
1. **Car Mode (`CAR`)**
   - Standard automobile routing (highways, expressways, toll roads, HOV/carpool options).
   - Lane guidance, speed limit alerts, speed camera warnings, traffic congestion overlays, EV charging / fuel station POIs.
2. **Motorcycle Mode (`MOTORCYCLE`)**
   - **Highway / Toll Avoidance Toggle:** Crucial for lower-CC bikes, city commuting, or scenic rides.
   - **Two-Wheeler & Scenic Routing:** Prefers motorcycle-friendly roads, twisties/scenic routes, and avoids restricted/unpaved roads unless enabled.
   - **Rider Safety HUD:** Simplified high-contrast turn arrows, large speed readout, elevation/gradient indicator, fuel-range / pit-stop reminders, and weather/rain alerts along the route.
   - **Helmet Intercom Audio:** Turn-by-turn voice prompts routed cleanly to Sena/Cardo/TWS helmet headsets via Bluetooth with music ducking.

### 4.3 Dual-Mode Map Features
- **Quick-Switch & Route Comparison:** Enter a destination once and compare **Car ETA/Route** vs. **Motorcycle ETA/Route** before starting navigation.
- **Offline Maps & Caching:** Download regional vector tiles & routing graphs for mountain/rural rides with zero cellular signal (also saves significant battery by avoiding constant network tile fetches).
- **GPX Import / Export:** Load pre-planned motorcycle GPX tracks and record trip logs (distance, avg speed, max speed, elevation).
- **Phone-to-Head-Unit Route Handoff:** Search a destination on your primary Android phone and tap "Send to BikePlay" over Wi-Fi/BLE.

---

## 5. Connectivity & Pairing Architecture (Bluetooth + Wi-Fi)

### 5.1 Connection Flow
1. **Discovery & Pairing (Bluetooth / BLE):**
   - Head Unit advertises a BLE GATT service (`BikePlay-HU`) + Bluetooth Classic discoverability.
   - Companion Phone scans, pairs, and exchanges a session token + Wi-Fi Direct / Hotspot credentials.
2. **Dual-Channel Transport:**
   - **Bluetooth Channel (Always-On, Low Power):**
     - `HFP Client` / `A2DP Sink` / `AVRCP Controller` for calls, audio streaming, and media playback controls.
     - `BLE GATT` / `RFCOMM (SPP)` for lightweight control packets (battery, signal, incoming notification alerts, voice trigger).
   - **Wi-Fi / Wi-Fi Direct Channel (High Bandwidth):**
     - Auto-establishes a Wi-Fi P2P group (or connects to Companion Phone's hotspot) for:
       - Map tile/search proxy (when Head Unit has no SIM card).
       - High-res album art, contact photos, and notification payloads.
       - Route handoff & GPX sync.
       - Optional H.264/WebRTC screen mirroring stream (Android-to-Android).
3. **Auto-Connect & Resilience:**
   - Background foreground-service on Head Unit auto-connects when ignition/USB power is detected or paired phone comes in range.
   - Heartbeat monitor with exponential backoff reconnection if Wi-Fi drops in tunnels/interference.

---

## 5.5 Battery & Power Efficiency Architecture (Long-Journey Optimization)

Long car/motorcycle trips can quickly drain both the mounted Head Unit (`Device A`) and especially the pocket Companion Phone (`Device B`, which is often unplugged). BikePlay is engineered around a strict **Low-Power-by-Default** architecture:

### Companion Phone (`Device B` — Pocket / Tank Bag)
- **BLE-First, On-Demand Wi-Fi Direct:** Keep only a lightweight **BLE GATT + Bluetooth Classic** link active during normal riding. Spin up **Wi-Fi Direct** only when high-bandwidth transfer is needed (e.g., route handoff, album art, bulk contact sync), then tear down or idle-sleep the Wi-Fi radio.
- **Zero-Screen / Doze-Friendly Service:** Companion runs as a lean Foreground Service with no map rendering, no GPS polling (Head Unit uses its own GPS unless GPS-sharing is explicitly enabled), and coalesced notification/battery updates.
- **No Continuous Screen Mirroring by Default:** Native UI runs on the Head Unit, avoiding constant H.264 video encoding on the pocket phone (which is the #1 battery killer in projection-only apps).

### Head Unit (`Device A` — Mounted Display)
- **Adaptive GPS & Sensor Polling:**
  - Highway / steady cruise (`> 40 km/h`, no upcoming turns for `> 2 km`): reduce location request frequency and disable unnecessary sensors.
  - Approaching turn (`< 500 m`) or urban turns: ramp up to 1 Hz high-accuracy GPS.
  - Stationary / parked (`0 km/h` for `> 2 min`): drop to low-power / passive location updates.
- **OLED-Friendly True Black & Adaptive FPS:**
  - Default **True Black (`#000000`)** Night/Rider theme on OLED screens to cut display power draw by 30–50%.
  - Cap MapLibre GL frame rate dynamically (e.g., `30 fps` during smooth highway cruising, `60 fps` only during active gestures/turns, `15 fps` when stationary).
- **Eco / Long-Journey Mode:**
  - Optional **"Audio + Turn-Card Only" / Pocket Dim Mode**: dims screen to minimum or blanks map rendering between turns, waking the display only `300 m` before the next maneuver.
  - **Offline-First Map Tiles:** Pre-cached vector tiles eliminate continuous cellular/Wi-Fi radio wakeups.
- **Thermal & Battery Guard:** Monitors `BatteryManager` temperature & charge state; automatically scales down map 3D tilt/FPS and background animations if device temperature rises in direct sunlight on a motorcycle mount.

---

## 6. Recommended Technology Stack

| Layer | Technology Choice | Rationale |
| :--- | :--- | :--- |
| **Language** | Kotlin (Coroutines + Flow) | Modern, safe, official Android standard; great for async BT/Wi-Fi streams. |
| **UI Framework** | Jetpack Compose + Material 3 | Declarative, smooth 60fps animations, easy adaptive split-screen & Day/Night theming. |
| **Architecture** | Clean Architecture + MVI/MVVM + Hilt DI | Clear separation between UI, Domain, and Hardware/Connectivity modules. |
| **Maps & Routing** | **MapLibre GL Native** (vector maps + offline) + **Valhalla / OSRM** (Car & Motorcycle profiles), with **Google Maps SDK** as backup | Zero per-MAU lock-in, full control over Car & Motorcycle routing + offline battery savings, with Google Maps fallback for sparse OSM regions. |
| **Connectivity** | Android `BluetoothAdapter` / `BluetoothHeadsetClient` / `WifiP2pManager` / Ktor WebSocket Server | Native APIs for P2P, BLE, and local WebSocket/TCP framing (Protobuf or JSON). |
| **Persistence** | Room DB + DataStore (Preferences) | Offline trips, favorites, GPX tracks, paired device profiles, user settings. |
| **Audio & Voice** | Android `AudioManager` (AudioFocus), `TextToSpeech`, `SpeechRecognizer` | Clean audio ducking between navigation prompts, music, and phone calls. |
| **Media** | `MediaController` / `MediaSession` + AVRCP | Unified media playback UI across local and remote phone sources. |

---

## 7. Phased Development Roadmap

### Phase 1: Project Setup & Cockpit UI Shell (Weeks 1–2)
- Initialize multi-module Android project (`app`, `core-ui`, `core-connectivity`, `feature-maps`, `feature-phone`, `feature-media`, `feature-messages`, `companion-app`).
- Build the CarPlay-style **Split-Screen Dashboard**, **Persistent Dock** (LHD/RHD configurable), **App Launcher**, and **Day/Night/Glove Themes**.
- Implement status bar (Clock, Head Unit + Companion Battery/Signal, Connection pill).

### Phase 2: Bluetooth & Wi-Fi Connectivity Layer (Weeks 3–4)
- Implement BLE discovery & pairing handshake between Head Unit (`Device A`) and Companion App (`Device B`).
- Implement Wi-Fi Direct (`WifiP2pManager`) + local WebSocket/TCP bridge for high-speed data sync & internet/API tethering.
- Add Auto-Connect on power/Bluetooth proximity and connection health monitor.

### Phase 3: Dual-Mode Maps & Navigation (Car + Bike) (Weeks 5–7)
- Integrate Map engine with vector rendering, 3D tilt, Day/Night map styles, and GPS smoothing.
- Implement **Car**, **Motorcycle**, and **Bicycle** routing profiles with quick-toggle and route comparison.
- Add turn-by-turn banner, voice guidance with audio ducking, speed/elevation HUD, and GPX import/recording.
- Add Phone-to-Head-Unit destination handoff.

### Phase 4: Phone, Media, Messages & Voice (Weeks 8–9)
- **Phone:** HFP/Companion call handling, dialer, recents, contacts search, incoming call overlay.
- **Media:** Now Playing UI, AVRCP + Companion MediaSession sync (album art, play/pause/next/prev, queue).
- **Messages:** Notification sync, TTS read-aloud, voice reply & quick-reply templates.
- **Voice Assistant:** Dedicated mic button + wake trigger for hands-free navigation/calls/music.

### Phase 5: Polish, Hardware Testing & Hardening (Weeks 10–11)
- Test with real car stereos, helmet intercoms (Sena/Cardo/TWS), and offline/tunnel scenarios.
- Optimize battery, thermal throttling (screen brightness/FPS management), and wake-lock behavior.
- Package APK builds for both **BikePlay Head Unit** and **BikePlay Companion**.

---

## 8. Planned Repository Structure

```
BikePlay/
├── app/                          # Head Unit main entry point & navigation graph
├── companion/                    # Companion Android app (for Device B)
├── core/
│   ├── common/                   # Shared models, coroutines, utilities
│   ├── ui/                       # CarPlay-style Compose components, themes, Glove Mode
│   ├── connectivity/             # Bluetooth Classic, BLE GATT, Wi-Fi Direct, WebSocket bridge
│   └── database/                 # Room DB (trips, favorites, GPX, paired devices)
├── feature/
│   ├── dashboard/                # Split-screen home & app launcher
│   ├── maps/                     # Car + Bike (Motorcycle/Bicycle) navigation engine
│   ├── phone/                    # Dialer, contacts, active call overlay
│   ├── media/                    # Now Playing & media browser
│   ├── messages/                 # Notifications, TTS read-aloud, quick replies
│   └── settings/                 # Vehicle/Bike profile, dock, themes, pairing
├── docs/                         # Architecture & protocol specs
├── PLAN.md                       # This complete technical plan
└── README.md                     # Project overview & setup guide
```

---

## 9. Confirmed Project Decisions (Ready for Phase 1)

| Decision Area | Confirmed Choice |
| :--- | :--- |
| **Maps & Routing** | **Open-Source Primary** (MapLibre GL + Valhalla/OSRM) + **Google Maps** as backup |
| **Primary Connection** | **Android-to-Android** (Head Unit + Companion App over Bluetooth + on-demand Wi-Fi Direct) |
| **Bike Navigation** | **Motorcycle / Two-Wheeler** focused |
| **Power Profile** | **Long-Journey Battery Efficiency** (BLE-first Companion, adaptive GPS/FPS, OLED black UI, Eco turn-wake mode) |
| **Target SDK** | Android `minSdk 26` (Android 8.0+) / `targetSdk 35` |
