# АВТОСКАН РФ — release scope

## Product
АВТОСКАН РФ — Russian-first Android diagnostic scanner focused on VAZ/Lada, GAZ and UAZ. Preserve the existing applicationId. User-facing catalogs and navigation must not expose foreign makes, SAE J1939 or raw ISO-TP/UDS laboratories. ISO-TP and UDS may remain internal transport/protocol components for explicitly configured domestic CAN ECUs.

## Diagnostic truth
- Candidate catalog entries are not compatibility claims.
- Do not invent ECU headers, CAN IDs, sessions, DID layouts, parameter offsets, formulas, actuator commands or OEM DTC meanings.
- Keep implemented screens and data discoverable regardless of profile verification status; show capability status instead of hiding features.
- Do not run generic OBD-II polling while a factory KWP2000/M74 session owns the adapter.
- The supplied M74 sample is 120 hex characters / 60 bytes. It decodes to 867 rpm, 66.9 °C, 13.6 V, 9.33 kg/h, throttle 0.8 %, intake 11.7 °C and ignition -0.5° with the stated offsets.
- DTC codes P1xxx and B1xxx are manufacturer-specific. Do not assign universal meanings without a verified VAZ/GAZ/UAZ ECU source.

## Release gates
- Preserve existing applicationId and signing-secret boundaries.
- Verify debug assemble, unit tests, lint, release minification, emulator navigation and CodeQL on the final commit.
- CI does not substitute for physical validation on named vehicle/ECU/adapter combinations.
- Report unavailable physical validation and any data-coverage gap explicitly.