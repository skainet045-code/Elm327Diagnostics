# Competitive capability targets

This document uses public product documentation as a capability reference, not as a claim that this app already supports those features.

## Reference products

- **FCAR F7S-G:** full-system scans, live data and graphing, DTCs, actuation tests, recording/playback, reports, and vehicle-dependent service functions such as DPF, injector and reset procedures. Coverage spans passenger, commercial, and heavy-duty vehicles with dedicated VCI and adapter harnesses. Sources: [FCAR product flyer](https://www.fcarusa.com/sites/default/files/TechSupport/flyers/F7SGMasterTabPro.pdf), [FCAR distributor specification](https://fcar.pro/3-fcar-f7s-g.html).
- **Scanmatik 2 / 2-PRO:** communication interface standards include J2534 and RP1210C; supported physical buses and pin switching differ by model. The adapter exposes CAN, K-line, J1850, J1939/J1708 and other interfaces as documented for each revision. This is a hardware/protocol platform, not a universal Android app API. Sources: [Scanmatik adapter comparison](https://scanmatik.ru/support/compare-scanmatik-with-other-j2534-rp1210-adapters/), [J2534/RP1210 guide](https://www.scanmatik.ru/downloads/SM2_J2534_RP1210_Guide.pdf).
- **OpenDiagPro:** Windows professional diagnostics for Russian and foreign injection vehicles; supports K-line, ELM327 and J2534 adapters, with separate vehicle/module coverage and activation requirements. The official change log demonstrates module-specific ECU/ABS/TCM procedures and actuator tests. Sources: [OpenDiagPro platform page](https://opendiag.pro/windows), [official project updates](https://opendiag.pro/).

## Capability ladder for Elm327Diagnostics

| Area | Target capability | Hardware/protocol prerequisite |
|---|---|---|
| Generic OBD-II | Supported PID discovery, broad live sensor catalog, DTC 03/07/0A, freeze frame, readiness, Mode 06, VIN, reports | Quality ELM327-compatible adapter and ECU support |
| Workshop workflow | Vehicle garage, full scan session, before/after comparison, charts, recording, CSV/PDF, fault knowledge base | Android device; data sources and persistence |
| Russian vehicle coverage | Engine, ABS, airbags, transmission, body and steering modules; live data, DTCs, actuator tests | Per-ECU protocol definitions, verified vehicle profiles, suitable K-line/CAN adapter |
| Professional service | EPB, SAS, throttle/idle adaptation, injector coding, DPF/SCR, ABS bleed, battery registration | Exact ECU support, bidirectional commands, adapter electrical capability, safe test plans |
| Commercial/heavy duty | J1939/J1708, multi-CAN, 24 V, truck/machinery ECU scan | Suitable RP1210/J2534-capable VCI and correct harnesses; ELM327 alone is insufficient |
| Programming/coding | ECU coding, calibration and reflash workflows | Licensed OEM data, secure access, supported programming voltage/bus, recovery strategy and hardware validation |

## Engineering rules

1. Never show a service action unless a verified vehicle/ECU/adapter capability profile enables it.
2. Keep read-only diagnostics separate from commands that change vehicle state.
3. Require explicit user confirmation and preconditions for actuator tests, adaptations, resets and coding.
4. Every vehicle-specific PID, DTC description and procedure needs a source, version, tested ECU identifiers and confidence/coverage metadata.
5. Do not copy proprietary protocol databases, protected software, or vendor calibration files. Use documented standards, licensed data, and independently verified definitions.
6. Build a transport/VCI abstraction before adding J2534, RP1210, CAN-FD, DoIP or heavy-duty protocols. Android support depends on each adapter vendor's documented SDK/API; Windows J2534 DLLs are not directly loadable as Android libraries.
7. Do not advertise a feature as supported because a command can be sent. Support means the correct ECU responds, parsing is validated, and safe behavior is verified on hardware.

## Delivery sequence

1. Expand standardized Mode 01 sensor coverage and tests.
2. Add Mode 06 monitor/test result support and readiness monitor decoding.
3. Persist sessions locally; add CSV and PDF exports.
4. Add vehicle profiles and an ECU scan architecture.
5. Integrate documented third-party adapter APIs, starting with a read-only capability probe.
6. Add verified Russian vehicle/ECU profiles and bidirectional functions only after test fixtures and physical validation.


## MotorData OBD workflow parity backlog

Public MotorData OBD materials describe the following product areas. This is the target checklist for our own implementation; it is not a statement that generic ELM327 hardware can access every function on every vehicle.

| Product area | Target in Elm327Diagnostics | Current status / dependency |
|---|---|---|
| Vehicle profile and quick reconnect | Garage-first home, selected vehicle, adapter status, one-tap reconnect | Garage exists; reconnect and polished profile flow need completion |
| ECU diagnostics | Scan all supported control units, per-ECU DTC and live-data screens | Generic OBD-II powertrain discovery exists; enhanced ECU discovery needs vehicle-specific protocols |
| Fault decoding | Searchable P0/P1/P2/P3/U/B/C code library, severity, causes, checks, repair notes and sources | Basic generic DTC catalog exists; expand coverage and add citations/confidence |
| Dashboard | Preset layouts, customizable tiles, gauges, bars, charts, font/units and favorites | One live chart and sensor list exist; dashboard editor and presets are future work |
| Live parameters | Search/filter, groups, favorites, multi-parameter graph, min/max/average and update-rate visibility | Standardized PID catalog exists; richer presentation and performance controls remain |
| Logging | Multi-PID recording, pause/resume, timestamps, playback, compare runs, export/share | Local session history, playback selection, CSV/PDF exist; multi-chart analysis and comparison remain |
| Freeze frame | Show DTC context and captured sensor values | Mode 02 support exists where ECU provides it |
| Readiness and tests | Readiness state, Mode 06 results and test interpretation | Generic readiness and Mode 06 support exist; broaden tested ECU coverage |
| Fuel economy | Instant/average fuel use, trip distance, fuel cost and history | Future; requires reliable fuel-rate or MAF/fuel-trim calculation, fuel type and user-entered price |
| Driver handbook | Dashboard warning-light encyclopedia, system explainers, maintenance and safe next steps | Future; requires reviewed, sourced multilingual content |
| HUD | Mirrored, high-contrast live values for windshield projection | Future; only while stationary or with explicit safe-use guidance |
| Units and preferences | Metric, US customary and Imperial; per-sensor unit conversion | Future; conversions must be dimensionally correct and applied consistently |
| Adapter tools | Adapter identification, voltage, protocol, response latency, connection diagnostics and logs | Basic self-test and terminal exist; richer compatibility scoring remains |
| Brand extensions | Vehicle-specific ECU lists, enhanced PIDs, DTCs and service functions | Future; requires documented/licensed definitions, exact vehicle profiles and physical tests |
| Service functions | Actuation, adaptations, resets and maintenance routines | Future; only with verified bidirectional ECU support, safety interlocks and test procedures |

### Navigation target

Use a predictable MotorData-like information architecture, but with a more modern bottom bar and a persistent connection/vehicle header:

1. **Garage / Home** — selected vehicle, connection, last scan, quick actions and health summary.
2. **Diagnostics** — ECU/system scan, faults, freeze frame, readiness and Mode 06.
3. **Dashboard** — live parameters, favorites, configurable tiles, graphs and HUD.
4. **Logs / Reports** — saved sessions, playback, comparison, CSV/PDF and share.
5. **Guide / Tools** — warning-light handbook, DTC knowledge base, adapter test, ELM terminal and settings.

Keep language and units in a dedicated Settings screen rather than crowding the dashboard. On compact phones, use short labels plus icons; preserve text labels for accessibility. Every screen must have its own scroll container, stable top-level title, consistent spacing and clear empty/loading/error states. Do not nest independent vertical scroll regions or let terminal updates steal scroll position.

### Release acceptance for parity features

- Feature is implemented end-to-end, not merely represented by a menu item.
- Real ECU/adapter response drives the UI; unsupported data is explicitly unavailable.
- Protocol/parser unit tests and UI/state tests pass.
- Vehicle, ECU, adapter firmware and protocol coverage are recorded for hardware-validated functions.
- Dangerous operations are read-only by default and require a parked-vehicle warning, precondition checks and a second confirmation.
- RU/EN/DE translations cover all user-visible strings, including errors, dialogs, reports and accessibility descriptions.
- User can export and delete local diagnostic data; privacy and retention are explicit.
