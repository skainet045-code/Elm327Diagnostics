# Custom extended PID engine

TORQMAX supports a deliberately bounded formula language for decoding manufacturer-defined read-only diagnostic parameters.

## Definition

A `CustomPidDefinition` stores:
- a hexadecimal diagnostic request (2–6 bytes);
- the expected positive-response prefix;
- an optional CAN request header;
- a formula, unit, description and optional vehicle applicability metadata.

The request and response prefix are validated as hexadecimal data. This decoder does not execute ELM commands and does not implement write/coding/action PIDs.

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

- Formula parsing is implemented locally; no `eval`, reflection, scripting runtime or dynamic code execution is used.
- Only a response containing the exact configured positive-response prefix can be decoded.
- The current implementation does not yet handle multi-frame ISO-TP reassembly, ECU-specific pre/post command sequences, related-PID references, shared formula variables, text-value maps, or profile import/export.
- Definitions are not yet connected to a user editor, persistent custom-PID store or live polling scheduler.
- A PID definition is not proof that a particular ECU supports the request. Use verified vehicle-specific documentation and validate on the target vehicle.
- No write, security-access, coding, actuator or service-action requests are enabled by this feature.

This feature is a decoding foundation, not a claim of complete Car Scanner compatibility.
