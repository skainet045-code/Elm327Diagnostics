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

### ATDPN protocol-number interpretation

The classifier follows the ELM327 protocol-number table rather than treating every CAN selection as generic OBD-II:

| ATDPN number | Link protocol | Capability conclusion |
|---|---|---|
| `1–2` | SAE J1850 PWM/VPW | Generic OBD-II over J1850 |
| `3` | ISO 9141-2 | Generic OBD-II over K-Line |
| `4–5` | ISO 14230-4 KWP2000 | Generic OBD-II over K-Line |
| `6–9` | ISO 15765-4 CAN (11/29-bit, 500/250 kbit/s) | Generic OBD-II over CAN; UDS is not inferred |
| `A` | SAE J1939, 29-bit CAN, nominally 250 kbit/s | Heavy-duty J1939 only; not generic OBD-II |
| `B–C` | User-defined CAN profiles | No OBD-II, UDS or OEM service capability is inferred |

An `A` prefix on the returned number means automatic protocol selection (for example, `A6` means protocol 6); the protocol number `A` itself identifies SAE J1939. User-defined protocol settings may be changed in the adapter, so their nominal bus configuration is not treated as a verified capability.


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

### PID 01 readiness monitor interpretation

The Mode 01 PID 01 response reports MIL/DTC count plus monitor availability and completion bits. The app lists only monitors the ECU marks as supported, decodes the three continuous-monitor support/completion pairs separately from the ignition-dependent non-continuous monitors, and preserves raw bytes B–D for traceability. A completion bit indicates that the monitor has run since the relevant reset; it is not itself a pass/fail result. Unsupported monitors are omitted from the readiness count. This standardized generic status does not establish a vehicle inspection result or replace manufacturer-specific diagnostics.

## 4. Standardized Mode 01 PID coverage

The bundled `app/src/main/assets/pids.json` contains 89 display definitions. It includes core engine parameters, fuel trims, pressures, temperatures, throttle/pedal position, fuel use, oxygen sensors, catalyst temperatures, EGR/EVAP values and emissions-related counters.

Recently added groups:

| PID range | Added measurement | Decoder |
|---|---|---|
| `14–1B` | Narrowband oxygen sensor signal voltage | `A / 200` V |
| `24–2B` | Wideband oxygen sensor equivalence ratio | `(A×256+B) / 32768` |
| `34–3B` | Wideband oxygen sensor equivalence ratio (current-type record) | `(A×256+B) / 32768` |
| `3D–3F` | Additional catalyst temperatures | `(A×256+B) / 10 − 40` °C |
| `55–58` | Secondary oxygen sensor fuel trims | `(A−128)×100/128` % |
| `66` | MAF sensor A | Support bit `A.0` must be set; `(B×256+C) / 32` g/s |
| `67` | Coolant sensor 1 | Support bit `A.0` must be set; `B − 40` °C |
| `68` | Intake air sensor 1 | Support bit `A.0` must be set; `B − 40` °C |
| `78–79` | Exhaust gas temperature sensor 1 | Support bit `A.0` must be set; `(B×256+C) / 10 − 40` °C |
| `7C` | DPF bank 1 inlet temperature | Support bit `A.0` must be set; `(B×256+C) / 10 − 40` °C |


For the extended sensor PIDs above, byte A is a support bitmap, not part of the measurement. The decoder refuses to publish sensor 1 data unless bit 0 is set; this avoids displaying stale or undefined bytes for a channel the ECU says it does not support. Other channels remain intentionally unexposed until they have dedicated models and tests.

For PIDs `24–2B` and `34–3B`, the standardized record contains four bytes. The current live value exposes the A/B equivalence ratio only; the C/D voltage/current field is deliberately not mislabelled or inferred. Narrowband PIDs `14–1B` expose voltage only; the separate B-byte trim is not presented as if it were the voltage.

The ECU's supported-PID bitmap remains authoritative. A catalog entry means the app knows how to decode a standardized PID; it does not mean a particular car reports it.

### Per-responder Mode 01 parsing boundary

