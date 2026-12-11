# Engineering reference library

This directory contains original project-owned diagnostic metadata, schemas and test fixtures for Elm327Diagnostics. It is intentionally organized by diagnostic family.

## Libraries

- [OBD-II / EOBD](obd2/README.md) — generic service modes, Mode 01 PID catalogue, formula registry, adapter protocol mapping and DTC encoding/classification.
- [UDS](uds/negative-response-codes.json) — concise negative-response descriptions and safe client behavior notes. [UDS NRC regression vectors](uds/negative-response-codes-test-vectors.json) cover all 19 catalogued descriptions and unknown-code fallback behavior.
- [J1939](j1939/diagnostic-messages.json) — DM1/DM2 message index, DM1 payload layout and FMI catalogue. A pure Kotlin PGN router classifies DM1, reports DM2 as recognized-but-unsupported, and leaves unknown PGNs unparsed. `J1939TpBamReassembler` supports bounded receive-side BAM reassembly from 29-bit identifiers plus eight-byte payloads, with JVM tests for packet ordering, source isolation, limits, timeout and padding. A completed BAM message can be passed directly to the router and DM1 payload parser. Neither component is connected to a live CAN transport; RTS/CTS remains unsupported. [DM1 parser regression vectors](j1939/dm1-test-vectors.json) are schema-validated and executed against the production parser by `J1939Dm1ReferenceVectorTest`; they cover valid single/multiple DTC, lamp-only, filler, padding and malformed-payload cases. [DM1 vector schema](j1939/dm1-test-vectors.schema.json) defines the fixture contract. [FMI catalogue regression vectors](j1939/fmi-catalog-test-vectors.json) cover all 32 in-range FMI values and out-of-range behavior.

## Provenance and regression evidence

- [Machine-readable provenance manifest](provenance-manifest.json) — identifies whether each dataset mirrors application code, has unit-test evidence, has independent normative verification, or has vehicle validation.
- [Provenance manifest schema](provenance-manifest.schema.json) — structural validation for provenance entries.
- [Automated validator](../scripts/validate_reference_library.py) — parses library JSON, validates paired schemas, checks manifest file references, selected catalogue uniqueness rules, and J1939 PGN decimal/hex consistency. It runs in Android CI.
- [PID asset generator](../scripts/generate_pid_asset.py) — generates the compact Android runtime `pids.json` from the canonical `pid-catalog.json`; Android CI runs it in `--check` mode to prevent drift.
- [Formula vector schema](obd2/formula-test-vectors.schema.json) — validates the shape and numeric types of the 40 arithmetic regression fixtures; the CI validator additionally requires coverage for every formula ID.

## Engineering policy

1. Separate protocol facts, application implementation status and vehicle-specific support.
2. Unknown, reserved and manufacturer-specific values stay unknown until verified; never fill gaps with invented descriptions.
3. Keep raw ECU responses, service identifiers, source addresses and timestamps where possible.
4. A diagnostic trouble code is evidence, not proof of a failed component.
5. Do not clear faults or invoke actuation/programming services without explicit user intent and safety controls.
6. Standards publishers' copyrighted normative text is not copied into this repository. The project stores original summaries, implementation metadata, test cases and links/provenance instead.
7. A schema-valid JSON file is not automatically technically correct. Each dataset requires source review, parser tests and real adapter/vehicle validation appropriate to its scope.

## Scope limits

This is a growing engineering reference, not a complete copy of OBD-II, UDS, SAE J1939 or OEM service information, and not a compliance certificate. Vehicle coverage must be demonstrated by make/model/year/engine/market, ECU, adapter and protocol evidence.
