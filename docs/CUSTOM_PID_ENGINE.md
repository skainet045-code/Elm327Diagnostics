# Custom extended PID engine

TORQMAX supports a deliberately bounded formula language for decoding manufacturer-defined read-only diagnostic parameters.

## Definition

A `CustomPidDefinition` stores:
- a hexadecimal diagnostic request (2–6 bytes);
- the expected positive-response prefix;
- an optional CAN request header;
- a formula, unit, description and optional vehicle applicability metadata.

Requests are restricted to read-only diagnostic services (01, 02, 03, 05, 06, 07, 09, 0A, 19, 21 and 22). The response prefix is validated as hexadecimal data. Write, coding and action services are rejected.

## Byte variables

Response bytes after the configured positive-response prefix are exposed as unsigned byte variables:
`A`, `B`, …, `Z`, `AA`, `AB`, etc.

Example: `(A*256+B)/10-40`.

## Supported operators and functions

- Arithmetic: `+`, `-`, `*`, `/`, parentheses.
- Comparisons for conditionals: `>`, `<`, `>=`, `<=`, `=`, `==`, `!=`.
- Bitwise: unary complement `@~`, AND `@&`, XOR `@^`, left shift `@<<`, right shift `@>>`.
- Functions: `GetBit(A,N)`, `SIGNED(A)`, `ShortSigned(A,B)`, `And(A,B)`, `Shr(A,B)`, `Shl(A,B)`, `MAX(A,B)`, `MIN(A,B)`, `abs(A)`, `FLOAT32(A,B,C,D)`, `FLOAT64(A,B,C,D,E,F,G,H)`, `if(condition;trueValue;falseValue)`.

Bitwise and shift inputs must be integral 32-bit values; shift counts are limited to 0–31. Division by zero, missing bytes, malformed formulas, unsupported functions and non-finite results are rejected.

## Safety and current limitations

- Formula parsing is implemented locally; no `eval`, reflection, scripting runtime or dynamic code execution is used. Adapter responses containing non-HEX status/noise text or exceeding 4096 normalized characters are rejected rather than partially parsed.
- Only a response containing the exact configured positive-response prefix can be decoded.
- The current implementation does not yet handle multi-frame ISO-TP reassembly, ECU-specific pre/post command sequences, related-PID references, shared formula variables, or text-value maps.
- Definitions can be created in the Service screen and are stored locally on the device. JSON import/export is available; imports are bounded to 200 definitions / 256 KB and every entry is revalidated before saving. Definitions without an ECU-specific header are polled automatically while connected (one custom definition per standard telemetry cycle), using the same serialized ELM command channel. Manual read remains available.
- ECU-specific headers are retained as metadata but manual execution is disabled until the active CAN protocol and functional target can be identified and the original adapter header/filter state can be restored reliably. The protocol layer supports serialized command sequences with cleanup in a non-cancellable section, including after request failure or coroutine cancellation; this alone is not treated as proof that a particular ECU header is safe to use.
- Successfully decoded custom values are exposed as live readings, selectable in the live chart, and included in the existing session sample stream / CSV / session playback when recording. Session values use the key `CPID:<definition-id>` to avoid collisions with standardized PID numbers. Custom polling is round-robin (one definition per cycle), so update frequency depends on the number of definitions and adapter response time.
- A PID definition is not proof that a particular ECU supports the request. Use verified vehicle-specific documentation and validate on the target vehicle.
- No write, security-access, coding, actuator or service-action requests are enabled by this feature.

This feature is a decoding foundation, not a claim of complete Car Scanner compatibility.
