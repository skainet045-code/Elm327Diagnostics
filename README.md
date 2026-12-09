# Elm327Diagnostics

Open-source Android application for communicating with ELM327-compatible OBD-II adapters.

## Current status — 0.2.0
- Kotlin, Jetpack Compose, Material 3; Android API 26+
- Wi-Fi TCP transport (default 192.168.0.10:35000)
- Bluetooth Classic RFCOMM/SPP transport
- Bluetooth LE transport using the Nordic UART Service (NUS) profile
- USB serial transport through usb-serial-for-android (CH340, FTDI, CP210x drivers supported by the library)
- Runtime Bluetooth permission request for Android 12+
- OBD-II Mode 01 parser for common live PIDs and Mode 03 DTC parser
- Editable PID catalog bundled at app/src/main/assets/pids.json
- GitHub Actions builds a debug APK and runs unit tests on every push to main

The currently visible connection screen still connects through Wi-Fi. Bluetooth and USB transport classes are implemented as reusable transport backends; device discovery/selection and a unified connection picker are the next UI integration step. BLE currently targets Nordic UART Service UUIDs; adapters using proprietary GATT profiles need their UUIDs configured.

The parser and JSON catalog are implemented and unit-tested, but live polling and DTC display are not yet connected to the screen. No physical adapter or vehicle has been validated in this development milestone.

## Build
Requires Android Studio/JDK 17 and Android SDK Platform 36.
Run:
```bash
gradle :app:assembleDebug :app:testDebugUnitTest
```
The debug APK is at app/build/outputs/apk/debug/app-debug.apk. GitHub Actions uploads it as the Elm327Diagnostics-debug-apk artifact.

## Extending the PID catalog
Edit app/src/main/assets/pids.json. Each entry contains:
- pid: hexadecimal Mode 01 PID (without 01 prefix)
- name: display name
- unit: display unit
- description: human-readable description
- formula: parser formula key (currently rpm, temperature, speed, maf, load, voltage)

A new PID formula must also be implemented in ObdParser before the parser can decode it. The JSON file is suitable for community contributions via pull requests; it does not download remote definitions at runtime.

## Safety
- Diagnose only while the vehicle is stationary.
- Mode 03 reads stored trouble codes; clearing codes is intentionally not implemented.
- OBD-II support varies by vehicle, adapter firmware and protocol.
- Cheap/counterfeit adapters may behave differently from genuine devices.
- This project is provided "as is", without warranty.

## License
MIT. See LICENSE.
