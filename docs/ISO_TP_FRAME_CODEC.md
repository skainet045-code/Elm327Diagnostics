# ISO-TP Classical CAN frame codec

TORQMAX includes a pure Kotlin codec for ISO 15765-2 Classical CAN frame types:
Single Frame (SF), First Frame (FF), Consecutive Frame (CF), and Flow Control (FC).

It validates frame lengths and 12-bit PDU lengths, rejects reserved PCI and Flow Status values, decodes STmin in milliseconds or 100-microsecond units, and segments a PDU into FF/CF frames with 4-bit sequence-number rollover.

## Scope boundary

This is a stateless frame codec, **not** a complete ISO-TP transport. It does not implement CAN hardware I/O, physical/extended/mixed addressing, receive reassembly, Flow Control scheduling, block-size handling, N_As/N_Bs/N_Cs timers, or CAN FD escape-length formats. It must not be exposed as live ECU communication until a raw-frame VCI transport and stateful session layer are implemented and tested.

The current ELM327 UDS path uses adapter-managed ISO-TP formatting (ATCAF1); it does not route raw CAN frames through this codec. Raw-frame VCI support is a separate future integration.

## Tests

Unit tests cover SF padding, FF/CF decoding, FC status, STmin conversion, multi-frame segmentation and sequence rollover, and malformed/reserved inputs.

## References

- Linux kernel ISO-TP documentation: https://kernel.org/doc/html/latest/networking/iso15765-2.html
- ISO 15765-2:2024 preview/catalog: https://webstore.ansi.org/preview-pages/ISO/preview_ISO%2B15765-2-2024.pdf

The ISO standard is copyrighted. This implementation is an independent Kotlin implementation of publicly documented protocol concepts; it does not copy the normative text.
