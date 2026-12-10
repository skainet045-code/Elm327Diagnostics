# ISO-TP Classical CAN frame codec

TORQMAX includes a pure Kotlin codec for ISO 15765-2 Classical CAN frame types:
Single Frame (SF), First Frame (FF), Consecutive Frame (CF), and Flow Control (FC).

It validates frame lengths and 12-bit PDU lengths, rejects reserved PCI and Flow Status values, decodes STmin in milliseconds or 100-microsecond units, and segments a PDU into FF/CF frames with 4-bit sequence-number rollover.

## Stateful building blocks and scope boundary

The repository also includes a receive-side PDU reassembler with a receive Flow Control policy wrapper, and a deterministic sender-side state machine for Classical CAN normal addressing. The sender handles SF vs. FF start, FC Continue/Wait/Overflow, bounded WAIT frames, block size, STmin pacing deadlines, sequence rollover through the codec, and caller-driven FC timeout checks. The receive wrapper emits CTS after FF and at configured block boundaries, or OVERFLOW when a First Frame exceeds its configured PDU cap. It uses monotonic microsecond timestamps supplied by its caller and does not sleep or create timers.

These are still protocol building blocks, **not** a complete live transport. They do not implement CAN hardware I/O, CAN-ID filtering/routing, physical/extended/mixed addressing, real-time timer integration, cancellation orchestration, retransmission, CAN FD escape-length formats, or a validated raw-frame VCI. They must not be exposed as live ECU communication until those pieces are integrated and tested against a physical interface.

The current ELM327 UDS path uses adapter-managed ISO-TP formatting (ATCAF1); it does not route raw CAN frames through this codec. Raw-frame VCI support is a separate future integration.

## Tests

Unit tests cover SF padding, FF/CF decoding, FC status, STmin conversion, segmentation/reassembly, sequence rollover, malformed frames, sender block-size boundaries, WAIT/OVERFLOW handling, STmin deadlines, caller-driven timeout behavior, and receive-side FC generation at block boundaries.

## References

- Linux kernel ISO-TP documentation: https://kernel.org/doc/html/latest/networking/iso15765-2.html
- ISO 15765-2:2024 preview/catalog: https://webstore.ansi.org/preview-pages/ISO/preview_ISO%2B15765-2-2024.pdf

The ISO standard is copyrighted. This implementation is an independent Kotlin implementation of publicly documented protocol concepts; it does not copy the normative text.
