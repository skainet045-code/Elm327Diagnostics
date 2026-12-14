# АВТОСКАН РФ Commercial Release Implementation Plan

> **For agentic workers:** execute task-by-task; every task ends with focused tests and a verification record.

**Goal:** consolidate the domestic diagnostic foundation into one main-based PR and bring the Russian-first Android product closer to a safe RuStore release.

**Architecture:** use PR #92 as the source for domestic catalog, M74 protocol isolation, Compose navigation and offline diagnostics; selectively take the graphite/champagne theme entry point from PR #93. Build a single commit tree from current main so the unified PR has a clean ancestry. Keep transport parsing, vehicle metadata, DTC lookup and UI presentation separate.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3, Android Gradle Plugin, Gradle, GitHub Actions.

**Spec:** docs/superpowers/specs/2026-12-14-autoscan-rf-commercial-release.md

## Global Constraints
- Product scope is VAZ/Lada, GAZ and UAZ.
- Preserve applicationId, existing adapter transport implementations and safe diagnostic semantics.
- Never fabricate OEM addresses, scaling, DTC descriptions or actuator procedures.
- Remove planned PID placeholders from published catalog data; keep only implemented decoders.
- M74 supplied response is 60 bytes; retain actual 0.8% throttle sample rather than coercing it to 0%.
- Run ./gradlew :app:assembleDebug :app:testDebugUnitTest and lintDebug in CI before reporting completion.

## Review Focus
- Malformed and concatenated ELM BUS INIT responses must not contaminate KWP hex parsing.
- Active M74 session must not be interleaved by standard OBD polling.
- Unsupported or stale sensor values must never be shown as live measurements.
- Foreign vehicle profiles and raw UDS/ISO-TP/J1939 labs must not remain discoverable in product UI.
- R8/minified release must still load JSON assets and preserve the applicationId.

---

### Task 1: Main-based consolidation
**Files:** all selected PR #92 changes, selected PR #93 theme entry files, this plan and spec.
- [ ] Create a release branch directly from main and apply selected source blobs as one clean tree commit.
- [ ] Confirm PR diff is relative to main and no unrelated 203-commit feature history is inherited.

### Task 2: Product identity and scope
**Files:** AGENTS.md, README.md, strings.xml, MainActivity.kt, ElmScreen.kt, RussianVehicleCatalog.kt, rus_vehicles_catalog.json, ecu_profiles.json.
- [ ] Set product subtitle to Диагностика ВАЗ / ГАЗ / УАЗ and update foreground-service/PDF/CSV branding.
- [ ] Restrict user-facing makes and ECU metadata to VAZ/Lada, GAZ and UAZ.
- [ ] Keep five main destinations and remove raw UDS laboratory entry points; retain internal CAN/UDS/ISO-TP plumbing.
- [ ] Test domestic catalog contents and navigation destinations.

### Task 3: PID and DTC data integrity
**Files:** library/obd2/pid-catalog.json, scripts/generate_pid_asset.py, app/src/main/assets/pids.json, app/src/main/assets/protocol-pids.json, rus_dtc_database.json and catalog tests.
- [ ] Remove planned/not-implemented PID entries from the canonical catalog and generated runtime assets.
- [ ] Verify runtime assets are reproducible and only implemented definitions are published.
- [ ] Preserve the curated DTC entries and explicitly document the verified coverage gap; do not invent OEM-specific P1/B1 definitions.

### Task 4: M74 / ELM protocol correctness
**Files:** ElmProtocol.kt, ElmProtocolTest.kt, M74TelemetryDecoder.kt and tests, MainViewModel.kt.
- [ ] Fix the BUS INIT: ... prefix normalization regression with a failing unit test first.
- [ ] Verify BUSINIT:OK5081, BUS INIT: OK 50 81, BUS INIT: ... 50 81 and BUS INIT: ERROR cases.
- [ ] Preserve P3 delay and exclusive M74 session ownership; verify exact 60-byte M74 vector and raw byte table.

### Task 5: Live UI, safety and export
**Files:** LiveDataScreen.kt, ToolsScreen.kt, HomeScreen.kt, LogScreen.kt, ElmScreen.kt, MainActivity.kt, ErrorsScreen.kt.
- [ ] Keep real M74 readings visible independent of standard OBD supported-PID bitmap; remove raw UDS laboratory UI and planned placeholders.
- [ ] Keep error auto-read, copy/share log, PDF/CSV export and reconnect paths wired.
- [ ] Apply consistent graphite/champagne palette, 16dp primary cards and visual threshold warnings.

### Task 6: Verification and release report
**Files:** unit/instrumentation tests and CI workflow if needed.
- [ ] Run assembleDebug, testDebugUnitTest, lintDebug, release minification and emulator navigation on the final SHA.
- [ ] Review CodeQL and dependency review results.
- [ ] Record physical-vehicle validation as outstanding unless actual vehicle/adapter evidence is supplied.
- [ ] Prepare one unified PR and inventory superseded open PRs; do not merge without owner approval.