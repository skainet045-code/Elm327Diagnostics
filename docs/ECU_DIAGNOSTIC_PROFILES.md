# Manufacturer diagnostic profiles

Profiles are bundled as JSON in `app/src/main/assets/ecu_profiles.json`. The standard OBD-II catalog remains separate and is still gated by the ECU's Mode 01 support bitmap.

Each OEM parameter declares:
- `header` (optional ELM header, 3 or 8 hexadecimal characters),
- `command` (read-only KWP2000 service 21 or UDS service 22; spaces are optional),
- `formula` (bounded Torque-style byte expression using A, B, C, D and supported arithmetic/bitwise functions),
- `unit`.

The loader derives the positive-response prefix (61 for KWP2000 service 21; 62 for UDS service 22) and validates it before use. Profiles are selected in the vehicle garage's diagnostic-profile selector and persisted per saved vehicle.

A parameter may specify `header`; if any parameter does, the profile must also declare an explicit `restoreHeader`. The polling engine sends `ATSH<header>`, the read-only request, then restores `ATSH<restoreHeader>` in a serialized command sequence. No ECU addresses are inferred or scanned. Profiles without parameter headers send the request directly. OEM commands are polled only when the detected link protocol matches the selected profile. The bundled M74 profile is deliberately a metadata-only test scaffold: no factory local identifiers, addresses, or scaling have been guessed. Add parameters only from a documented or physically verified M74 definition.


## Capability and verification metadata

Each profile may declare `verified`, `evidence`, `capabilities`, and an optional `adcReadCommand`.
Unknown capabilities are rejected. A profile cannot enable `actuator-control` or `service-reset`
unless it is marked verified and includes an evidence reference. The bundled manufacturer profiles
are explicitly templates and remain read-only. The M74 entry records `2103` as a raw KWP ADC
request template; it does not claim that a universal channel layout or voltage conversion is known.
