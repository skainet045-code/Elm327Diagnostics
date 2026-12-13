# Third-party automotive references and license review

TORQMAX currently has its own Kotlin transport, serialized ELM command channel, OBD-II parsers and Compose UI. The projects below are reviewed as feature/protocol references. No application source files from these repositories have been copied into TORQMAX.

| Project | Verified license status | Integration decision |
|---|---|---|
| [AndrOBD](https://github.com/fr3ts0n/AndrOBD) | GitHub identifies GPL-3.0; F-Droid identifies GPL-3.0-or-later | Android application, not a drop-in Kotlin library. Do not merge its source into the MIT app without an intentional product-wide licensing change and full GPL compliance. Use as a feature reference; a separately distributed companion app is a distinct architecture option. |
| [python-OBD](https://github.com/brendan-w/python-OBD) | Current brendan-w/python-OBD pyproject declares GPL-2.0-only; README says GNU GPL v2 | Python serial library, not an Android/Kotlin library. GPL-2.0-only is incompatible with GPL-3.0-covered code for a combined derivative. Do not bundle its code with AndrOBD code in one combined program. Use protocol behavior as a reference and implement native Kotlin equivalents independently. |
| [kotlin-obd-api](https://github.com/eltonvs/kotlin-obd-api) | Apache-2.0 | Do not add as a runtime dependency yet: it overlaps existing transports/parsers. Revisit only for a clearly isolated missing capability and after API/version verification. |
| [OpenOBD](https://github.com/Foadsf/OpenOBD) | GPL-3.0 | Feature reference only. Do not copy source into this MIT-licensed project without a licensing decision. |
| [Wal33D/dtc-database](https://github.com/Wal33D/dtc-database) | MIT stated by repository; dataset description provenance is not documented | Not imported; a permissive repository license alone does not establish provenance or redistribution rights for every description. |
| [driveforgelabs/vehicle-db](https://github.com/driveforgelabs/vehicle-db) | MIT; includes third-party DTC rows imported from Wal33D with a documented provenance gap | Reviewed but not imported. Manufacturer-specific datasets and copied descriptions need independent source review. |
| [usb-serial-for-android](https://github.com/mik3y/usb-serial-for-android) | Existing project dependency | Already integrated as USB serial transport; do not add a duplicate serial library. |

## Engineering and licensing rules

- Preserve the repository's MIT license unless the owner explicitly chooses another licensing strategy after review.
- GPL-2.0-only and GPL-3.0 are not compatible for combining their covered code into one derivative work. Do not combine python-OBD source and AndrOBD source into one TORQMAX codebase/APK.
- Merely placing GPL code in another module or APK does not automatically settle whether a combined distribution is a derivative/combined work; obtain legal review before distributing a linked or tightly coupled package.
- A library's license does not automatically grant rights to datasets it packages.
- Keep third-party source code, data, and documentation attribution separate.
- Do not redistribute proprietary ECU definitions, calibration files, OEM diagnostic databases, security access keys, or service procedures without permission.
- Manufacturer-specific DTC descriptions and ECU profiles need traceable public sources or documented physical test evidence.
- Do not represent a generic ELM327 link as proof of ABS/SRS/TCM/BCM, UDS, DoIP, J1939, programming, or bidirectional test support.
- Evaluate dependencies for maintenance, Android/Kotlin compatibility, transitive dependencies, license, security advisories, APK size, and an actual feature gap before adding them.

## Native implementation plan

TORQMAX should obtain useful behavior without copying GPL implementation code:

1. Compare AndrOBD connection and ELM initialization behavior against existing Bluetooth SPP, BLE, USB and Wi-Fi transports.
2. Compare python-OBD standard command/PID definitions and response normalization against the existing Mode 01 catalog and parser.
3. Implement independently specified protocol behavior in Kotlin from protocol documentation, with parser and transport tests.
4. Preserve the existing serialized command channel and cancellation/cleanup guarantees.
5. Keep unsupported PID and ECU capabilities hidden until discovered from the actual ECU or validated against exact vehicle/ECU hardware.
6. Record provenance for every third-party data row and ship only data whose redistribution license is clear.

## Sources consulted

- [AndrOBD repository and GPL-3.0 indicator](https://github.com/fr3ts0n/AndrOBD)
- [AndrOBD F-Droid metadata (GPL-3.0-or-later)](https://f-droid.org/en/packages/com.fr3ts0n.ecu.gui.androbd/)
- [python-OBD README](https://github.com/brendan-w/python-OBD)
- [python-OBD pyproject.toml (GPL-2.0-only)](https://github.com/brendan-w/python-OBD/blob/master/pyproject.toml)
- [kotlin-obd-api](https://github.com/eltonvs/kotlin-obd-api)
- [Wal33D DTC database](https://github.com/Wal33D/dtc-database)
- [vehicle-db legal notes](https://github.com/driveforgelabs/vehicle-db/blob/main/LEGAL.md)
- [vehicle-db third-party notices](https://github.com/driveforgelabs/vehicle-db/blob/main/THIRD_PARTY_NOTICES.md)
- [USB Serial for Android](https://github.com/mik3y/usb-serial-for-android)

## Runtime dependencies reviewed for commercial distribution

The following direct runtime dependencies are used by the Android app. The listed project licenses were checked against the upstream repositories at the time of this update. Preserve the corresponding license texts and notices in distributed source/binary packages as required by each license.

| Dependency | Version in app | Upstream license | Upstream source |
|---|---:|---|---|
| [Vico Compose Material 3](https://github.com/patrykandpatrick/vico) | 3.4.0 | Apache-2.0 | [LICENSE](https://github.com/patrykandpatrick/vico/blob/v3.4.0/LICENSE) |
| [AndroidX Navigation Compose](https://github.com/androidx/androidx) | 2.9.6 | Apache-2.0 | [AndroidX LICENSE](https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt) |
| [Jetpack Glance AppWidget](https://github.com/androidx/androidx) | 1.1.1 | Apache-2.0 | [AndroidX LICENSE](https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt) |
| [Jetpack Compose, Material 3, Activity and Core](https://github.com/androidx/androidx) | Compose BOM 2026.12.00; versions resolved by BOM | Apache-2.0 | [AndroidX LICENSE](https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt) |
| [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | 1.11.0 | Apache-2.0 | [LICENSE.txt](https://github.com/Kotlin/kotlinx.coroutines/blob/master/LICENSE.txt) |
| [usb-serial-for-android](https://github.com/mik3y/usb-serial-for-android) | 3.12.0 | MIT | [LICENSE.txt](https://github.com/mik3y/usb-serial-for-android/blob/master/LICENSE.txt) |

Vico's published Android artifact is 'com.patrykandpatrick.vico:compose-m3'. Its upstream project is licensed under Apache-2.0; this dependency does not introduce GPL-licensed source into the application.

**Release check still required:** this table records the direct dependencies whose upstream project licenses were reviewed. Before publishing an APK to RuStore, generate and inspect the complete resolved runtime dependency/license report (including transitive artifacts), retain the required license texts/NOTICE files, and verify that no unreviewed dependency or packaged data is included. This document is not a substitute for that final artifact-level audit.


## RuStore Pay SDK

| Dependency | Version | Distribution / licensing note |
|---|---:|---|
| RuStore Pay SDK (ru.rustore.sdk:pay) | 11.1.0 (BOM 2026.08.01) | Vendor-provided binary SDK resolved from the official RuStore Maven repository. No SDK source code is copied into TORQMAX. This SDK is not represented as an open-source component; review and retain the current RuStore SDK license/terms and required notices before commercial distribution. |

The repository is configured as https://artifactory-external.vkpartner.ru/artifactory/maven. The optional console_app_id is read from the ignored local.properties file or RUSTORE_CONSOLE_APP_ID environment variable and is not committed. Product and subscription identifiers must be configured separately. The billing contract reports an unavailable state until a concrete SDK-backed adapter is configured; it must never grant Pro access based only on local configuration.


The app also forwards the payment-return deep link to RuStore Pay's intent interactor. The SDK auto-initialization metadata uses the local console app id and the app-specific return scheme. The SDK adapter grants Pro only for a final CONFIRMED one-time purchase or an unexpired ACTIVE subscription; all intermediate, paused, unknown, and unavailable states fail closed.
