# UDS NRC 0x78 response lifecycle: implementation design

**Snapshot:** 2026-12-11  
**Status:** design requirement; not implemented end-to-end  
**Scope:** existing read-only UDS client over ELM327

## 1. Problem statement

The current `UdsDiagnosticClient` sends one request in an `ElmProtocol.executeSequence`, reads the fourth exchange, classifies the response and returns. `UdsReadResult.responsePending` only identifies NRC `0x78`; it does not mean the transaction is still being awaited.

NRC `0x78` (`requestCorrectlyReceived-ResponsePending`) is an interim response: the server accepted the request but has not completed it. The client must continue waiting for the final positive response or a different final negative response. It must not treat `0x78` as a completed transaction, and must not resend the original request merely because it received `0x78`.

Reference material:
- AUTOSAR Adaptive Platform R26-11, *Specification of Diagnostics*, section “UDS response handling”: https://www.autosar.org/fileadmin/standards/R26-11/AP/AUTOSAR_AP_SWS_Diagnostics.pdf
- Eclipse OpenSOVD Classic Diagnostic Adapter, communication requirements and NRC handling: https://eclipse-opensovd.github.io/classic-diagnostic-adapter/02_requirements/04_communication.html
- ISO 14229-1:2026 publisher catalogue record (licensed normative text): https://www.iso.org/standard/87962.html ಆದ.html

AUTOSAR describes the server-side use of NRC 0x78 when processing exceeds the P2/P2* response time. The OpenSOVD client requirements describe switching to the enhanced wait after 0x78 and continuing to await the final response. The licensed ISO text remains normative; this document is an original engineering design note, not a substitute.

## 2. Current transport boundary

The current `ElmTransport` contract exposes only:
- `connect()`;
- `disconnect()`;
- `sendCommand(cmd): String`, which returns after the ELM prompt;
- `isConnected()`.

Bluetooth Classic, Wi-Fi and USB implementations each collect bytes until the ELM prompt (`>`) and return one string. The ELM protocol layer serializes commands with a mutex. There is no separate API to keep reading unsolicited ECU responses after the prompt, no per-ECU response stream, and no transaction-level P2/P2* clock.

Consequently, a client-level delay or blind resend cannot implement correct NRC 0x78 handling. A response containing both interim and final messages may be classifiable as final if both are captured in the same returned string, but a pending-only string currently ends the transaction.

## 3. Required architecture before enabling automatic continuation

Introduce an explicit diagnostic transaction/response-reader abstraction rather than overloading AT command execution. It must provide:

1. **One outstanding request per physical ECU address.** Serialize requests per ECU; do not allow polling to interleave with a pending transaction for that ECU.
2. **Response stream.** Deliver complete UDS payloads, with source ECU identity and transport status, until the transaction reaches a terminal result.
3. **Correct matching.** Match positive responses by positive SID and the service-specific echoed request parameters. Match negative responses by `7F + original SID`. Ignore/log unrelated responses without completing the active request.
4. **Pending handling.** On `7F <SID> 78`, keep the same request outstanding and continue receiving. Do not retransmit it. Apply the configured enhanced wait interval after each pending response.
5. **Bounded lifetime.** Use explicit initial and enhanced response deadlines, a maximum total transaction duration and a configurable maximum number of pending responses. No infinite wait.
6. **Cancellation and cleanup.** Cancellation, disconnect, malformed frames or deadline expiry must release the ECU transaction slot, response collector and timers. No stale response may be assigned to the next request.
7. **No silent downgrade.** If the adapter cannot expose the required response stream or timing behavior, report “pending; final response not observed” rather than claiming success or converting it into a generic NRC failure.

The exact timing values must come from the applicable diagnostic session/vehicle profile and licensed normative requirements. Do not hardcode a universal P2/P2* value.

## 4. Result model

The public result should distinguish at least:
- `Positive` — matching positive response received;
- `Negative` — matching terminal negative response (NRC other than 0x78);
- `PendingTimeout` — one or more 0x78 responses received, but no final response before the configured deadline;
- `NoResponse` — no matching response before the initial deadline;
- `Malformed` — response could not be validated;
- `TransportFailure` — link/adapter failed;
- `Cancelled` — caller cancelled the transaction.

Keep the raw response trace for diagnostics, but redact VIN and other identifying payloads in logs and exported evidence unless the user explicitly chooses to include them.

## 5. Acceptance tests

Add deterministic fake-reader tests before integrating with physical adapters:

| Scenario | Expected result |
|---|---|
| Positive response arrives immediately | `Positive` |
| Terminal NRC arrives immediately | `Negative`, preserve NRC |
| One NRC 0x78 then matching positive response | `Positive`; exactly one original request transmitted |
| Multiple NRC 0x78 then matching positive response | `Positive`; no retransmission |
| NRC 0x78 then terminal NRC | `Negative` with terminal NRC, not 0x78 |
| NRC 0x78 and no final response | `PendingTimeout` at enhanced/overall deadline |
| Unrelated SID/ECU response during wait | Ignore/log; keep waiting for matching ECU response |
| Cancellation while pending | `Cancelled`; release transaction resources |
| Disconnect while pending | `TransportFailure`; no stale response leaks to next transaction |
| Positive response bytes contain `7F` | Do not misclassify payload bytes as a negative response |
| Response arrives after transaction timeout | Do not attach it to the next request |

Also add transport-level tests for prompt framing, late bytes, partial reads, disconnects and command serialization for each supported transport.

## 6. Implementation sequence

1. Add a fakeable response-stream contract and transaction result model.
2. Add per-ECU transaction serialization and bounded timeout/cancellation policy.
3. Implement and test response matching and NRC 0x78 continuation against the fake reader.
4. Adapt one physical transport path and verify actual adapter behavior before enabling it.
5. Extend Bluetooth Classic, BLE, USB and Wi-Fi only after their receive semantics are independently validated.
6. Update UI wording so “pending” is not presented as “failed” or “completed”.
7. Record adapter, firmware, ECU, vehicle/model year and captured timing evidence.

## 7. Current implementation decision

Do not add a sleep-and-retry loop to `UdsDiagnosticClient`. The current `ElmTransport.sendCommand` API has no safe post-prompt response subscription. A correct implementation requires a response-stream capability at the transport boundary and end-to-end tests. Until then, `responsePending` remains a classification signal only, and the feature must not claim automatic completion handling.
