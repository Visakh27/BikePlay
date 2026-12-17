# BikePlay — Android Smart Car & Bike Head Unit

**BikePlay** turns any Android smartphone or tablet into a wireless **CarPlay-style head unit** for both **cars** and **motorcycles**. Connect your primary Android phone via **Bluetooth** and **on-demand Wi-Fi Direct** to access navigation, calls, music, messages, and voice control on a clean, glanceable, glove-friendly, battery-efficient cockpit display.

> **Project Status:** Architecture & Plan Finalized (`PLAN.md`) — Ready for Phase 1 Development

---

## Key Features

### CarPlay-Style Cockpit Experience
- **Split-Screen Dashboard:** Live map, turn-by-turn guidance card, Now Playing media widget, and quick status indicators on one screen.
- **App Dock & Launcher:** Configurable left/right/bottom dock with large, distraction-free touch targets, Day/Night auto-theming, and **Glove Mode**.
- **Phone & Calls:** Hands-free dialer, contacts, recent calls, and full-screen/banner incoming call controls.
- **Media & Music:** Unified Now Playing screen with album art, playback controls, and audio routing to car speakers or helmet Bluetooth intercoms.
- **Messages & Notifications:** Safe notification banners with Text-to-Speech (TTS) read-aloud, voice replies, and one-tap quick replies.
- **Voice Assistant:** Hands-free voice control for navigation, calling, messaging, and music.

### Dual-Mode Maps: Car + Motorcycle Navigation
- **Open-Source Primary + Google Maps Backup:** Uses **MapLibre GL + Valhalla/OSRM** for offline-capable Car & Motorcycle routing, with **Google Maps** available as a fallback.
- **Instant Mode Switching:** Toggle seamlessly between **Car** and **Motorcycle** navigation profiles.
- **Car Navigation:** Highway/toll routing, lane guidance, traffic awareness, and fuel/EV station POIs.
- **Motorcycle Navigation:**
  - Highway/toll avoidance options and scenic/twisty route preferences.
  - High-contrast rider HUD, elevation/gradient, fuel pit-stop alerts, and helmet intercom voice guidance.
- **Route Comparison & Handoff:** Compare Car vs. Motorcycle ETAs side-by-side, import/record GPX tracks, and send destinations from your pocket phone to the BikePlay display.

### Long-Journey Battery Efficiency
- **BLE-First Companion:** Pocket phone stays on low-power BLE/Bluetooth and only activates Wi-Fi Direct on demand — no continuous video encoding or redundant GPS polling.
- **Adaptive GPS & Map FPS:** Scales location frequency and MapLibre frame rate (`15–60 fps`) based on speed and upcoming turns.
- **OLED True-Black & Eco Turn-Wake Mode:** Cuts display power draw and supports screen-dimming between turns for long rides.

### Wireless Connectivity (Bluetooth + Wi-Fi)
- **Bluetooth (HFP / A2DP / AVRCP / BLE):** Handles calls, audio streaming, media controls, and fast device discovery.
- **Wi-Fi / Wi-Fi Direct:** High-bandwidth local channel for route handoff, rich media metadata, notification sync, and optional screen mirroring.
- **Auto-Reconnect:** Automatically links when powered on or when your primary phone is in range.

---

## Architecture Overview

```mermaid
flowchart LR
    subgraph DeviceB["Device B: Primary Phone (Pocket/Bag)"]
        BT_B["Bluetooth (HFP/A2DP/AVRCP/BLE)"]
        WIFI_B["Wi-Fi / Wi-Fi Direct"]
        COMP["BikePlay Companion Service"]
    end

    subgraph DeviceA["Device A: BikePlay Head Unit (Mounted Android)"]
        CONN["Connectivity Manager"]
        UI["Jetpack Compose Cockpit UI"]
        NAV["Dual-Mode Map Engine (Car & Bike)"]
        MEDIA["Calls / Media / Messages / Voice"]
    end

    BT_B <-->|"Calls, Audio, Control"| CONN
    WIFI_B <-->|"Data, Sync, Route Handoff"| CONN
    CONN --> UI
    UI --> NAV
    UI --> MEDIA
```

---

## Planned Tech Stack

- **Language:** Kotlin (Coroutines, Flow)
- **UI:** Jetpack Compose, Material 3 (Adaptive Cockpit & Glove Mode)
- **Architecture:** Clean Architecture (Multi-module), MVVM/MVI, Hilt DI
- **Maps & Routing:** MapLibre GL + Valhalla/OSRM (Primary) & Google Maps SDK (Backup)
- **Connectivity:** Android Bluetooth Classic & BLE GATT, `WifiP2pManager` (Wi-Fi Direct), Ktor WebSockets
- **Storage:** Room Database (Offline trips, GPX tracks, favorites) & DataStore

---

## Project Structure (Planned)

```text
BikePlay/
├── app/                 # Head Unit Android application
├── companion/           # Companion Android app for primary phone
├── core/
│   ├── common/          # Shared models & utilities
│   ├── ui/              # Cockpit Compose components & themes
│   ├── connectivity/    # Bluetooth, BLE & Wi-Fi Direct engine
│   └── database/        # Room DB & preferences
├── feature/
│   ├── dashboard/       # Split-screen home & app launcher
│   ├── maps/            # Car + Bike (Motorcycle/Bicycle) navigation
│   ├── phone/           # Dialer, contacts & call UI
│   ├── media/           # Now Playing & media controls
│   ├── messages/        # TTS notifications & quick replies
│   └── settings/        # Profiles, themes, pairing & focus modes
├── PLAN.md              # Detailed technical & phased implementation plan
└── README.md            # This file
```

---

## Development Roadmap

- [ ] **Phase 1:** Project setup, multi-module architecture & CarPlay-style Cockpit UI shell
- [ ] **Phase 2:** Bluetooth + Wi-Fi Direct pairing, auto-reconnect & Companion sync
- [ ] **Phase 3:** Dual-mode Maps & Navigation (Car, Motorcycle & Bicycle profiles + GPX)
- [ ] **Phase 4:** Phone calls, Media player, TTS Messages & Voice Assistant integration
- [ ] **Phase 5:** Real-world car/helmet intercom testing, offline hardening & release builds

---

## Next Steps

All architectural decisions are locked in [PLAN.md](./PLAN.md). Ready to begin **Phase 1: Project Setup & Cockpit UI Shell** upon confirmation.
