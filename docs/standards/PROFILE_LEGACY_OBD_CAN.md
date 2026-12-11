# Candidate profile: legacy emissions OBD over CAN

**Profile ID:** `LEGACY-OBD-CAN-BASELINE-01`  
**Status:** engineering baseline only; not a jurisdiction-specific compliance profile.  
**Snapshot:** 2026-12-11

## 1. Purpose and boundary

Establish a narrow, testable baseline for the existing generic OBD feature path over CAN. This profile is a stepping stone for integration and regression work. It does not assert approval under US, EU, UNECE or California rules and does not claim support for every vehicle, model year, engine or ECU.

## 2. Normative source candidates

| Layer | Candidate source | Selection rule |
|---|---|---|
| OBD application services | ISO 15031-5:2015 / SAE J1979 | Select exact applicable edition and regional requirements before a legal compliance claim |
| PID/DID-like OBD parameter definitions | SAE J1979-DA | Licensed annex revision must be frozen; do not treat an app-local PID list as normative |
| DTC structure | ISO 15031-6:2015 / SAE J2012 | Freeze the relevant DTC definition source and data revision |
| CAN emissions profile | ISO 15765-4:2021 | Track review outcome “to be revised” and Amendment 1 project; record regulation-incorporated dated edition separately |
| CAN transport | ISO 15765-2:2024 | Confirm the applicable transport profile and vehicle support |
| Scan-tool behavior | SAE J1978-1_202604 | Licensed source; map required functions to explicit tests |
| Vehicle-side test reference | SAE J1699/3_202608 | Licensed source; applicable test scope and prerequisites must be reviewed |

These references form a candidate source set, not a normative interpretation. The release-specific profile must state jurisdiction, vehicle class, model-year range and regulation.

## 3. Supported engineering scope for the first milestone

In scope:
- OBD communication over CAN through a supported adapter path;
- generic emissions-related read services already implemented in the app;
- supported PID bitmap validation;
- positive/negative response classification;
- multi-frame transport where integrated and tested;
- multi-ECU response attribution where end-to-end integration exists;
- DTC reading and explicitly confirmed clear request;
- raw response capture for test evidence with VIN/privacy redaction.

Out of scope:
- OBDonUDS / SAE J1979-2;
- ZEVonUDS / SAE J1979-3;
- WWH-OBD / ISO 27145;
- heavy-duty J1939;
- DoIP;
- OEM-specific DIDs, routines and security access;
- actuator control, coding, programming and ECU reset;
- any blanket claim of regulatory certification or universal vehicle compatibility.

## 4. Required transaction behavior

Every request path must classify the result as one of:
- valid positive response;
- valid negative response;
- no response/timeout;
- malformed or truncated response;
- unsupported service/identifier where explicitly indicated;
- transport/session failure.

A parser must not report success merely because bytes arrived. It must validate response service, identifier/context, minimum length, transport completeness and ECU attribution.

For a clear-DTC request, require explicit user confirmation, validate positive acknowledgement and report that not every ECU acknowledgement can necessarily be proven by a functional request. Permanent DTCs are not represented as cleared by the generic clear operation.

## 5. Acceptance gates

| Gate | Required evidence | Blocks milestone if missing |
|---|---|---|
| A. Source freeze | Jurisdiction/model-year scope, exact regulation, editions and annex revisions | Any legal compliance claim |
| B. Adapter/transport | Supported adapter and CAN profile, 11-/29-bit addressing behavior, timeout/retry behavior | Vehicle-facing support claim |
| C. Parser correctness | Positive, negative, malformed, truncated and timeout fixtures for each implemented service | Feature completion |
| D. Multi-frame | First/Consecutive/Flow Control handling and length/sequence edge tests | Multi-frame support claim |
| E. ECU attribution | Responses remain associated with ECU/address; no silent cross-ECU merge | Multi-ECU support claim |
| F. Vehicle evidence | Documented vehicle/year/engine/ECU/market/adapter and reproducible test run | Release-level compatibility claim |
| G. Release record | CI run IDs, test matrix, known limitations, baseline ID | Release approval |

## 6. Observed implementation constraints (source inspection 2026-12-11)

- The current `UdsDiagnosticClient` is read-only and exposes selected 0x22/0x19 requests.
- It hardcodes `ATSP6` (11-bit CAN at 500 kbit/s), `ATCAF1` and a three-digit 11-bit request CAN ID. It is not a generic 29-bit or DoIP UDS client.
- NRC 0x78 is parsed and exposed as `responsePending`; the command transaction does not yet wait for a final positive/negative response.
- ISO-TP session classes are deterministic state machines; their documentation explicitly leaves CAN I/O, timer scheduling and frame routing to the owner.

## 7. Work items derived from the current code baseline

1. Integrate the existing ISO-TP codec/reassembler into the raw CAN receive/transmit path.
2. Add bounded transport/session state and explicit cancellation/timeout cleanup.
3. Connect multi-ECU parsing to live polling and preserve ECU identity through UI and export.
4. Add request/response fixtures for every implemented Mode 01–0A service.
5. Tie PID scaling and availability to a versioned, licensed data-annex baseline; keep unsupported values unavailable rather than guessed.
6. Add regression tests for Mode 04 negative acknowledgement, partial ECU acknowledgement and permanent DTC semantics.
7. Run physical adapter/vehicle tests and attach evidence to the release.

## 8. Definition of done

This candidate profile is complete only when all in-scope features have:
- source and applicability traceability;
- end-to-end transport integration;
- positive, negative and malformed-response tests;
- adapter and vehicle evidence;
- documented limitations and a reproducible release record.

Passing this profile still does not establish full SAE J1978-1, SAE J1979 or ISO 15765 conformance unless the complete applicable requirements and formal evidence are separately assessed.
