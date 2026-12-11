# J1939 transport-protocol reassembly design

## Purpose and current status

The production `J1939Dm1Parser` accepts a complete DM1 payload. It does **not** accept CAN frames or assemble J1939 TP sessions. A pure `J1939CanIdentifier.decode` helper now extracts the 29-bit identifier fields, applies PDU1/PDU2 PGN rules and has JVM regression tests. The pure `J1939DiagnosticMessageRouter` routes decoded PGNs to the implemented DM1 payload parser. `J1939TpBamReassembler` now reassembles bounded BAM sessions from already-decoded 29-bit identifiers and eight-byte Classical CAN payloads; none of these helpers is connected to a CAN frame source. The existing ISO-TP classes are a separate transport family and must not be reused as if J1939 TP had the same framing or flow-control rules.

This document defines an implementation boundary and test plan. It is not a normative implementation of SAE J1939-21 and does not claim conformance.

## Transport paths to support

A J1939 receive layer must distinguish at least:

- **Single-frame PGN payloads:** deliver the payload directly to the PGN-specific decoder after validating the CAN identifier and data length.
- **BAM broadcast transfers:** implemented as a pure receive-side state machine in `J1939TpBamReassembler`; it validates announcement length/packet count, PDU1/PDU2 target-PGN encoding, global destination, source-address session isolation, packet sequence, final padding, concurrency cap and inactivity timeout. It does not schedule timers or perform CAN I/O.
- **RTS/CTS destination-specific transfers:** support only when the VCI and application implement the required bidirectional control exchange, including CTS windows, end-of-message acknowledgement and abort handling. Do not silently treat RTS/CTS as BAM.

DM1 (PGN 65226) can exceed a single Classical CAN frame when multiple DTC records are present. The transport layer must therefore deliver the complete reassembled application payload before calling `J1939Dm1Parser.parse`.

## Session identity and routing

A BAM receive session is currently keyed by source address (the BAM destination is always global) and retains the announced target PGN. A future RTS/CTS session must be keyed by the full source/destination pair and target PGN. The current BAM state retains:

- source address;
- destination address or global destination for BAM;
- target PGN from the connection-management announcement;
- announced total byte length and packet count;
- next expected sequence number;
- accumulated bytes;
- transfer mode (BAM or RTS/CTS);
- session start/last-activity timestamps and timeout policy.

Address/PGN filtering must happen before the DM1 decoder. A transfer for another PGN must never be passed to the DM1 parser.

## Validation and failure behavior

Reject or abort a transfer when any of the following occurs:

- malformed or unsupported connection-management announcement;
- announced length/packet-count inconsistency or length above the configured safety cap;
- data packet without a matching active session;
- TP.DT arriving from a source without a matching BAM session, or addressed somewhere other than the global address;
- duplicate, skipped or out-of-order sequence number;
- packet payload shorter than the required data portion;
- transfer timeout, explicit abort or session replacement conflict;
- final assembled length does not equal the announced length.

On failure, discard only the affected session and expose a structured transport error. Never emit a partial DM1 payload as if it were complete. Bound concurrent sessions and total buffered bytes to prevent untrusted bus traffic from exhausting memory.

## Proposed API boundary

Keep transport independent from diagnostic decoding:

1. CAN adapter supplies a frame containing the 29-bit identifier and exactly the received data bytes.
2. **Implemented foundation:** `J1939CanIdentifier.decode` extracts priority, reserved/data-page bits, source address, destination address (for PDU1), and PGN using PDU1/PDU2 rules. The decoder is pure and covered by JVM tests; frame routing and VCI integration remain pending.
3. **Implemented BAM subset:** `J1939TpBamReassembler` consumes decoded TP.CM/TP.DT identifiers and eight-byte frame payloads; caller supplies monotonic timestamps and schedules `expire()`.
4. Completed BAM messages are emitted as `J1939TransportedMessage` with source, global destination, target PGN and payload bytes.
5. A PGN router dispatches DM1 payloads to `J1939Dm1Parser`; unrelated PGNs go to their own decoders.

Do not put CAN I/O, coroutine scheduling, clock reads or UI state inside the pure packet/session state machine. Inject a monotonic clock and explicit timeout events so tests remain deterministic.

## Required regression tests before integration

- BAM announcement and complete ordered packet sequence (implemented and JVM-tested);
- several packets, including sequence progression through the full supported range;
- multiple simultaneous sessions from different source addresses (implemented and JVM-tested);
- wrong PGN/source/destination does not contaminate another session;
- orphan, duplicate, skipped and out-of-order TP.DT packets;
- malformed announcement and packet-count/length mismatch;
- announced size at, below and above the configured cap;
- timeout clears only the matching BAM session (implemented and JVM-tested); explicit RTS/CTS abort handling remains pending;
- truncated final packet and unexpected extra packet;
- payload emitted exactly once and only after exact completion;
- completed DM1 bytes passed unchanged to `J1939Dm1Parser`;
- fuzz/property tests for arbitrary CAN identifiers and payload bytes.

## Integration gates

Do not enable live J1939 DM1 in the UI until all of these are true:

- a VCI with documented J1939 29-bit CAN support is selected and its raw-frame API is available;
- the adapter path preserves CAN identifiers and frame boundaries (an ELM327 text-command path is not assumed to do so);
- the pure identifier/TP state machines pass deterministic unit and property tests;
- captured, legally obtained J1939 traces cover BAM and, if claimed, RTS/CTS;
- physical validation is performed on a known-good J1939 network with a safe read-only test plan;
- UI labels distinguish unsupported/partial transport from a successful zero-DTC result.

## Explicit non-goals

This implementation does not add RTS/CTS, transmission, ECU address claiming, network management, diagnostics requests, J1939-73 DM2/DM3/DM11 services, proprietary OEM PGNs, ETP, or any claim of SAE conformance. Those require separate protocol requirements, licensed normative review where applicable, and independent tests.

## Public technical cross-checks

- AUTOSAR, *Specification of a Transport Layer for SAE J1939*, describes TP.CM/TP.DT framing and BAM/RTS/CTS roles: https://www.autosar.org/fileadmin/standards/R21-11/CP/AUTOSAR_SWS_SAEJ1939TransportLayer.pdf
- SICK, *Max. SAE J1939 Technical Information*, documents the BAM control byte, length, packet count, target PGN and seven-byte TP.DT data: https://cdn.sick.com/media/docs/4/24/824/technical_information_max_sae_j1939_technical_information_en_im0078824.pdf

These public technical descriptions are cross-checks, not substitutes for licensed normative SAE J1939-21 review. The default 750 ms timeout is configurable and must be validated against the actual adapter/network profile.
