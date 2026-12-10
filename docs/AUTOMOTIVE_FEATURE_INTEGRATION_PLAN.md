# Automotive feature integration plan

This plan compares useful public ELM327/OBD-II projects with the existing TORQMAX implementation. It distinguishes implemented features from ideas requiring real vehicle/ECU evidence.

## Existing capabilities verified in this repository

- Bluetooth Classic SPP, BLE, USB serial and Wi-Fi TCP transports.
- Serialized ELM command execution and cleanup-capable command sequences.
- Automatic OBD protocol selection, adapter identity, protocol number and adapter voltage.
- Mode 01 supported-PID discovery, multi-responder discovery, live telemetry and PID formulas.
- Mode 02 Freeze Frame; Mode 03 stored DTC; Mode 07 pending DTC; Mode 0A permanent DTC.
- Mode 04 clear acknowledgement, Mode 05 legacy oxygen tests, Mode 06 monitor test records.
- Mode 09 VIN, CALID, CVN and ECU name.
- UDS DTC / VIN / DID parsing components with conservative profile gates.
- Local vehicle profiles, session recording, CSV/PDF export and session comparison.
- DTC descriptions for a curated set of common generic powertrain codes.

## Improvements added in this integration pass

- DtcCodeClassifier validates DTC syntax and distinguishes powertrain/chassis/body/network families.
- Generic vs manufacturer-specific code-family classification without pretending to know an OEM code's meaning.
- Unknown DTC enrichment now explains when a code is manufacturer-specific or its origin is unclear, instead of implying a generic definition.
- Unit tests cover all four DTC systems, family origin and malformed input.

## Prioritized roadmap

### P0 — correctness and coverage
1. Add golden response fixtures for every parser service and all bundled PID formulas.
2. Add Mode 01 PID metadata: request service, PID, required data length, formula source, unit, valid range, and support status.
3. Add a DTC repository interface with provenance fields and deterministic offline lookup.
4. Add structured adapter capability profiles (ELM327 clone quirks, BLE UART service, USB chipset, firmware string) based only on observed identity.
5. Add ISO-TP tests for flow control, multi-frame timeouts, sequence wraparound, padding and multiple ECU responders.

### P1 — real-world diagnostic coverage
1. Validate vehicle-specific profiles against exact model year, market, engine, ECU name, hardware/software number and diagnostic address.
2. Add read-only UDS services only for validated addressing and ECU profiles.
3. Add separate profiles for heavy-duty J1939 and motorcycle OEM protocols; do not infer these from ordinary ELM327 CAN support.
4. Add live chart recording, session replay and comparison with sampling-quality indicators.
5. Add offline DTC definitions only from traceable, legally redistributable sources; keep generic and OEM namespaces separate.

### P2 — professional workflow
1. Add technician reports with VIN privacy controls, ECU inventory, DTC status, Freeze Frame and readiness.
2. Add service reminders and maintenance history linked to a vehicle profile.
3. Add a plugin boundary for optional GPS, MQTT and external loggers; keep network permissions and data export opt-in.
4. Add translations and accessibility checks for diagnostic workflows.
5. Add physical adapter / vehicle compatibility test matrix and regression results.

## Explicitly out of scope for generic ELM327

- Automatic ECU programming, flashing, immobilizer/key programming, security access or seed/key guessing.
- Arbitrary actuator tests, service routines, or Mode 08 controls without a verified exact ECU procedure.
- Treating a make/model catalog entry as proof of a module's presence or protocol.
- Automatically clearing faults or resetting readiness.
- Claiming generic OBD-II reads all vehicle modules.

## Release gate

A new diagnostic feature is ready only when:
- protocol and data formula have a traceable source;
- parser has positive, negative, truncated and malformed fixtures;
- the feature reports unsupported / no response distinctly from zero;
- ECU identity and address are retained when relevant;
- no existing transport or polling concurrency invariant is broken;
- Android build, unit tests, lint and UI tests pass;
- physical validation status is stated honestly.