When ELM headers are enabled, `parseEcuMode01Readings(response, pid)` can decode a supported Mode 01 PID independently for each 11-bit or 29-bit CAN responder. It validates the CAN data-length byte against the formula's exact required payload size and returns each reading together with its responder address. Headerless responses are intentionally rejected by this API because responder identity cannot be reconstructed after headers are removed.

This parser capability is not yet wired into continuous live polling. The current polling path uses functional requests with headers disabled; it must not label a headerless value as belonging to a particular ECU. Address-specific polling requires a separately validated, atomic header/filter selection and restoration strategy. Until that work and physical multi-ECU tests exist, the responder parser is a tested building block, not a claim of per-module live telemetry.


The decoder's 36 supported formulas and their minimum payload lengths are defined once in `ObdPidFormula`; both decoding and catalog validation consume this registry. Unit tests exercise every supported formula and reject truncated payloads for each required length. An Android instrumentation test loads the bundled asset itself and verifies all 89 entries, unique PID identifiers, required display metadata and validator acceptance. CI can verify these deterministic software contracts, but it cannot establish vehicle-specific ECU support or physical adapter compatibility.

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

### Mode 04 effects and verification boundary

SAE J1979 defines Mode 04 as a reset of emission-related diagnostic information. For legacy links this includes oxygen-sensor test data (Mode 05), while CAN implementations use Mode 06 for the corresponding monitor-test functionality. The affected information also includes Mode 03/07 DTCs, freeze-frame data, readiness/monitor status and resettable counters such as PIDs 21, 30, 31, 4D and 4E. Permanent Mode 0A DTCs are not cleared by generic Mode 04.

After a positive Mode 04 response, the app invalidates its local Mode 03/07 DTC, freeze-frame, readiness, Mode 05/06 test-result and affected counter caches. This is cache invalidation, not proof that every ECU in the vehicle has completed the operation.

**Known multi-ECU limitation:** Mode 04 is a functional request to emission-related ECUs. The current parser returns a Boolean acknowledgement, and `TroubleCode` does not retain the responder address. The DTC parser separates CAN responders while reassembling frames, but later flattens their DTCs into one list. Consequently, a positive `44` response confirms at least one responder; the current data model cannot prove that every ECU represented in the scan acknowledged the reset. Do not describe this as verified all-ECU clearance. The proper follow-up is to preserve ECU addresses on DTC records and model Mode 04 outcomes per responder before adding stronger success claims.

## 6. Reference sources and reuse policy

The following public sources were consulted for feature discovery and cross-checking. They are references, not source-code dependencies:

