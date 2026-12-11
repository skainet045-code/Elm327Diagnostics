# Generic OBD-II reference library

This directory contains original, machine-readable engineering reference data for the Elm327Diagnostics project.

## Contents

- `pid-catalog.json` — the expanded 174-entry Mode 01 PID index. It separates 92 implemented runtime definitions from 82 catalogue-only entries for structured, enumerated and later J1979 data groups; unknown extended payload lengths remain explicitly unasserted.
- `service-modes.json` — service overview for Modes 01–0A, including access/safety classification and current app implementation status.
- `dtc-format.json` — generic DTC structure and safe interpretation rules.
- `pid-catalog.schema.json` — JSON Schema for the PID dataset.
- `formula-test-vectors.json` — small arithmetic regression vectors for implemented formulas.
- `pid-formulas.json` — decoder formula registry and minimum payload lengths, aligned with the Kotlin implementation; wideband O₂ notes identify un-decoded secondary channels.
- `transport-protocols.json` — ELM-style ATDPN protocol mapping used by the app's conservative classifier.
- `dtc-encoding.json` — original DTC byte-to-character decoding reference and interpretation safeguards.
- `dtc-range-classification.json` — the application's generic/manufacturer-specific DTC range classifier rules.
- `mode06-record-layout.json` — current CAN Mode 06 nine-byte record layout; values remain raw until the UASID scaling is interpreted.
- `mode09-information-types.json` — implemented Mode 09 PIDs 02/04/06/0A for VIN, CALID, CVN and ECU name, including fixed record lengths and validation behavior.
- `mode06-mode09-test-vectors.json` — parser regression examples mirrored from the app's current unit-test assertions.

## Use

These files are project-owned engineering metadata, not copies of ISO/SAE standards. The PID catalogue is deliberately a supported subset, not a claim that all 256 PID values are assigned, supported or implemented. An ECU's support bitmap must be checked before polling. Unsupported, reserved, manufacturer-specific and vehicle-dependent values must not be guessed.

The Kotlin app loads only entries marked `implemented_in_app` into `app/src/main/assets/pids.json`. Entries marked `planned` remain searchable engineering metadata and are deliberately excluded from polling until a dedicated decoder and regression vectors exist. The generator and CI validator enforce this separation.

## Selected PID semantic review

A targeted review now distinguishes PID 22 (rail pressure relative to manifold vacuum, 0.079 kPa/count), PID 23 (gauge pressure referenced to atmosphere, 10 kPa/count) and PID 59 (absolute rail pressure, 10 kPa/count). Regression tests pin both scaling factors and the distinct reference conventions. The narrowband oxygen PIDs 14–1B expose byte A as voltage and byte B as the associated short-term fuel-trim channel; the runtime reading model now preserves and displays both values when the full two-byte payload is present. Regression coverage includes the field-recorded PID 14 response `41 14 14 78` (0.10 V, −6.25%). It also records that the current wideband O₂ decoder returns only the lambda field: it does not expose the voltage channel in PIDs 24–2B or pump-current channel in PIDs 34–3B. PID 5B is labelled as hybrid battery pack remaining life; do not silently relabel it as SOC or SOH without an ECU/OEM definition.

PID 5D was also corrected: the start-of-injection angle is `((A × 256 + B) − 26880) / 128`, with zero at raw value 26880; the previous application offset was wrong by a factor of ten. Regression vectors now cover 0° and +1°.

Cross-check references: [OBDLink PID reference](https://github.com/lazniak/OBDLink_MX-documentation/blob/main/en/pid-reference.md), [public J1979 PID listing](https://github.com/evrenonur/obd2-elm327-pid-reference/blob/master/OBD2_Complete_PID_Reference_EN.md), [SAE J1979 excerpt for PID 23](https://www.pgmfi.org/files/sae_obdii_j1979_200204.pdf#page=110), and [SAE J1979 excerpt defining PID 5D](https://www.autonerdz.com/yabbfiles/Attachments/1979v3.pdf#page=149). The PID 22/23/59 scaling and pressure-reference distinctions are cross-checked against [SAE J1979 PID 22/23 tables](https://www.autonerdz.com/yabbfiles/Attachments/1979v3.pdf#page=128) and the [PID 59 table](https://www.autonerdz.com/yabbfiles/Attachments/1979v3.pdf#page=148). These are cross-check aids, not a substitute for the applicable licensed edition of the standard. This review is partial and does not establish normative compliance or vehicle validation.

## Data quality and licensing

- Normative ISO/SAE documents remain subject to their publisher licences.
- Regulatory requirements must be evaluated by jurisdiction, vehicle category, model year and approval regime.
- Every formula should be backed by a verified source record and regression vector before being used for compliance claims.
- Decoder implementation status describes this repository's current code, not universal vehicle support.
- DTC descriptions are not repair instructions and must not be treated as confirmed root causes.

## Coverage and source cross-checks

The catalogue now includes legacy Mode 01 PID blocks, support bitmaps through the extended ranges, and publicly documented later entries through the C8 block. This is an engineering index, not a claim that every numeric PID between 00 and FF is assigned. Reserved and unlisted values remain absent. For later J1979-DA records whose byte layout has not been independently reviewed against the applicable licensed edition, payload length and formula are intentionally null.

Cross-checks used for names, grouping and selected encodings: [DashLogic J1979 PID listing](https://www.dashlogic.com/docs/technical/obdii_pids), [OBD2 PID Knowledge — Mode 01 index](https://obd2pid.com/pids), [public J1979-2007 supported-PID appendix](https://www.autonerdz.com/yabbfiles/Attachments/1979v3.pdf#page=111), and [Racket OBD2 PID table documentation](https://docs.racket-lang.org/obd2/index.html). These are cross-check aids; no third-party catalogue or copyrighted normative text is copied verbatim, and normative compliance is not claimed.

## Next expansion

1. Implement structured decoders for readiness, fuel status, oxygen-sensor presence and enumerations.
2. Add byte-accurate payload contracts and parser regression vectors for later J1979-DA PIDs.
3. Add independent verification against the applicable licensed standard edition and vehicle captures.
4. Add OEM-specific datasets only from licensed or explicitly redistributable sources.
