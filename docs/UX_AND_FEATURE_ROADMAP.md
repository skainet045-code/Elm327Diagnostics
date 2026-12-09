# Product UX and capability roadmap

## Product direction

Elm327Diagnostics should feel like a premium workshop instrument: calm, precise, fast to read in a vehicle, and visually distinctive without decorative clutter. The interface must never imply a sensor value, fault diagnosis, or compatibility result that the ECU/adapter has not actually supplied.

## Visual language: NIGHTSHIFT

- Deep graphite surfaces with restrained electric-cyan instrumentation accents and warm amber warnings.
- Large, legible live values; compact labels; consistent units and explicit unavailable states.
- A clear connection banner showing transport, adapter identity, protocol state, and last response time.
- Dashboard-first information hierarchy: vehicle/connection status, critical live gauges, DTC summary, then advanced tools.
- Sensor cards should support a compact grid and a detailed trend view; color must not be the only way to communicate warnings.
- Respect system font scaling, contrast, touch target sizes, reduced motion, and light/dark system settings.
- Avoid fake 3D gauges, simulated values, noisy gradients, and animation that competes with driving safety.

## Navigation and primary areas

1. **Garage** — saved vehicles, VIN/manual vehicle profile, last scan, and vehicle-specific capability notes.
2. **Connect** — Wi-Fi TCP, Bluetooth Classic SPP, BLE profile-aware scanning, and USB serial. Show why a device is or is not compatible before attempting connection.
3. **Live data** — supported PID discovery, favorites, configurable dashboard layouts, min/max, recording, and synchronized charts.
4. **Faults** — stored, pending, permanent DTCs; freeze-frame context where available; readiness monitors; clear-code action behind an explicit confirmation and safety explanation.
5. **Tests** — supported Mode 06 results and Mode 08 where the vehicle supports it; never label unsupported data as a failed test.
6. **Reports** — timestamped scan sessions, ECU/adapter metadata, DTCs, readiness, selected live data, PDF export, and share sheet.
7. **Tools** — ELM terminal, adapter diagnostics, connection log, PID catalog manager, and support bundle export.
8. **Settings** — language, units, privacy, data retention, theme, and diagnostics/support.

## Reliability work (highest priority)

- Fix dashboard scroll ownership: appending terminal log lines must never move the entire screen away from the user's current section.
- Separate Classic SPP pairing/device selection from BLE scanning. Classic adapters generally need Android pairing first; BLE discovery is a different workflow.
- Make BLE scanning bounded, cancellable, permission-aware, and explicit about supported GATT service/characteristic profiles. A device being visible over BLE does not mean it is an ELM327-compatible adapter.
- Add connection timeouts, cancellation, cleanup, reconnect policy, and actionable error categories for every transport.
- Serialize all ELM commands through one protocol queue. Never run polling and manual commands concurrently on the same serial stream.
- Validate complete OBD response frames and preserve ECU headers/multi-frame data where applicable. Unsupported, malformed, timed-out, and genuinely zero values must remain distinct.
- Add deterministic fake-transport tests for success, malformed responses, timeouts, disconnect during command, partial frames, and cancellation.
- Keep physical-adapter and vehicle compatibility claims pending until tested on named hardware/vehicles.

## Capability roadmap

### Foundation
- Connection wizard and adapter compatibility diagnostics.
- Transport-specific discovery, permissions, cancellation, and connection status.
- Supported-PID discovery and robust generic OBD-II parsing.
- Stored/pending/permanent DTCs with clear provenance and safe clear-code confirmation.
- Freeze Frame (Mode 02), readiness (Mode 01 PID 01), vehicle information (Mode 09), and Mode 06 where supported.

### Professional workflow
- Live charts, multi-PID recording, favorites, dashboard presets, and CSV export.
- Scan sessions, before/after repair comparison, PDF reports, and vehicle garage.
- DTC explanations with source attribution and cautious next-step guidance; no unsupported claims of definitive diagnosis.
- Adapter self-test, protocol identification, latency/error metrics, and exportable support bundle.
- Localization beginning with Russian and English, plus unit preferences and accessibility validation.

### Advanced coverage
- Manufacturer-specific enhanced diagnostics only through documented, legally usable protocols and verified vehicle profiles.
- Optional custom PID definitions with schema validation, provenance, and per-vehicle compatibility.
- Additional ECU modules only when the selected adapter/protocol and vehicle are known to support them.

## Implemented in the current Android build

- Wi-Fi TCP, Bluetooth Classic SPP, BLE Nordic UART Service, and USB serial transports.
- Generic OBD-II supported-PID discovery and an expanded standardized live sensor catalog.
- Stored, pending and permanent generic DTCs; VIN (Mode 09); readiness; Mode 02 freeze-frame; Mode 06 monitor test values and range checks.
- NIGHTSHIFT dashboard, selectable per-PID live/session playback graphs, recording of actual ECU samples, and local history with CSV/PDF reports.
- Local SQLite session history with start/end time, optional VIN, sample counts, interrupted-session recovery, reopen/delete, and CSV export.

- Local vehicle garage with make/model/year/engine/VIN profiles, persistent active-vehicle selection, VIN mismatch protection, and recording-to-vehicle association.
- Adapter self-check via ATI/ATDP/ATDPN/ATRV; adapter-reported voltage is clearly distinguished from ECU sensor voltage.
- Confirmed Mode 04 reset for generic stored/pending emissions DTCs; permanent DTCs are retained and readiness/freeze-frame context is cleared only after ECU acknowledgement.

These are generic capabilities. Actual readings and monitor tests depend on ECU support. Manufacturer-specific modules, bidirectional tests, coding, programming and heavy-duty protocols remain future work requiring documented interfaces and physical validation.

## Open-source dependency policy

Use maintained libraries where they remove real engineering risk; review license, maintenance activity, Android compatibility, security posture, transitive dependencies, and app size before adoption. Do not add libraries merely to increase feature count. Keep licenses and notices in the repository. Candidate areas include chart rendering, PDF generation, persistence/migrations, VIN decoding data sources, and structured logging; select a concrete dependency only after a short technical evaluation.

## Paid Russian-market release gates

- Stable application ID and reproducible signed release builds; signing keys remain outside GitHub.
- RuStore listing assets, privacy policy, support contact, tested purchase/entitlement flow if monetization uses in-app purchases, and a reviewer test path.
- Verify store-specific billing and distribution requirements before choosing the payment implementation.
- No release claim until CI passes, regression tests pass, and a documented physical test matrix covers representative adapters and vehicles.

## Definition of done for each feature

- User-visible behavior and unsupported states are documented.
- Unit tests cover protocol/parser logic; UI/state tests cover key interaction paths where feasible.
- No fabricated sensor values or compatibility claims.
- Accessibility, localization, lifecycle cleanup, and failure recovery are reviewed.
- CI is green and release notes describe limitations honestly.
