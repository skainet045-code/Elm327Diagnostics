# Coding and service procedures

TORQMAX lists vehicle coding and service operations separately from generic OBD-II
read/write support. A catalog entry is not evidence that a vehicle ECU supports it.

## Current catalog

| Operation | ECU family | Current state |
|---|---|---|
| Instrument-cluster gauge sweep | IPC / cluster | Vehicle/ECU profile required |
| Lighting configuration | BCM | Vehicle/ECU profile required |
| Throttle adaptation | ECM | Vehicle/ECU profile required |
| CVT oil ageing counter reset | TCM | Vehicle/ECU profile required |
| DPF regeneration | ECM / emissions | Safety restricted |
| Seat-belt status and warning diagnostics | SRS / BCM / cluster | Read-only catalog entry |

## Execution policy

No write, coding, adaptation, reset, actuator-test or regeneration command is sent
by the current catalog UI. There are no generic guessed UDS routine identifiers,
KWP local identifiers, security-access keys or ELM header assumptions.

Before a procedure can be enabled for a vehicle, its implementation must include:

1. Exact make/model/year/engine/transmission and ECU hardware/software identification.
2. A documented OEM procedure and verified diagnostic addressing/protocol.
3. Required preconditions, including ignition, engine state, temperature, voltage,
   parking/brake state and any workshop-specific safety zone.
4. A serialized request sequence with timeout handling and safe adapter/ECU state
   restoration, including coroutine cancellation.
5. Positive ECU response validation, post-procedure verification and an auditable log.
6. Unit tests using recorded/synthetic protocol fixtures and an explicit vehicle profile.

## Safety restrictions

- No disabling seat-belt reminders or bypassing restraint-system warnings.
- Lighting changes require vehicle-specific verification and applicable road-law review.
- Throttle adaptation and transmission counter resets must follow the exact OEM service
  procedure; a reset must not be offered as a substitute for physical maintenance.
- DPF regeneration is not remotely initiated by the generic app. It can create extreme
  exhaust temperatures and fire risk. The app may later expose read-only soot/load,
  differential-pressure, temperature and inhibit-condition data where verified.
- No ECU programming, immobilizer/key programming, SRS deployment tests or arbitrary
  actuator activation is included in this catalog.

The current implementation is a transparent catalog and safety gate, not a claim that
these service functions are already executable on all vehicles.
