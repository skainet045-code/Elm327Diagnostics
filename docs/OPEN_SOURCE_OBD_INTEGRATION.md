# Open-source OBD implementation integration plan

## Decision

TORQMAX is currently MIT-licensed. AndrOBD is an Android application under GPL-3.0 (F-Droid metadata states GPL-3.0-or-later). The current brendan-w/python-OBD project declares GPL-2.0-only in pyproject.toml. These are not drop-in dependencies for this Kotlin Android application, and GPL-2.0-only cannot be combined with GPL-3.0-covered code into one combined derivative program.

Do not copy source files, translate code line-by-line, or bundle both codebases into the TORQMAX APK under the current MIT license. A separate companion application is a possible future architecture, but a tightly coupled app pair/distribution still needs legal review.

## Feature map

| Area | AndrOBD reference | python-OBD reference | TORQMAX integration target |
|---|---|---|---|
| Adapter connections | Bluetooth, USB, Wi-Fi | Serial transport | Existing Kotlin transports; add adapter-specific support only with protocol evidence |
| ELM initialization | ELM command setup | ELM327 initialization and status | Existing ELM protocol module; test initialization/recovery against documented adapter behavior |
| Standard PID set | Live OBD measurements | Command registry and supported-command discovery | Bundled PID asset, parser, supported-PID bitmap discovery |
| DTC handling | Read/clear workflows | DTC commands and response objects | Existing read-only Mode 03/07/0A; keep clearing gated |
| Data normalization | Measurement model | Unit-aware response values | Typed Kotlin sensor values and explicit units |
| Recording/export | Measurement history and CSV | Query response values | Existing sessions, charts, CSV/PDF exports |

This is a feature map, not a claim that every upstream feature has already been integrated.

## Implementation constraints

- Keep all adapter I/O serialized through the existing command channel.
- Never infer ECU/module support from vehicle make alone.
- Keep standard OBD-II support distinct from OEM enhanced diagnostics.
- Require actual ECU support discovery before polling optional PIDs.
- Add unit tests for every new response decoder and malformed/truncated response.
- Do not add arbitrary writes, security access, ECU programming, or generic actuator commands.
- Preserve source provenance for standards, public data, and future imported catalog rows.

## Acceptance criteria

A feature is integrated only when its Kotlin implementation is committed, tests pass, CI succeeds, and hardware-dependent behavior is labeled unvalidated until tested with the relevant adapter and vehicle.