# АВТОСКАН РФ

**Диагностика ВАЗ / ГАЗ / УАЗ**

[![Android CI](https://github.com/skainet045-code/Elm327Diagnostics/actions/workflows/android.yml/badge.svg)](https://github.com/skainet045-code/Elm327Diagnostics/actions/workflows/android.yml) [![CodeQL](https://github.com/skainet045-code/Elm327Diagnostics/actions/workflows/codeql.yml/badge.svg)](https://github.com/skainet045-code/Elm327Diagnostics/actions/workflows/codeql.yml)

Professional Android diagnostic scanner for Russian vehicles and the Russian-market fleet: VAZ/Lada, GAZ and UAZ. A catalog entry does not imply enhanced ECU compatibility. Factory KWP2000 and domestic CAN ECU diagnostics are the primary product path; generic OBD-II is a secondary baseline for compatible vehicles. The product direction is a single paid edition: no free tier, no ad-supported edition, and no feature-crippled free build.

## Current engineering baseline — 0.3.0

- Kotlin, Jetpack Compose, Material 3; Android API 26+
- Unified connection picker for Wi-Fi TCP, Bluetooth Classic SPP, Bluetooth LE and USB serial
- Wi-Fi defaults: `192.168.0.10:35000`
- Bluetooth Classic: paired-device picker using RFCOMM/SPP
- Bluetooth LE: nearby-device scan and Nordic UART Service (NUS) GATT profile
- USB: attached-device picker and permission request through `usb-serial-for-android`
- OBD-II initialization and serialized command execution
- Mode 01 support-bitmap discovery (0100/0120/0140) before live polling
- Live dashboard with supported-PID discovery, prioritized polling, history charts and timestamp boundaries
- Generic OBD-II services: Mode 01 live data, Mode 02 freeze frame, Mode 03 stored DTCs, Mode 04 clear request/response handling, Mode 05 oxygen-sensor tests, Mode 06 monitor tests, Mode 07 pending DTCs, Mode 09 vehicle information and Mode 0A permanent DTCs
- Bundled Mode 01 runtime catalogue contains 92 parser-backed PIDs. Planned and unimplemented definitions are excluded from runtime assets.
- Limited UDS support for VIN/DID identification, DTC snapshots and supported extended-record discovery on explicitly supported domestic CAN ECUs; unsupported services are not guessed or forced
- ISO-TP Classical CAN codec/reassembly is retained as an internal transport component for supported domestic CAN ECUs; it is not exposed as a user-facing laboratory and does not imply a compatible raw-CAN adapter is present
- Vehicle profiles for domestic makes, saved diagnostic sessions, CSV/PDF exports and session comparison
- 756 offline Russian-language DTC records: standardized generic ranges P0xxx, P2xxx, B0xxx and C0xxx plus the original domestic reference entries. Manufacturer-specific P1xxx/B1xxx meanings are intentionally not generalized without make/ECU-specific source data; generic cause/check guidance is advisory, not a component diagnosis.
- Domestic ECU templates are stored separately in `app/src/main/assets/domestic_ecus.json`. The offline reference catalog `rus_vehicles_catalog.json` is limited to VAZ/Lada, GAZ and UAZ and lists domestic vehicle/ECU families as candidates. Candidate records are not compatibility claims; missing headers, sessions and requests remain unset rather than guessed.
- Live-data diagnostic presets prioritize only Mode 01 PIDs confirmed by the active ECU support bitmap; engineering Min/Max values are tracked from decoded readings.
- Telemetry recording supports locally persisted manual and newly observed generic-DTC event markers, with chart overlays and marker navigation in the session journal.
- Adapter ATRV supply readings above 18 V switch the dashboard voltage gauge to a 24 V scale after adapter diagnostics; this is adapter supply voltage, not ECU PID 42.
- Premium industrial АВТОСКАН РФ interface, branded launcher icon and splash screen
- GitHub Actions builds the debug APK plus release APK/AAB (signed only when all RuStore signing secrets are configured), runs JVM unit tests, Android Lint and emulator UI tests for pull requests and pushes to `main`; test reports and available APK/AAB artifacts are uploaded even when later checks fail

This is an engineering build, not a finished commercial release. A successful CI build proves compilation and unit tests, not compatibility with every vehicle or adapter. No physical vehicle/adapter validation is implied by the build.

## Paid-product policy

The intended public product is one paid edition. There will be no free tier, ad-supported edition, or intentionally crippled free version. Initial distribution priority is Russian Android app stores, starting with RuStore and followed by other suitable local storefronts. Google Play is a later expansion channel. Validate each store's current build formats, payment rules, moderation requirements and update process separately.

The repository is publicly viewable but is now marked proprietary: no open-source permission is granted to copy, modify, redistribute, or commercially exploit the original project code without written permission from the applicable rights holder. This change applies prospectively and does not revoke rights already granted under earlier MIT-licensed versions; recipients of those versions may continue to rely on the MIT license that accompanied them. Third-party dependencies and materials remain governed by their own licenses.

See [commercial product strategy](docs/PRODUCT_STRATEGY.md) and [paid release checklist](docs/PAID_RELEASE_CHECKLIST.md).

## Adapter compatibility notes

- **Wi-Fi:** TCP ELM327 adapters using the configured host and port.
- **Bluetooth Classic:** paired adapters exposing the standard SPP/RFCOMM service.
- **Bluetooth LE:** currently supports BLE adapters exposing Nordic UART Service UUIDs. Proprietary GATT profiles require a profile definition and are not assumed compatible.
- **USB:** supported serial chipsets depend on the USB serial library's driver/prober and device firmware; CH340, FTDI and CP210x families are intended targets.
- Factory-specific domestic modules depend on the exact ECU hardware/software, vehicle configuration, transport and adapter. The current M74 KWP path is ECU-specific; other candidate profiles do not imply that enhanced PIDs or service functions are already implemented.
- Reported compatibility must include the exact vehicle year/engine/market, adapter model/chipset, transport, detected protocol and observed ECU response. A make/model catalog entry alone is not a compatibility claim.

No physical adapter or vehicle has been validated by this repository's CI.

## Build

Requires Android Studio, JDK 17 and Android SDK Platform 37.2 (compile API minor level 2). The checked CI toolchain uses Android Gradle Plugin 9.4.1, Gradle 9.9.4, Kotlin 2.5.0 and the stable Jetpack Compose BOM 2026.12.00.

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
./gradlew :app:assembleRelease :app:bundleRelease
# With an Android emulator running:
./gradlew :app:connectedDebugAndroidTest
```

### GitHub Codespaces

The repository includes a Dev Container with JDK 17, Android SDK Platform 37.2, Build Tools 37.0.0, Platform Tools and the Android command-line tools. Open **Code → Codespaces → Create codespace on `release/autoscan-rf-rustore`** to use the configured environment. On first creation, the container image installs the SDK; the post-create check verifies the Gradle Wrapper and SDK installation. The local verification command is `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions uploads it as the `АВТОСКАН-РФ-debug-apk` artifact. Debug artifacts are for engineering/testing, not paid customer distribution. CI tooling dependencies are pinned in `requirements-dev.txt`; Dependabot checks Gradle plugins, app dependencies, Python tooling and GitHub Actions weekly.

### RuStore release signing

Release shrinking is enabled with R8 and resource shrinking. A local signed build can read an ignored root-level `keystore.properties` file; copy `keystore.properties.example` and replace its placeholders. Never commit the real properties file or keystore. The same values can be supplied as environment variables: `RUSTORE_KEYSTORE_PATH`, `RUSTORE_KEYSTORE_PASSWORD`, `RUSTORE_KEY_ALIAS`, and `RUSTORE_KEY_PASSWORD`.

GitHub Actions can create signed APK/AAB artifacts when these repository Actions secrets are configured: `RUSTORE_KEYSTORE_BASE64` (base64-encoded JKS/keystore), `RUSTORE_KEYSTORE_PASSWORD`, `RUSTORE_KEY_ALIAS`, and `RUSTORE_KEY_PASSWORD`. Without all signing credentials the release tasks remain unsigned, which is suitable for CI verification but not store submission. Keep the signing key backed up securely; do not upload it as a build artifact.

## Extending the PID catalog

Edit `library/obd2/pid-catalog.json`, then run `python scripts/generate_pid_asset.py` to regenerate the app asset. Only entries marked `implemented_in_app` are included in runtime polling; `planned` records are reference-only. Each runtime entry contains:

- `pid`: hexadecimal Mode 01 PID without the `01` service prefix
- `name`: display name
- `unit`: display unit
- `description`: human-readable description
- `formula`: parser formula key

The parser supports the formula keys used by the bundled runtime subset, including `rpm`, `temperature`, `speed`, `maf`, `load`, `voltage`, `trim`, `o2_voltage`, `wideband_lambda`, `catalyst_temp`, pressure, fuel-rate, maximum MAF and EVAP-pressure formulas. Every new formula must be implemented and covered by parser tests and canonical regression vectors. The catalog is bundled with the app; it does not download remote definitions or execute downloaded code.

See the [standards and regulatory registry](docs/standards/README.md) and the [unified engineering reference library](library/README.md) for original OBD-II, UDS and J1939 metadata, schemas, protocol maps and implementation notes. The reference library is a growing engineering resource, not a complete standards reproduction or compliance certificate. Proprietary SAE/ISO full texts are not redistributed without the applicable licence.

See [ELM327 / OBD-II engineering reference](docs/OBDII_ELM327_REFERENCE.md) for the service matrix, adapter command families, PID formula coverage, compatibility limits and public reference sources. See [compatibility validation](docs/COMPATIBILITY_VALIDATION.md) for how real vehicle/adapter support is recorded and verified.

## Safety and diagnostic limits

- Use the app only while the vehicle is safely parked.
- Modes 03, 07 and 0A read stored, pending and permanent generic powertrain DTCs respectively. Mode 04 is an explicit, user-confirmed clear request; it is never automatic and may be rejected by the ECU. Clearing codes can erase diagnostic evidence and reset emissions readiness.
- An empty generic DTC response does not prove that the vehicle has no faults.
- Generic OBD-II is not a replacement for manufacturer-specific workshop diagnostics.
- Never rely on a phone dashboard while driving.
- This project is provided "as is", without warranty.

## License

The original project code is proprietary and all rights are reserved unless written permission is granted. See [LICENSE](LICENSE) and [third-party notices](THIRD_PARTY_NOTICES.md). Previously distributed MIT-licensed versions remain subject to the MIT terms that accompanied those versions.


### Russian-first interface
The Android dashboard labels, generic sensor catalog, and common fault-code explanations are presented in Russian for the initial Russia-first release.

## Project governance and security

- [Security policy](SECURITY.md)
- [Contribution and verification guide](CONTRIBUTING.md)
- [GitHub automation and administrator setup](docs/GITHUB_PROJECT_SETUP.md)

## Diagnostic feature access map

The main bottom navigation is **Блок · Параметр · Ошибки · Тесты · Журнал**. User-facing vehicle and ECU selection is limited to VAZ/Lada, GAZ and UAZ. Factory KWP2000/CAN diagnostics take priority; generic OBD-II remains available as a compatibility layer.

- **Errors:** Mode 03 stored DTC, Mode 07 pending DTC, Mode 0A permanent DTC, explicit Mode 04 confirmation, Mode 02 freeze-frame and Mode 05 oxygen-sensor test results; Mode 06 monitor tests remain on this screen.
- **Тесты:** паспорт отечественного ЭБУ, доступные заводские процедуры и безопасные исполнительные тесты только для подтверждённых профилей; read-only терминал и диагностика адаптера.
- **Параметр:** карточки, инженерная таблица, несколько графиков, заводские параметры KWP2000/UDS, сырые ответы и паспорт ЭБУ.
- **Session history:** open and delete saved sessions, compare two sessions, save CSV and PDF reports through Android's document picker, review event markers and adapter log.
- **Profiles and safety:** vehicle garage, diagnostic profile selection, custom PID import/export, adapter timing and transport settings remain available. Physical verification status is metadata, not a reason to hide raw responses or the diagnostic screen.

The manual terminal is intentionally restricted to adapter AT settings and read-only OBD-II/KWP/UDS services. Mode 04, programming, actuator control and other ECU-write services are not accepted from free-form input. ISO-TP remains an internal CAN transport for supported domestic ECUs and is not exposed as a standalone tool.
