# OBD field-test review — 2026-12-11

## Source and scope

This note records observations from the user-provided 130-second Android screen recording. It is not a vehicle fault diagnosis and does not establish that the displayed measurements are accurate. Adapter identity strings are self-reported by the adapter.

## Observations from the recording

- The app discovers and connects to a Bluetooth Classic device labelled `OBDII`.
- The adapter reports `ELM327v1.5`.
- The protocol description shown by the adapter is `AUTO, ISO14230-4 (KWP FAST)`; `ATDPN` returns `A5`. The classifier interprets the automatic-protocol prefix and identifies protocol 5, KWP2000 fast initialization.
- `ATRV` reports `13.8V`. This is adapter/vehicle-supply voltage, not a confirmed ECU Mode 01 PID 42 reading.
- Dashboard values visible in the recording include engine speed around 850–875 rpm, vehicle speed 0 km/h and coolant temperature around 86–90 °C. These are screen observations only; no independent instrument was used to verify them.
- The Mode 01 PID-support request `0100` produces `SEARCHING...UNABLETOCONNECT` in the adapter terminal.
- PID 42 is repeatedly rejected with `7F0112`.
- The UI previously treated the Bluetooth adapter connection as a generally ready diagnostic system, even when no fresh ECU reading was available.

## Changes made from these observations

1. A syntactically valid all-zero PID bitmap is now distinguished from a failed or malformed `0100` response. A connection error is no longer reported as an ECU supporting zero PIDs.
2. When the bitmap is unavailable, the app probes a small conservative set of common PIDs once and only starts live polling for PIDs that return a decodable positive response.
3. PID 42 is no longer force-added to the polling list when it is absent from the ECU support bitmap. A clear negative response for a Mode 01 request (NRC 0x11, 0x12 or 0x31) removes that PID from the current polling cycle.
4. ELM error matching now accounts for the fact that the command channel removes whitespace (for example, `UNABLETOCONNECT` and `NODATA`).
5. CAN responder discovery is now gated by a valid PID bitmap and a detected CAN link protocol. It is skipped for K-Line/KWP and unknown protocols.
6. The dashboard distinguishes “adapter connected” from “ECU responding”; a Bluetooth link alone is not presented as a successful ECU diagnostic session.
7. Added parser and protocol-classifier regression tests, including the observed `ATDPN A5` response.

## Remaining limits

- The recording does not identify the vehicle make, model, model year, engine or ECU.
- It does not show a controlled test of the same vehicle with a known-good adapter or a second diagnostic application.
- The reason for the failed `0100` exchange cannot be determined from the recording alone. Possible causes include protocol initialization/compatibility, vehicle-side diagnostic conditions, adapter firmware/clone behaviour, or an intermittent connection; none is confirmed.
- The displayed `13.8V` value does not prove that the ECU is responding.
- No write, coding, actuator or programming operation was attempted or enabled by these changes.

## Safe next validation

With the vehicle stationary and ignition state appropriate for the vehicle, repeat a read-only connection and capture the complete terminal from adapter reset through `ATZ`, `ATSP0`, `0100`, `ATDPN`, and the first positive Mode 01 response. Do not clear DTCs or run actuator tests during this validation.
