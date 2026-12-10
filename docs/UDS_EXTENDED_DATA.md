# UDS DTC extended-data discovery

The UDS screen supports two read-only operations for a selected physical 11-bit CAN ECU address:

- `19 1A <record>` — asks an ECU that implements ISO 14229-1:2020 for the DTCs supporting one extended-data record. The parser reads the DTC status-availability mask, echoed record number, and DTC/status tuples.
- `19 06 <DTC(3)> <record>` — requests one extended-data record for one six-hex-digit DTC. Returned bytes are displayed as HEX; no OEM field names, units, or scaling are inferred.

## Record-number handling

For a single-record request, accepted values are `01–EF`:

- `01–8F`: vehicle-manufacturer-specific records.
- `90–9F`: regulated emissions OBD records.
- `A0–EF`: regulated records.
- `F0–FD`: reserved.
- `FE`: selector for all regulated emissions OBD records.
- `FF`: selector for all extended-data records.

The current `19 06` parser handles one returned record envelope, so `F0–FF` selectors are intentionally rejected. The `19 1A` discovery request also rejects reserved `F0–FD` values. Support for `19 1A` is optional and was introduced in ISO 14229-1:2020; an ECU may respond with a negative response or not support the subfunction.

All operations are read-only. They do not enter programming sessions, perform security access, actuate components, or clear DTCs.

## Response pending

If the ECU returns a matching negative-response frame with NRC `78` (ResponsePending), the client exposes `UdsReadResult.responsePending = true` separately from a final rejection. The current ELM command exchange returns the response text received for that command; it does not yet implement an asynchronous receive loop for the ECU's eventual final response. Do not treat a pending result as a completed successful read or as proof that the request was rejected.
