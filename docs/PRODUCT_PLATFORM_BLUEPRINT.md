# Product platform blueprint

## Product direction

Build one polished, paid-first diagnostic workspace around the adapters the app can genuinely support. Borrow proven workflows from the strongest products in the category, but do not copy proprietary databases, branding, protected procedures, or claim capabilities that the connected vehicle and VCI have not demonstrated.

The product should feel like a modern workshop instrument: quick to connect, clear about what the ECU actually supports, useful to both an owner and a technician, and capable of producing a trustworthy diagnostic record.

## Competitive patterns worth adopting

| Reference | Strong product pattern | What we should implement |
|---|---|---|
| Car Scanner ELM OBD2 | Broad generic OBD-II workflow, vehicle profiles, live dashboards, readiness, charts | Fast generic OBD-II onboarding, verified PID catalog, profiles, dashboard presets and live graphing |
| Torque Pro | Highly customizable gauges, logging, extensibility | User-configurable tiles, multi-signal logging, playback and a documented extension interface |
| MotorData | Vehicle-oriented diagnostic workflow and repair information | Garage-first navigation, system/ECU tree, guided fault workflow and sourced technical help |
| BlueDriver | Plain-language DTC explanations and repair reports | Evidence-based fault explanations, freeze-frame context, technician-ready reports |
| OBDLink | Adapter diagnostics and reliable connection handling | Adapter identity, protocol/latency/voltage diagnostics where measurable, clear compatibility matrix |
| OBDeleven / Carista / Carly | Brand-specific modules, service functions and coding on supported ecosystems | A capability-gated brand extension layer, only with licensed/documented data and validated hardware |
| OBD Auto Doctor / OBD Fusion | Session history, charts, export and cross-device workflows | Reproducible scan sessions, comparison, CSV/PDF and later desktop report viewer |

