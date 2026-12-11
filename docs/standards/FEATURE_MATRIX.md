# Elm327Diagnostics standards-to-feature matrix

This matrix is an engineering traceability baseline, not a certification statement. Status reflects the repository work known at the snapshot date and must be reconfirmed against source and CI before release.

Legend: **Implemented** = code path exists; **Partial** = parser/model exists but transport, coverage or end-to-end integration is incomplete; **Planned/verify** = not established as complete.

| Application capability | Primary reference family | Project status / gap |
|---|---|---|
| Diagnostic connector and adapter wiring | ISO 15031-3 / SAE J1962 | Adapter support does not certify electrical compliance. Hardware/pin safety remains outside app-only validation. |
| Adapter discovery/command channel | ELM327 vendor command set; SAE/ISO OBD tool requirements | Implemented for supported transports/adapters; ELM command behavior is not a substitute for conformance testing. |
| Protocol identification | ISO 9141-2, ISO 14230-4, SAE J1850, ISO 15765-4 | Partial; protocol auto-detection must be tested on physical vehicles/adapters and must not overinterpret ambiguous adapter responses. |
| Mode 01 current data | ISO 15031-5 / SAE J1979 + J1979-DA | Implemented catalog and decoding for a defined PID set; support bitmap and vehicle applicability must gate requests. |
| PID support bitmap | ISO 15031-5 / J1979 data definitions | Implemented for catalog-supported ranges; verify reserved ranges and later annex updates. |
| Mode 02 freeze frame | ISO 15031-5 / SAE J1979 | Partial; verify multi-frame/ECU selection and vehicle-specific availability. |
| Mode 03 stored DTCs | ISO 15031-5; ISO 15031-6 / SAE J2012 | Implemented basic generic DTC path; standardized descriptions require licensed/current DTC dataset or independently authored mapping. |
| Mode 04 clear/reset | ISO 15031-5 / SAE J1979 | Implemented with positive-response validation and explicit user confirmation; ECU-specific acknowledgement aggregation remains a limitation. |
| Mode 05 oxygen sensor test | ISO 15031-5 / J1979 | Partial/application-dependent; confirm legacy protocol and vehicle support. |
| Mode 06 monitor test results | ISO 15031-5 / J1979 | Partial; TID/CID/unit scaling must be tied to the correct applicable data annex. |
| Mode 07 pending DTCs | ISO 15031-5 / J1979 | Implemented generic request/parser path; validate ECU addressing and response completeness. |
| Mode 08 control test | ISO 15031-5 / J1979 | Do not claim universal support; capability is vehicle/regulation-dependent and safety-sensitive. |
| Mode 09 vehicle information/VIN | ISO 15031-5 / J1979 | Implemented for supported identifiers; multi-frame and multi-ECU handling require integration tests. |
| Mode 0A permanent DTCs | ISO 15031-5 / J1979; regulation-specific | Implemented generic read path; permanent DTCs are not cleared by Mode 04. |
| DTC structure and subtype decoding | ISO 15031-6 / SAE J2012 / J2012-DA | Basic format decoding exists; complete current DTC text/failure-type data requires licensed annex or lawful independent data. |
| CAN framing | ISO 11898; ISO 15765-4 | Partial; verify standard and extended identifiers, DLC handling and ECU response addressing. |
| ISO-TP frame codec/reassembly | ISO 15765-2 | Codec/reassembly components exist; integration into raw CAN transport and session lifecycle remains incomplete. |
| UDS services and NRC parsing | ISO 14229-1/-2; SAE J1979-2 | Partial; read-only 0x22/0x19 client and NRC parsing exist. NRC 0x78 is surfaced as a pending flag, but the client does not yet wait for the final response. Current client hardcodes ATSP6 (11-bit/500 kbit/s), a 3-hex-digit request CAN ID and ELM-managed ISO-TP (ATCAF1); configurable 29-bit/DoIP transport is not established. |
| UDS DID decoding | ISO 14229-1 plus OEM-specific data | Partial; DID definitions are often vehicle/OEM-specific and must not be guessed. |
| J1939 DM1 | SAE J1939-73 and related J1939 parts | Parser exists for reassembled payload; live J1939 transport/address-claim/transport protocol integration is not established. |
| Per-PID update time | Reliability/UX requirement; not itself a normative OBD service | Implemented for live values; timestamp is display metadata, not proof of ECU freshness or guaranteed polling interval. |
| Multi-ECU response handling | ISO 15031-5 / ISO 15765 profiles and addressing rules | Parser support exists in part; full live polling aggregation is not established. |
| CSV/PDF export | Product behavior | Not an OBD standards conformance item; verify traceability, units, timestamps and provenance. |

## Release claim rules

Do not claim:
- “supports all OBD-II vehicles” based on a PID catalogue;
- “fully UDS compliant” based on a few parsed services;
- “J1939 support” based only on a DM1 payload parser;
- regulatory certification or SAE/ISO conformance without the applicable formal test evidence;
- complete standardized DTC coverage without a verified, licensed/current source.

Every feature claim should specify protocol, vehicle/market/model-year assumptions, supported services, tested adapters and known limitations.


## Code-level profile inspection (2026-12-11)

The current UDS client source and tests were inspected directly:
- `UdsDiagnosticClient` exposes read-only services 0x22 and selected 0x19 subfunctions.
- It selects `ATSP6`, enables ELM formatting/flow control with `ATCAF1`, and accepts only three-hex-digit 11-bit CAN identifiers.
- It reports NRC 0x78 through `responsePending`; it does not yet continue waiting for the ECU's final response.
- Existing unit tests cover positive DID response, NRC parsing, pending response classification, malformed/no response and several DTC read selectors.
- ISO-TP codec/reassembly/transmit/receive state machines have unit-test files, but the receive/transmit session wrappers explicitly do not perform CAN I/O or schedule timers. Live transport integration remains separate work.

These are code observations, not proof of vehicle compatibility or standards conformance.
