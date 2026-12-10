# ELM327 / OBD-II engineering reference

This document describes the generic diagnostic layer implemented by TORQMAX OBD and the boundaries that must remain explicit. It is an engineering checklist, not a claim that every ECU supports every service.

## 1. Adapter and transport layer

The app currently has transport implementations for:

| Transport | Implementation | Compatibility boundary |
|---|---|---|
| Bluetooth Classic | `BluetoothClassicTransport` | Paired RFCOMM/SPP serial adapters |
| Bluetooth LE | `BluetoothBleTransport` | BLE adapters exposing the configured Nordic UART Service; BLE visibility alone does not prove ELM compatibility |
| USB serial | `UsbElmTransport` | Chipsets exposed by usb-serial-for-android and Android USB permission |
| Wi-Fi TCP | `WifiElmTransport` | ELM-compatible TCP adapter at the configured address/port |

All transports feed the same `ElmTransport` → `ElmProtocol` → parser/ViewModel pipeline. ELM commands must remain serialized. Do not create a second command writer or run polling concurrently with manual commands.

## 2. ELM327 command groups

The current initialization path uses reset, echo-off, line-feed-off, spaces-off, and automatic protocol selection. Adapter self-check reads identity, protocol description/number, and adapter-reported voltage.

Useful AT command families for future adapter diagnostics:

| Family | Examples | Purpose |
|---|---|---|
| Reset / identity | `ATZ`, `ATI`, `AT@1`, `AT@2` | Reset and identify adapter/description |
| Formatting | `ATE0`, `ATL0`, `ATS0`, `ATH0` | Echo, line feeds, spaces, CAN headers |
| Protocol | `ATSP0`, `ATDP`, `ATDPN` | Automatic/explicit OBD protocol and protocol description |
| Timing | `ATST`, `ATAT` | Response timeout and adaptive timing |
| Voltage | `ATRV` | Adapter's measured supply voltage, not a substitute for ECU PID 42 |
| CAN addressing | `ATSH`, `ATCRA`, `ATCAF` | Header/filter/format configuration; requires a documented ECU addressing plan |

Do not expose arbitrary AT/CAN commands as a casual "service function". Header, filter, protocol and formatting changes can invalidate the active polling session; restore known defaults in a finally/cleanup path.

## 3. Generic OBD-II services

| Service | Positive response | Meaning | Access class |
|---|---|---|---|
| Mode 01 | `41` | Current powertrain data and supported-PID bitmaps | Read-only |
| Mode 02 | `42` | Freeze-frame data captured around a fault | Read-only |
| Mode 03 | `43` | Stored emissions-related DTCs | Read-only |
| Mode 04 | `44` | Clear/reset emissions diagnostic information | State-changing; explicit confirmation |
| Mode 05 | `45` | Legacy oxygen-sensor monitoring test results | Read-only; legacy protocol/ECU dependent |
| Mode 06 | `46` | On-board monitor test results | Read-only; scaling/monitor definitions may vary |
| Mode 07 | `47` | Pending emissions-related DTCs | Read-only |
| Mode 08 | `48` | Control of on-board systems/test components | Active/state-changing; not enabled as a generic feature |
| Mode 09 | `49` | Vehicle/ECU information such as VIN, CALID, CVN and ECU name | Read-only |
| Mode 0A | `4A` | Permanent emissions-related DTCs | Read-only |

A generic OBD-II scan is not a full-system scan. ABS, SRS, TCM, BCM, EPS, ADAS, EV battery and other modules require documented addressing/protocol support and exact ECU validation. An empty response is not proof that a module or fault does not exist.

## 4. Standardized Mode 01 PID coverage

The bundled `app/src/main/assets/pids.json` contains 80 display definitions. It includes core engine parameters, fuel trims, pressures, temperatures, throttle/pedal position, fuel use, oxygen sensors, catalyst temperatures, EGR/EVAP values and emissions-related counters.

Recently added groups:

| PID range | Added measurement | Decoder |
|---|---|---|
| `14–1B` | Narrowband oxygen sensor signal voltage | `A / 200` V |
| `24–2B` | Wideband oxygen sensor equivalence ratio | `(A×256+B) / 32768` |
| `34–3B` | Wideband oxygen sensor equivalence ratio (current-type record) | `(A×256+B) / 32768` |
| `3D–3F` | Additional catalyst temperatures | `(A×256+B) / 10 − 40` °C |
| `55–58` | Secondary oxygen sensor fuel trims | `(A−128)×100/128` % |

For PIDs `24–2B` and `34–3B`, the standardized record contains four bytes. The current live value exposes the A/B equivalence ratio only; the C/D voltage/current field is deliberately not mislabelled or inferred. Narrowband PIDs `14–1B` expose voltage only; the separate B-byte trim is not presented as if it were the voltage.

The ECU's supported-PID bitmap remains authoritative. A catalog entry means the app knows how to decode a standardized PID; it does not mean a particular car reports it.

## 5. Diagnostic and safety boundaries

- Never convert `NO DATA`, timeout, malformed data or unsupported PID into a numeric zero.
- Keep stored, pending and permanent DTCs distinct.
- Keep Mode 04 and Mode 08 separate from read-only diagnostics. Never execute them as part of automatic scanning.
- Do not claim that generic OBD-II covers ABS/SRS/TCM or OEM-specific data.
- Do not infer an engine stop from a silent ECU without an explicit freshness policy.
- Do not invent ECU CAN IDs, UDS DIDs, security keys, scaling formulas or actuator routines.
- Read-only UDS probes require a known physical request ID and validated transport/addressing. A CAN protocol selection alone does not prove UDS support.
- Keep raw ECU responses available for diagnosis while avoiding sensitive identifiers in public logs/reports unless the user explicitly exports them.
- Physical adapter/vehicle validation is still required; GitHub CI can only test deterministic software behavior.

## 6. Reference sources and reuse policy

The following public sources were consulted for feature discovery and cross-checking. They are references, not source-code dependencies:

- [SAE J1979 / ISO 15031-5 PID public index](https://www.dashlogic.com/docs/technical/obdii_pids)
- [OBD-II PID details and formulas](https://obd2pid.com/)
- [OpenOBD](https://github.com/Foadsf/OpenOBD) — GPL-3.0; architecture and feature reference only, no code copied.
- [AndrOBD](https://github.com/fr3ts0n/AndrOBD) — GPL-3.0; feature and workflow reference only, no code copied.
- [kotlin-obd-api](https://github.com/eltonvs/kotlin-obd-api) — Apache-2.0; API/command coverage reference only; not added as a dependency because the app already has a serialized protocol and parser stack.
- [AndroidOBD](https://github.com/barnhill/AndroidOBD) — MIT; historical library reference only; not added as a dependency.

Do not copy GPL-licensed source into this MIT-licensed app. Before adding any library, verify its current license, maintenance, Android compatibility, transitive dependencies and whether it duplicates existing functionality. Do not import scraped vehicle/ECU databases or proprietary calibration files.

## 7. Next engineering priorities

1. Add parser fixtures for every bundled formula and validate PID catalog metadata in CI.
2. Add a structured Mode 01 PID metadata model (byte count, formula provenance, minimum/maximum, optional/unsupported state) without changing known formulas.
3. Improve per-ECU response handling and preserve CAN responder identity throughout live polling.
4. Add adapter compatibility profiles only for measured/documented BLE UART services and USB serial chipsets.
5. Expand generic DTC descriptions with source attribution and confidence, keeping OEM codes clearly separated.
6. Add vehicle-specific modules only with legally usable protocol definitions, exact ECU identity, deterministic fixtures and physical hardware validation.
