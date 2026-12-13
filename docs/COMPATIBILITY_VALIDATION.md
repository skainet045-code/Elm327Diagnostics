# Vehicle and adapter compatibility validation

## Why this matters

TORQMAX targets many vehicle makes, but a make/model list is not proof of diagnostic coverage. Generic OBD-II, OEM enhanced diagnostics, and heavy-duty J1939 are different capabilities. Every compatibility statement must be traceable to an observed ECU response or a reproducible hardware test.

## Evidence levels

| Level | Meaning | May be advertised as |
|---|---|---|
| Catalog only | Vehicle make/model exists in the selection catalog | Vehicle selection available; no diagnostic coverage claim |
| Protocol candidate | Vehicle/ECU may use a known protocol, not yet tested | Candidate only |
| Adapter observed | Adapter connected and protocol was detected | Adapter/protocol connection tested, not vehicle functions |
| ECU observed | A specific ECU answered a specific read-only request | Only the observed service/PID/identifier is confirmed |
| Vehicle validated | Repeated test on the exact vehicle configuration with recorded evidence | Exact tested configuration and functions only |

## Current project validation target (not yet vehicle-validated)

- Lada Kalina I, 8-valve engine, electronic throttle, Itelma M74 ECU.
- Adapter reported by the owner as Bluetooth ELM327 v1.5; the actual chipset/firmware has not been independently identified.
- Current M74 KWP2000 profile is a read-only candidate. CI verifies parsing, command sequencing and safety gates only; no physical ECU/adapter test has been recorded. Do not promote this configuration to verified until the exact model year, engine code, ECU hardware/software identifiers and repeatable raw responses are captured.

## Required test record

- Vehicle make, model, model year, market/region, engine code and fuel type. Do not publish the VIN.
- ECU/module name and supplier where the ECU itself reports them; otherwise mark unknown.
- Adapter manufacturer/model, chipset/firmware if known, and connection type (SPP, BLE, USB, Wi-Fi).
- Detected protocol and whether it was automatic or manually selected.
- Exact diagnostic service/PID/DID read, raw response with identifiers redacted where appropriate, and whether the result repeated.
- Android version, app version/commit, connection stability and any error messages.
- Distinguish generic powertrain OBD-II from ABS/SRS/TCM/BCM or other OEM modules.

## Safety and privacy

- Never include a full VIN, registration number, owner name, phone number, precise location, or account information in a public issue.
- Remove adapter MAC addresses, Bluetooth identifiers, Wi-Fi credentials, IP addresses and personal log paths from attachments.
- Do not test while driving. Use read-only requests for compatibility validation.
- Do not clear DTCs, trigger actuator tests, change coding, run service routines, or perform programming as part of a compatibility report.
- A negative result is useful: record adapter model, detected protocol and exact unsupported response rather than guessing.

## How results are promoted

1. A report starts as unverified community evidence.
2. Maintainers check whether the response format and protocol match the documented standard.
3. A repeat test is requested if the result could be explained by adapter limitations, ECU state, or a transient failure.
4. Only reproducible exact configurations can be promoted into verified compatibility profiles.
5. Profile changes retain evidence references and test dates; one successful car does not validate every model year or engine.

## Public reference baseline

- [Android core app quality guidelines](https://developer.android.com/docs/quality-guidelines/core-app-quality) cover performance, stability, UI behavior, and device compatibility.
- [SAE J1979](https://www.sae.org/standards/content/j1979_202505/) defines standardized emissions-related OBD services.
- [ISO 14229](https://www.iso.org/standard/72439.html) defines UDS diagnostic services; OEM availability and data definitions remain vehicle-specific.
- [ISO 15765-2](https://www.iso.org/standard/66574.html) defines diagnostic communication over CAN transport.

Standards are copyrighted; this document summarizes engineering process and does not reproduce normative text.