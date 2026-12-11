# Active actuator tests and service procedures — safety boundary

The repository now contains declarative safety primitives, not a live actuator executor.

## Protocol payload contract

- KWP2000 InputOutputControlByLocalIdentifier: `30 + localIdentifier + controlParameter + data`.
- UDS InputOutputControlByIdentifier: `2F + DID(2 bytes) + controlParameter + data`.
- TesterPresent request: `3E 00`; the contract constrains its intended interval to 1500–2000 ms.
- Return-control-to-ECU uses control parameter `00`.
- Active-test hold is bounded to 30 seconds in the contract.

`ActuatorControlContract` only validates and serializes these bytes. It has no transport dependency
and cannot transmit them. A future executor must own a cancellable watchdog, send TesterPresent while
the test is active, and attempt return-control in a `finally`/disconnect/stop path. It must not
start a test unless the profile is evidence-backed, the exact physical ECU address is verified,
and vehicle safety inputs are known and satisfy the procedure policy.

## Vehicle safety gate

The current policy requires confirmed zero speed, parking brake, secured transmission, ignition
state and the procedure-specific engine state. Unknown sensor values fail closed. These checks are
necessary but not sufficient: an operator must secure the vehicle, keep clear of moving parts, and
follow the ECU/vehicle manufacturer's workshop procedure.

## Current profile coverage

The bundled catalogue includes Generic OBD-II, Lada M74 KWP2000, Bosch M7.9.7, January 7.2,
VAG UDS, Toyota/Lexus CAN, Hyundai/Kia CAN, Renault CAN, and Chery/Geely/Haval UDS entries.
They are **unverified templates**, not ready-to-run definitions. Only M74 includes a raw `21 03`
ADC request template; no guessed ADC byte layout, voltage scale, actuator identifier, reset routine,
CAN address, or security key is included.

UDS ECU reset (service `11`), RoutineControl (`31`), KWP StartCommunication/IOControl and
adaptive reset procedures are intentionally not exposed as generic buttons. Their semantics and
preconditions vary by ECU; a reset can interrupt a running vehicle or erase learned values.