- [SAE J1979 / ISO 15031-5 PID public index](https://www.dashlogic.com/docs/technical/obdii_pids)
- [SAE J1979_202505 — current reaffirmed diagnostic test-mode standard](https://saemobilus.sae.org/standards/j1979_202505-e-e-diagnostic-test-modes)
- [OBD-II PID details and formulas](https://obd2pid.com/)
- [OpenOBD](https://github.com/Foadsf/OpenOBD) — GPL-3.0; architecture and feature reference only, no code copied.
- [AndrOBD](https://github.com/fr3ts0n/AndrOBD) — GPL-3.0; feature and workflow reference only, no code copied.
- [kotlin-obd-api](https://github.com/eltonvs/kotlin-obd-api) — Apache-2.0; API/command coverage reference only; not added as a dependency because the app already has a serialized protocol and parser stack.
- [AndroidOBD](https://github.com/barnhill/AndroidOBD) — MIT; historical library reference only; not added as a dependency.

Do not copy GPL-licensed source into this MIT-licensed app. Before adding any library, verify its current license, maintenance, Android compatibility, transitive dependencies and whether it duplicates existing functionality. Do not import scraped vehicle/ECU databases or proprietary calibration files.

## 7. Next engineering priorities

1. Completed: add fixtures for all 36 supported formulas, reject truncated payloads, and validate the bundled 89-entry PID asset in CI.
2. Add a structured Mode 01 PID metadata model (byte count, formula provenance, minimum/maximum, optional/unsupported state) without changing known formulas.
3. Partially completed: add a tested header-aware per-responder Mode 01 parser; live address-specific polling remains gated on atomic header/filter selection, restoration and physical multi-ECU validation.
4. Add adapter compatibility profiles only for measured/documented BLE UART services and USB serial chipsets.
5. Expand generic DTC descriptions with source attribution and confidence, keeping OEM codes clearly separated.
6. Add vehicle-specific modules only with legally usable protocol definitions, exact ECU identity, deterministic fixtures and physical hardware validation.


## 8. Standards research baseline (public references)

The protocol roadmap is based on publicly available scope descriptions. Full normative standards may be copyrighted and are not reproduced in this repository.

| Area | Public reference | Engineering implication |
|---|---|---|
| Legislated emissions OBD | [SAE J1979_202505](https://saemobilus.sae.org/standards/j1979_202505-e-e-diagnostic-test-modes) | Generic emissions-related diagnostic test modes and PID metadata; support still depends on vehicle/market. |
| UDS application services | [ISO 14229-1:2026](https://www.iso.org/standard/87962.html) | Application services can read identifiers/data and DTCs and can also control actuators/run routines. Implement read-only services first; state-changing operations require exact profile gates. |
| CAN diagnostic transport | [ISO 15765-2:2024](https://www.iso.org/standard/84211.html) | A CAN link alone is not enough: ISO-TP segmentation, flow control, addressing and timeouts are separate implementation work. |
| DoIP | [ISO 13400-2:2025](https://www.iso.org/standard/13400-2) | Requires IP discovery, vehicle announcement/status, routing activation, TCP/UDP handling and gateway routing; it is not an ELM327 AT-command extension. |
| Heavy-duty diagnostics | [SAE J1939/73_202208](https://saemobilus.sae.org/standards/j193973_202208-application-layer-diagnostics) | DM messages include active DTCs, lamp status, diagnostic readiness and parameter data; J1939 transport and a suitable interface are required. |
| Pass-thru interfaces | [SAE J2534_201907](https://saemobilus.sae.org/standards/j2534_201907-recommended-practice-pass-thru-vehicle-programming) | A standardized VCI API does not provide OEM programming logic or authorize arbitrary ECU programming. |

### Implementation order and evidence gates

1. Harden generic OBD-II: validate all bundled PID formulas, lengths, ranges, support bitmaps and multi-ECU responder handling.
2. Complete CAN ISO-TP as a separately tested transport, including single-frame, first-frame, consecutive-frame, flow-control, timeout and abort cases.
3. Layer UDS read-only discovery and identification over validated ISO-TP addressing. Do not infer a UDS ECU from the OBD CAN protocol number alone.
4. Add DoIP as a separate IP transport and implement discovery/routing lifecycle before exposing any diagnostic services.
5. Complete J1939 transport (addressing, request PGN, BAM and connection-mode multi-packet transport) before connecting the DM1 decoder to live adapter traffic.
6. Add OEM profiles only with exact ECU identity, source provenance, deterministic request/response fixtures and physical validation.
7. Add write services, actuator tests, coding and programming only after per-vehicle safety conditions, authorization, rollback and user confirmation have been reviewed.

### Public implementation references and license constraints

- [AndrOBD](https://github.com/fr3ts0n/AndrOBD) is GPL-3.0. It is useful for feature/workflow comparison, but GPL source is not copied into this MIT-licensed project.
- [python-OBD](https://github.com/brendan-w/python-OBD) is GPL-2.0. It is useful for generic OBD command coverage research, but its source is not copied or added as a dependency.
- [MechanicDB public samples](https://github.com/MechanicDB/MechanicDB-public) include ODbL-licensed data and require attribution/share-alike; the publisher notes separate commercial licensing for full datasets. No MechanicDB records are bundled.
- The J1939 FMI descriptions in `J1939FmiCatalog` are concise generic descriptions independently authored from public references; they are not an OEM SPN fault database.