These are product-design references, not proof that generic ELM327 hardware can reproduce proprietary VCI capabilities. Public overviews also emphasize that ABS/SRS/TCM access, coding and service routines depend on the exact vehicle, adapter and supported protocol: [2026 Android app comparison](https://www.itechguides.com/10-of-the-best-automotive-diagnostic-apps-for-android/), [2026 ELM327 comparison](https://reverseengineer.net/best-elm327-app-android/).

## Information architecture

The five primary destinations should remain stable:

1. **Garage** — active vehicle, connection state, recent scans, quick scan and vehicle profiles.
2. **Diagnostics** — system discovery, DTCs, freeze frame, readiness, Mode 06 and scan results.
3. **Dashboard** — live gauges, favorites, groups, presets, multi-parameter charts and safe HUD.
4. **Logs & Reports** — recording, playback, run comparison, annotations, CSV/PDF and share.
5. **Guide & Tools** — DTC encyclopedia, warning lights, adapter health, ELM terminal, settings and support.

Global header: active vehicle + adapter connection state. Global utilities: language, units, theme, privacy/export and help. Each screen needs loading, empty, unsupported, partial-response and error states.

## Functional platform map

### Connection and vehicle identity
- Bluetooth Classic, BLE, Wi-Fi and supported USB serial devices.
- Adapter capability profile, connection retry/backoff, protocol negotiation and response timing.
- Garage with multiple vehicles, VIN/ECU identity, engine/fuel/transmission metadata and per-vehicle settings.
- Compatibility matrix by Android version, adapter chipset/firmware, transport and vehicle.

### Diagnostic engine
- Standard OBD-II modes with explicit support detection and protocol/parser test fixtures.
- ECU/system discovery with separate address, protocol and module capability records.
- DTC lifecycle: read, classify, explain, freeze-frame context, clear only after explicit confirmation, rescan and verify.
- Readiness and Mode 06 test interpretation with raw values retained.
- Source/version/confidence metadata for every vehicle-specific PID, DTC definition and procedure.
- Safe, read-only default. Actuation, adaptations, resets and coding require exact ECU support, preconditions, confirmation and hardware validation.

### Dashboard and data analysis
- Presets: Daily, Diagnostics, Performance and Workshop.
- Custom tile size/type/order; favorites and groups; search; metric/imperial conversion.
- Numeric, dial, bar and trend tiles with min/max/average and sample freshness.
- Multiple charts with independent axes for different units, time range and selected signals.
- Recording/playback, event markers, annotations and compare-two-runs.
- HUD only as a stationary setup/secondary display with prominent safe-use guidance.
- No simulated readings in operational screens. Unsupported values remain unavailable.

### Reports and ownership workflow
- Scan summary with vehicle/ECU identity, adapter/protocol, timestamps, DTC status and readiness.
- Before/after comparison, freeze-frame snapshots, live-data samples and clear limitations.
- PDF/CSV export, local sharing, deletion and retention controls.
- Maintenance reminders and handbook content only when source-reviewed and localized.

### Guide, service and extension ecosystem
- Offline-first DTC and warning-light knowledge base with citations and revision dates.
- Brand/engine/ECU packs installed as versioned data packages; compatibility and provenance visible.
- Plugin contract for third-party PID packs and report templates; no arbitrary executable code from untrusted packs.
- Service function catalog is hidden unless the vehicle/ECU/adapter combination is verified.
- OEM security gateway, coding, programming and flashing are separate future projects requiring authorized access and recovery tooling.

## Platform strategy

### Android — primary product
Deliver the full supported ELM327 workflow first: garage, diagnostics, configurable dashboard, session analysis, reports, guide and adapter tools. Support Android 8+ only where permissions and transport APIs are tested. Tablet layouts should use adaptive panes, not simply stretched phone screens.

### Windows — workshop companion (later)
Start as a report/session viewer and offline knowledge-base manager. A future Windows VCI layer may use documented J2534/RP1210 vendor APIs. Do not assume Android transport classes or Windows J2534 DLLs are interchangeable.

### iOS / macOS — later feasibility gate
Requires a separate transport implementation and accessory compatibility testing. Bluetooth Classic SPP is not generally equivalent across Android and Apple devices; BLE and Wi-Fi adapters need explicit compatibility testing. Do not promise parity until validated.

### Cloud and account services — optional, privacy-led
Core scanning, DTC lookup, recording and reports should work offline. Cloud sync, licensed vehicle packs, account backup and support diagnostics can be added later with explicit consent, encryption, export and deletion controls. Do not upload VIN or driving data by default.

## Delivery plan and release gates

### Phase A — product foundation
- Consistent design system, navigation, localization and accessibility.
- Garage-first onboarding, adapter wizard and compatibility guide.
- Dashboard favorites and configurable tiles.
- DTC library and report structure.

### Phase B — professional data workflow
- Multi-signal charts with independent units/axes.
- Recording playback, bookmarks and two-session comparison.
- Full scan report, richer Mode 06 and readiness interpretation.
- Offline handbook and warning-light guide.

### Phase C — verified vehicle coverage
- Define ECU capability packs and provenance schema.
- Build repeatable hardware test bench and vehicle matrix.
- Add enhanced modules only from documented/licensed protocols and confirmed adapter capabilities.
- Validate service functions on each supported ECU/vehicle before enabling UI.

### Phase D — additional platforms
- Windows report/session companion.
- Vendor VCI integrations where SDKs and licensing permit.
- iOS/macOS feasibility after BLE/Wi-Fi adapter test matrix.
- Optional account/cloud sync after privacy and security review.

## Non-negotiable quality gates

- Every displayed live value is tied to a real ECU response, PID, unit, timestamp and support status.
- Parser tests cover valid, malformed, truncated, negative and timeout responses.
- No clearing, actuation, adaptation or coding without confirmation and precondition checks.
- Every advertised vehicle-specific capability lists tested vehicle year/engine, ECU identifiers, adapter and firmware.
- RU/EN/DE translations cover all visible UI, errors, dialogs, accessibility labels and exports.
- UI tests cover onboarding, no adapter, unsupported ECU, partial scan, lost connection and empty history.
- Performance tests cover polling load, dropped packets, app backgrounding, reconnect and long sessions.
- Release candidates are tested on physical Android devices and representative adapters/vehicles.
- Store listing describes verified functionality and adapter requirements; no dealer-level/full-system claims without evidence.
