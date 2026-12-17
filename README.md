# DroidScope

**DroidScope** is an all-in-one Android device diagnostics and monitoring app built with **Kotlin** and **Jetpack Compose**. It shows detailed hardware and system information, monitors performance in real time, tests device hardware, and saves shareable health reports, all in a dark Material 3 interface.

---

## ✨ Features

### 📱 System Info
- Android version, build, security patch and device details
- CPU (cores, live and min/max frequencies), RAM, storage and display specs (resolution, density, refresh rate)

### 📈 Performance (live monitor)
- Real-time CPU, RAM and thermal charts
- A **Device Health** summary that rates the current state
- Configurable auto-refresh interval

### 🔋 Battery
- Level, health, status, temperature, voltage and live charge/discharge current

### 🌡️ Sensors Hub
- Lists every sensor on the device, with live readings and a detail view for each

### 💾 Storage
- Total, used and free space, shown in decimal (GB) or binary (GiB) units

### 🌐 Network Tools
- Connection type (Wi-Fi, Cellular, Ethernet, VPN), IP and Wi-Fi details
- Live data traffic (RX/TX)
- TCP **ping** test
- **Speed test** (download and upload) via Cloudflare, with a data cap per test

### 🧪 Hardware Tests
- **Display test**: solid colours, grid, gradients and refresh rate
- **Touch test**: multi-touch and dead-zone check
- **Hardware test**: cameras, flashlight, speaker, microphone level and vibration

### 📦 Installed Apps
- Package name, version, installer source and permissions (dangerous ones highlighted)
- Launch an app from its detail page

### 📄 Reports & History
- Generate and save reports: *Full Device Health*, *System*, *Performance*, *Battery*, *Sensors* and *Hardware Test*
- Export reports as **PDF** and share them
- **History**: metric snapshots recorded over time, optionally in the background with WorkManager

### ⚙️ Settings
- Theme accent colours (Purple, Blue, Green, Orange, Pink)
- Temperature unit (°C / °F) and storage size unit
- Auto-refresh and snapshot intervals, background recording
- Clear history and delete all reports

---

## 🛠️ Tech Stack

| Area | Library |
|---|---|
| Language | Kotlin 2.2 |
| UI | Jetpack Compose, Material 3, Material Icons Extended |
| Navigation | Navigation Compose |
| Architecture | MVVM (ViewModels, Repositories, Kotlin Flow) |
| Local database | Room (with KSP) |
| Preferences | DataStore Preferences |
| Background work | WorkManager |
| Fonts | Inter |

- **Min SDK:** 24 (Android 7.0)
- **Target / Compile SDK:** 37
- **Build:** Gradle Kotlin DSL with a version catalog (`gradle/libs.versions.toml`)

---

## 📂 Project Structure

```
app/src/main/java/com/example/droidscope/
├── DroidScopeApplication.kt     # App class
├── MainActivity.kt              # Entry point
├── data/                        # Repositories and device APIs
│   ├── DeviceInfoRepository.kt  # CPU, RAM, storage, display
│   ├── BatteryMonitor.kt        # Battery state as a Flow
│   ├── SensorRepository.kt      # Sensor list and readings
│   ├── NetworkRepository.kt     # Connectivity, ping, speed test
│   ├── AppsRepository.kt        # Installed apps and permissions
│   ├── HardwareTester.kt        # Camera, torch, speaker, mic, vibration
│   ├── ThermalMonitor.kt        # Thermal state
│   ├── ReportGenerator.kt       # Builds diagnostic reports
│   ├── PdfExporter.kt           # Exports reports to PDF
│   ├── SnapshotRecorder.kt      # Records metric snapshots
│   ├── HistoryWorker.kt         # Background history recording
│   ├── SettingsRepository.kt    # DataStore settings
│   └── db/                      # Room database, entities, DAOs
└── ui/
    ├── navigation/              # NavHost and routes
    ├── screens/                 # All Compose screens
    ├── components/              # Shared UI components and charts
    ├── theme/                   # Colours, typography, accents
    └── *ViewModel.kt            # ViewModels
```

---

## 🔐 Permissions

| Permission | Why it is needed |
|---|---|
| `CAMERA` | Camera and flashlight tests |
| `RECORD_AUDIO` | Microphone test |
| `VIBRATE` | Vibration test |
| `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Network info, ping and speed test |
| `ACCESS_FINE/COARSE_LOCATION` | *Optional*: Android only shows the Wi-Fi network name (SSID) when location is granted |

The app does **not** use `QUERY_ALL_PACKAGES`. It uses a `<queries>` filter, so the Installed Apps screen lists apps that have a launcher icon.

---

## 🚀 Getting Started

### Requirements
- A recent version of Android Studio
- JDK 17 or newer
- An Android device or emulator running Android 7.0 (API 24) or higher

### Build and run
```bash
git clone https://github.com/arjunkalliyel/droidScope.git
cd droidScope
./gradlew assembleDebug        # build a debug APK
./gradlew installDebug         # install on a connected device
```
Or open the project in Android Studio and click **Run ▶**.

> A real device is recommended. Emulators do not have many sensors, cameras or battery readings.

---

## 🔒 Privacy

All device data stays **on the device**. Reports and history are stored locally in a Room database. The only network traffic is the optional ping and the speed test (`speed.cloudflare.com`).

---

## 📜 License

The Inter font is included under the SIL Open Font License (see `app/src/main/assets/inter_license.txt`).
