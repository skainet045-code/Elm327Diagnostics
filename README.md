# Elm327Diagnostics

Open-source Android application for communicating with ELM327-compatible OBD-II adapters over Wi-Fi.

## Current status

Version **0.1.0** is the first development milestone:
- Kotlin, Jetpack Compose and Material 3
- API 26 (Android 8.0) minimum
- Wi-Fi TCP transport (default `192.168.0.10:35000`)
- ELM initialization: `ATZ`, `ATE0`, `ATL0`, `ATS0`, `ATSP0`
- Simple terminal log and manual `ATZ` test

This is an early development build. It has not yet been validated against a physical adapter or vehicle. Do not use it while driving. It currently sends adapter configuration commands only; it does not read or clear vehicle trouble codes.

## Requirements

- Android Studio with JDK 17
- Android SDK Platform 36
- Android 8.0 (API 26) or newer
- A Wi-Fi ELM327 adapter and its IP address/TCP port

## Build

Open this repository in Android Studio and allow Gradle sync to finish, then run the `app` configuration on an Android device.

You can also build from a machine with Gradle 8.13 installed:

```bash
gradle :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Connect

1. Power the ELM327 adapter from the vehicle's OBD-II port.
2. Connect the phone to the adapter's Wi-Fi network.
3. Check the adapter documentation for its IP address and TCP port.
4. Open the app, enter the address and port, and tap **Connect**.
5. Inspect the terminal output. Use **Test (ATZ)** to send a reset command again.

The default address and port are common defaults only; adapters vary. Android may warn that the adapter's Wi-Fi network has no internet access. Keep the phone connected to that network if prompted.

## Architecture

```text
app/src/main/java/com/example/elmdiag/
├── data/       # TCP socket transport
├── domain/     # transport contract, protocol and exchange model
└── ui/         # ViewModel and Compose screen
```

## Safety and limitations

- The app opens a TCP connection only to the IP and port entered by the user.
- No vehicle commands that change ECU state are implemented.
- OBD-II support varies by vehicle, adapter and protocol.
- Cheap or counterfeit ELM327 adapters may behave differently from genuine devices.
- Always diagnose a stationary vehicle. Never operate the app in a way that distracts the driver.
- This project is provided "as is", without warranty.

## Roadmap

- [ ] Verify Wi-Fi communication with physical adapters
- [ ] Add automated unit tests for protocol parsing
- [ ] Read standard OBD-II live PIDs (Mode 01)
- [ ] Read and decode diagnostic trouble codes (Mode 03)
- [ ] Add Bluetooth Classic transport
- [ ] Export diagnostic sessions

## License

MIT. See [LICENSE](LICENSE).
