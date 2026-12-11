# OBD standards verification and conformance plan

## 1. Source and legal verification

For every document/data set:
- [ ] Verify publisher/regulator identity and canonical URL.
- [ ] Record exact designation, edition, publication date, amendment/corrigendum and lifecycle status.
- [ ] Distinguish current publisher edition from dated edition incorporated by a regulation.
- [ ] Record whether full text is open, preview-only, purchase/licence required or public legal text.
- [ ] Confirm redistribution rights before committing a full document.
- [ ] For every mirrored file, record source URL, retrieval date, licence/terms, SHA-256 and exact version.
- [ ] Never use anonymous mirrors as authoritative source.

## 2. Generic OBD request/response tests

Test on simulator and physical vehicle where available:
- [ ] Positive response service identifier matches the requested service.
- [ ] Negative response (0x7F) is never treated as positive success.
- [ ] Validate minimum payload length before reading any field.
- [ ] Validate PCI, service ID, PID/INFOTYPE and declared payload length where applicable.
- [ ] Distinguish no response, malformed response, negative response, unsupported identifier and timeout.
- [ ] Do not reuse stale PID values after a failed poll; retain provenance/timestamp only while the value is valid.
- [ ] Validate PID support bitmaps before requesting optional PIDs.
- [ ] Test multiple ECU responses and avoid merging values from different ECUs without attribution.

## 3. Mode coverage

| Mode | Positive test | Negative/edge tests |
|---|---|---|
| 01 | Supported PID and correct scaling/units | Unsupported PID, truncated payload, bitmap boundary, multiple ECUs |
| 02 | Freeze-frame PID and frame selection | Missing frame, invalid frame number, no data |
| 03 | One and multiple confirmed DTCs | Empty response, malformed DTC pair, multiple ECU attribution |
| 04 | Explicitly confirmed clear; valid 0x44 response | 0x7F 0x04, timeout, malformed PCI, ECU did not acknowledge |
| 05 | Supported legacy O2 monitor result | Not supported by protocol/vehicle, invalid TID |
| 06 | Supported monitor/TID/CID result | Unknown TID/CID, scaling mismatch, incomplete record |
| 07 | Pending DTC response | Empty/no DTC, malformed response, ECU timeout |
| 08 | Only controlled test vehicle and explicitly supported routine | Must not trigger an actuator on customer vehicle without an approved safety procedure |
| 09 | VIN/calibration identifiers, including multi-frame | Bad checksum/length, partial frame, duplicate ECU response |
| 0A | Permanent DTC read | Must not offer/claim Mode 04 clears permanent DTCs |

## 4. Transport tests

### K-Line / ISO 9141-2 and ISO 14230-4
- Initialization variants, key bytes where applicable, baud/timing and inter-byte timing.
- Checksum and message-length validation.
- Timeout, wake-up, bus-idle and retry behavior.
- Ensure no CAN PCI assumptions leak into K-Line parser.

### SAE J1850
- VPW and PWM signaling profiles separately.
- Frame length, header, checksum and response timing.
- Ensure VPW/PWM are not conflated with CAN.

### DoCAN / ISO-TP
- Single Frame valid and malformed cases.
- First Frame length boundary and oversized payload rejection.
- Consecutive Frame sequence rollover and out-of-order frame.
- Flow Control ContinueToSend / Wait / Overflow behavior.
- Block size and separation time.
- Timeout, duplicate, truncated and excess frames.
- 11-bit vs 29-bit identifiers and physical vs functional addressing.
- Multiple concurrent ECU conversations must be isolated by addressing/session context.
- CAN FD behavior only when the selected profile and hardware support it.

### UDS
- Positive and negative responses for each implemented service.
- NRC 0x78 ResponsePending must keep the transaction alive and await final response within bounded timing policy.
- Session timeout and TesterPresent behavior.
- SecurityAccess must not bypass or brute-force access controls.
- DID lengths, endianness, scaling and OEM-specific metadata must be explicit.
- Never execute RoutineControl, actuator control, ECU reset or write services without a deliberate safety and authorization design.

### J1939
- Address claim and source-address tracking.
- DM1 lamp/status and SPN/FMI parsing.
- Transport Protocol BAM/RTS-CTS reassembly where required.
- Multi-packet timeout, sequence and length validation.
- Separate J1939 SPN/FMI from passenger-car SAE J2012 DTC formatting.

## 5. Regression and release evidence

- Unit tests for parsers/decoders with boundary and malformed fixtures.
- Instrumentation tests for catalogue integrity and UI state.
- Hardware-in-loop or vehicle tests with documented vehicle/year/engine/ECU/adapter/protocol.
- Record raw request/response bytes (redact VIN and personal data) and test conditions.
- Test adapter clones separately; do not infer chipset equivalence from product labels.
- Run Android build, unit tests, lint, instrumentation/UI tests and security analysis on the exact release commit.
- Attach CI run IDs and test matrix to the release record.
- Any standards edition change triggers a documented impact analysis and regression selection.

## 6. Safety constraints

- Default to read-only diagnostics.
- Require explicit user confirmation before clearing DTCs.
- Clearly explain that clearing codes resets diagnostic evidence/readiness and does not repair the fault.
- Do not silently run actuator tests, routines, coding, programming, security access or ECU resets.
- Preserve permanent DTC semantics and never promise to erase them with a generic clear request.
