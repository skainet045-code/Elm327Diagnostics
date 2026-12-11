# ISO-TP receive reassembly

TORQMAX includes a stateful, pure Kotlin receive-side reassembler for ISO-TP Classical CAN PDUs.

## Behavior

- Starts a transfer from a First Frame (FF) and uses the declared 12-bit PDU length.
- Accepts Consecutive Frames (CF) only in the expected 4-bit sequence order, including sequence rollover.
- Trims final-frame padding to the exact declared PDU length.
- Rejects CF without an active FF, unexpected sequence numbers, Flow Control frames in the receive-PDU path, and PDUs above the configured cap.
- Resets the transfer after completion or sequence/size failure.

## Integration boundary

The caller must first route frames by CAN identifier and addressing mode, then send the appropriate Flow Control frame after receiving FF, honor block size/STmin, and enforce network-layer timeouts. This class does not implement CAN I/O, addressing, Flow Control scheduling, timers, padding validation, or CAN FD. It is not connected to ELM327; ELM adapters generally perform ISO-TP internally.

A complete raw-CAN transport still needs TX/RX session state, FC handling, N_As/N_Bs/N_Cs timeouts, address routing, cancellation, and physical VCI testing before it can be enabled for vehicle diagnostics.

## Tests

Tests cover normal multi-frame reassembly, sequence mismatch/reset, orphan CF rejection, final-frame padding trim, and configured PDU size limits.
