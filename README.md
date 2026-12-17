<div align="center">

# IoT Node

**Turn any Android device into a configurable, real-time & batched IoT Telemetry Node over HTTP/HTTPS and MQTT/MQTTS.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Android API](https://img.shields.io/badge/API-24%2B%20(Target%2036)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![OkHttp3](https://img.shields.io/badge/HTTP%2FHTTPS-OkHttp3-000000?style=for-the-badge&logo=square&logoColor=white)](https://square.github.io/okhttp/)
[![Eclipse Paho](https://img.shields.io/badge/MQTT%2FMQTTS-Eclipse%20Paho-660066?style=for-the-badge&logo=eclipsemosquitto&logoColor=white)](https://eclipse.dev/paho/)
[![Android CI](https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)](.github/workflows/android-ci.yml)

</div>

---

## Overview

**IoT Node** is a native Android Kotlin application built with Jetpack Compose that transforms a phone into a multi-sensor IoT telemetry edge node. It streams real hardware **GPS** (`FusedLocationProviderClient` with `LocationManager` fallback) and **IMU** (`Accelerometer`, `Gyroscope`, `Magnetometer` + fused compass orientation) readings with live runtime reconfiguration, thread-safe in-memory batching, background `ForegroundService` execution, and full **HTTP/HTTPS** + **MQTT/MQTTS** transport support.

### Key Highlights

- **Real Hardware Sensors** — Live GPS (`lat`, `lon`, `alt`, `speed`, `accuracy`) and 3-axis IMU (`accel`, `gyro`, `mag`, `azimuth`, `pitch`, `roll`) with per-sensor runtime toggles and dynamic sampling intervals (`50ms–60000ms`).
- **Dual Delivery Engine** — Switch dynamically between **REALTIME** streaming (periodic dispatch) and **BATCH** mode (collects exact `N` payloads in a thread-safe in-memory queue and dispatches a single JSON array).
- **HTTP/HTTPS & MQTT/MQTTS** — Full OkHttp3 support (`None`, `API Key` custom header, `Bearer Token`, `Basic Auth`) and Eclipse Paho MQTT v3 (`tcp://` & `ssl://`, topic, client ID, username/password).
- **Screen-Off Reliability** — Runs inside a location `ForegroundService` with `PARTIAL_WAKE_LOCK` and live notification controls.
- **Diagnostics & Zero Dummy Data** — Honest sensor availability/calibration states, inline field validation, and an in-app timestamped diagnostic log viewer (`NodeLogger`).

---

## Screenshots

<div align="center">
<table>
  <tr>
    <td align="center" width="33%">
      <strong>Overview</strong><br />
      <img src="docs/overview.jpg" alt="Overview Screen" width="230" /><br />
      <sub>Compass gimbal, GPS Fix &amp; IMU sparkline</sub>
    </td>
    <td align="center" width="33%">
      <strong>Live Telemetry</strong><br />
      <img src="docs/live-telemetry.jpg" alt="Live Telemetry Screen" width="230" /><br />
      <sub>Buffer counter, IMU waveform &amp; progress ring</sub>
    </td>
    <td align="center" width="33%">
      <strong>Gateway &amp; Stats</strong><br />
      <img src="docs/gateway-stats.jpg" alt="Gateway & Stats Screen" width="230" /><br />
      <sub>Latency/status bars, mode/auth cards &amp; logs</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <strong>Node Config (Sensors)</strong><br />
      <img src="docs/node-config.jpg" alt="Node Config Sensors" width="230" /><br />
      <sub>Sensor toggles &amp; dynamic sampling interval</sub>
    </td>
    <td align="center" width="33%">
      <strong>Node Config (Protocol)</strong><br />
      <img src="docs/node-config-protocol.jpg" alt="Node Config Protocol" width="230" /><br />
      <sub>Batching mode &amp; HTTP/HTTPS + MQTT/MQTTS</sub>
    </td>
    <td align="center" width="33%"></td>
  </tr>
</table>
</div>

---

## Project Structure

```text
.
├── .github/
│   └── workflows/
│       └── android-ci.yml                  # CI/CD: Unit tests, Debug APK, Signed Release APK & AAB
├── docs/                                   # Real app screenshots & documentation assets
│   └── README.md
├── app/
│   ├── build.gradle.kts                    # App module config (Compose, OkHttp3, Paho MQTT, Play Location)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml         # Permissions & TelemetryForegroundService declaration
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt         # Edge-to-edge host, runtime permissions & navigation
│       │   │   ├── data/
│       │   │   │   └── ConfigRepository.kt # SharedPreferences persistence for node & credentials
│       │   │   ├── model/
│       │   │   │   └── TelemetryModels.kt  # Immutable config, sensor snapshots, payloads & metrics
│       │   │   ├── network/
│       │   │   │   ├── HttpTelemetryClient.kt # OkHttp3 HTTP/HTTPS client + Auth headers
│       │   │   │   └── MqttTelemetryClient.kt # Paho MQTT/MQTTS client + TLS & QoS 1
│       │   │   ├── sensors/
│       │   │   │   └── SensorEngine.kt     # SensorManager (IMU) + FusedLocation/LocationManager (GPS)
│       │   │   ├── service/
│       │   │   │   └── TelemetryForegroundService.kt # Background ForegroundService + WakeLock
│       │   │   ├── telemetry/
│       │   │   │   ├── NodeLogger.kt       # Thread-safe Logcat + in-app diagnostic log ring buffer
│       │   │   │   ├── TelemetryBatchQueue.kt # Bounded thread-safe FIFO queue with front-requeue
│       │   │   │   └── TelemetryController.kt # Orchestrates sampling, batching, dispatch & live config
│       │   │   └── ui/
│       │   │       ├── TelemetryViewModel.kt
│       │   │       ├── components/
│       │   │       │   └── TelemetryCharts.kt # CompassRing, Sparkline, Waveform, BarChart, PillNav
│       │   │       ├── screens/
│       │   │       │   ├── OverviewScreen.kt
│       │   │       │   ├── LiveStreamScreen.kt
│       │   │       │   ├── GatewayStatsScreen.kt
│       │   │       │   └── ConfigScreen.kt
│       │   │       └── theme/
│       │   │           ├── Color.kt
│       │   │           ├── Theme.kt
│       │   │           └── Type.kt
│       │   └── res/
│       │       ├── drawable/               # Custom adaptive launcher icon vector assets
│       │       ├── font/                   # Bundled Plus Jakarta Sans & JetBrains Mono
│       │       └── values/                 # App strings & theme resources
│       └── test/java/com/example/
│           ├── ExampleUnitTest.kt
│           └── TelemetryNodeUnitTest.kt    # Batch queue, URI resolution & sanitization unit tests
├── gradle/
│   └── libs.versions.toml                  # Centralized dependency version catalog
└── settings.gradle.kts
```

---

## System Architecture

```mermaid
flowchart LR
    subgraph Hardware["Android Hardware & OS"]
        GPS["FusedLocationProviderClient\n(+ LocationManager fallback)"]
        IMU["SensorManager\n(Accel / Gyro / Mag)"]
    end

    subgraph Core["Telemetry Engine"]
        SE["SensorEngine\n(StateFlows)"]
        TC["TelemetryController\n(Sampling & Dispatch Coroutines)"]
        BQ["TelemetryBatchQueue\n(In-Memory Thread-Safe Queue)"]
        CFG["ConfigRepository\n(SharedPreferences)"]
        FGS["TelemetryForegroundService\n(Location FGS + WakeLock)"]
    end

    subgraph Transport["Network Clients"]
        HTTP["HttpTelemetryClient\n(OkHttp3 • HTTP/HTTPS)"]
        MQTT["MqttTelemetryClient\n(Eclipse Paho • tcp/ssl)"]
    end

    subgraph UI["Jetpack Compose UI (M3)"]
        VM["TelemetryViewModel"]
        S1["OverviewScreen"]
        S2["LiveStreamScreen"]
        S3["GatewayStatsScreen\n(+ Diagnostic Logs)"]
        S4["ConfigScreen"]
    end

    GPS --> SE
    IMU --> SE
    SE --> TC
    CFG --> TC
    CFG --> SE
    TC <--> BQ
    TC <--> FGS
    TC --> HTTP
    TC --> MQTT
    TC --> VM
    CFG --> VM
    VM --> S1
    VM --> S2
    VM --> S3
    VM --> S4
```

### Data & Thread-Safety Flow

1. **Sensor Acquisition (`SensorEngine`)**: Registers only enabled sensors at the configured `samplingIntervalMs` and computes fused azimuth/pitch/roll via `SensorManager.getRotationMatrix`. Location updates prefer `FusedLocationProviderClient` and fall back to `LocationManager` automatically if Google Play Services is unavailable.
2. **In-Memory Queueing (`TelemetryBatchQueue`)**: Sampling coroutines enqueue sanitized `TelemetryPayload` snapshots into a bounded, mutex/lock-synchronized `ArrayDeque` (no Room DB overhead).
3. **Dispatch Modes (`TelemetryController`)**:
   - **Batch (`N`)**: Waits until `queue.size >= N`, drains an exact `N`-element `JSONArray`, and transmits it as one payload.
   - **Realtime**: Drains available payloads every `sendIntervalMs` and transmits immediately.
   - **Failure Recovery**: Failed network deliveries re-prepend payloads to the front of the queue (`requeueFront`) and surface exact errors in `GatewayStatsScreen` and `NodeLogger`.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin 2.4 (`Coroutines`, `StateFlow`) |
| **UI Framework** | Jetpack Compose + Material Design 3 + Custom Canvas Graphics |
| **Typography** | Local bundled `Plus Jakarta Sans` & `JetBrains Mono` |
| **Location & Sensors** | Android `SensorManager`, `FusedLocationProviderClient` (21.3.0), `LocationManager` |
| **HTTP / HTTPS** | `OkHttp3` 4.10.0 (`None`, `API Key`, `Bearer`, `Basic` Auth) |
| **MQTT / MQTTS** | `org.eclipse.paho.client.mqttv3` 1.2.5 (`tcp://`, `ssl://`, QoS 1) |
| **Local Persistence** | Android `SharedPreferences` |
| **Background Execution** | `ForegroundService` (`foregroundServiceType="location"`) + `PARTIAL_WAKE_LOCK` |
| **Build & CI** | Gradle Kotlin DSL, JDK 21, GitHub Actions |

---

## How to Build

### Prerequisites

- **JDK 21** (Temurin or equivalent)
- **Android SDK** (Compile SDK 36, Min SDK 24)
- Android Studio Ladybug / Meerkat+ (optional for IDE builds)

### Local CLI Build & Tests

1. **Clone the repository:**
   ```bash
   git clone <your-repo-url>
   cd <repo-folder>
   ```
2. **Run JVM unit tests:**
   ```bash
   ./gradlew :app:testDebugUnitTest --tests "com.example.TelemetryNodeUnitTest" --tests "com.example.ExampleUnitTest"
   ```
3. **Build the Debug APK:**
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`
4. **Build the Release APK & AAB** (requires upload keystore environment variables or `my-upload-key.jks`):
   ```bash
   export KEYSTORE_PATH=/path/to/my-upload-key.jks
   export STORE_PASSWORD=your_store_password
   export KEY_PASSWORD=your_key_password
   ./gradlew :app:assembleRelease :app:bundleRelease
   ```

---

## How to Deploy

### 1. Automated CI/CD via GitHub Actions

This repository includes [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml):

- **Triggers**: Pushes to `main` / `master`, version tags (`v*`), pull requests, and manual `workflow_dispatch`.
- **Debug Job**: Runs unit tests, builds `app-debug.apk`, signs (v1/v2/v3) & `zipalign`-verifies it, and uploads the `iot-node-debug-apk` artifact.
- **Release Job**: Builds and signs `app-release.apk` & `app-release.aab`, uploads both artifacts, and automatically publishes a **GitHub Release** when pushing a tag like `v1.0.0`.

#### Required GitHub Repository Secrets (for permanent Release signing)

| Secret Name | Description |
| :--- | :--- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `.jks` upload keystore (`base64 -w0 my-upload-key.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for alias `upload` |

> If `RELEASE_KEYSTORE_BASE64` is not set, CI generates an ephemeral release keystore for testing purposes.

### 2. Direct Device Install & Play Store Distribution

- **Direct APK Sideload**: Download `iot-node-debug-apk` or `iot-node-release-apk` from GitHub Actions artifacts (or GitHub Releases) and install via `adb install app-release.apk` or directly on Android.
- **Google Play Console**: Upload the signed `app-release.aab` artifact (`iot-node-release-aab`) to your Internal / Closed / Production track in Google Play Console.
