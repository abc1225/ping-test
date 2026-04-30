# Quickstart: Android Network Testing Tool

## Prerequisites

- Android Studio Hedgehog (2023.1.1) or later
- JDK 17 or later
- Android SDK 34 (Android 14) installed
- Android SDK Build-Tools 34.0.0
- Minimum target: Android 5.0 (API 21)

## Setup

1. **Open the project in Android Studio**
   ```
   File → Open → Select the project root directory
   ```

2. **Sync Gradle**
   - Android Studio should prompt automatically
   - If not: File → Sync Project with Gradle Files

3. **Configure device/emulator**
   - Create an AVD running Android 5.0 (API 21) or higher
   - Or connect a physical Android device with USB debugging enabled

4. **Run the app**
   ```bash
   ./gradlew installDebug
   ```
   Or use Android Studio's Run button (Shift+F10)

## Running Tests

```bash
# Unit tests
./gradlew testDebugUnitTest

# Instrumented UI tests (requires device/emulator)
./gradlew connectedAndroidTest
```

## Project Structure Overview

```
app/src/main/java/com/networktest/
├── ui/           # Fragments and ViewModels (4 screens)
├── data/         # Room database, entities, repositories
├── network/      # Ping/Traceroute executors and output parsers
└── util/         # Network utilities, constants
```

## Key Usage Flows

**Ping Test**:
1. Launch app → Tap "Ping Test"
2. Enter target IP/domain (e.g., `8.8.8.8` or `google.com`)
3. (Optional) Adjust ping count or select "Infinite" mode
4. Tap "Start Test" → Results appear upon completion

**Traceroute Test**:
1. Launch app → Tap "Traceroute"
2. Enter target IP/domain
3. Tap "Start Test" → Hops appear dynamically as discovered
4. Test ends automatically when destination reached or 30 hops max

**View History**:
1. Launch app → Tap "History"
2. Browse past test results (up to 50 most recent)
