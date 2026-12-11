# Product roadmap

This roadmap turns the three GitHub product notes into an implementation sequence. It is a planning document, not a claim that every capability is already shipped.

## 1. Real-time OBD responsiveness and stale-data detection

Status: in progress.

- Preserve response-driven polling: publish a PID as soon as its ECU response is parsed.
- Keep high-value engine PIDs ahead of background PIDs; avoid parallel commands on a single ELM command channel.
- Timestamp each successful sample independently.
- Show a stale marker when a sample is older than five seconds; never relabel an old sample as live.
- Measure request latency, full-cycle duration, timeout rate, and per-PID freshness before changing polling cadence.
- Add adapter-specific profiles only after measurements show a real benefit.

Acceptance: tests cover freshness boundaries; the UI distinguishes fresh, stale, unavailable, and unknown timestamps; no stale sample is presented as a new ECU response.

## 2. Professional diagnostics and compatibility

- Maintain a capability matrix by transport, adapter family, vehicle protocol, diagnostic service, and verified ECU response.
- Keep generic OBD-II, manufacturer-specific functions, UDS, and J1939 clearly separated by support status.
- Gate every advanced operation on detected capabilities and positive ECU responses.
- Add reproducible parser vectors and transport tests for each newly supported adapter/protocol combination.
- Clearly label features as implemented, experimental, or unsupported. Never infer that a vehicle ECU exists from a catalog entry alone.

Acceptance: each advertised feature has automated tests and a documented compatibility scope; unsupported operations fail safely and explain why.

## 3. Unified connectivity

Existing transport implementations are present for Bluetooth Classic, BLE UART, USB serial, and Wi-Fi TCP. The next work is to unify their lifecycle and user experience rather than duplicate protocol logic.

- Keep one transport contract for connect, disconnect, command exchange, and connection state.
- Standardize cancellation, timeouts, error mapping, and resource cleanup across transports.
- Expose transport type and adapter identity in the connection dashboard.
- Add explicit reconnect behavior and tests for disconnects during polling.
- Validate real hardware separately for each adapter family; emulator tests cannot certify physical compatibility.

Acceptance: the same diagnostics workflow runs over each supported transport without transport-specific UI branches beyond discovery and configuration.

## 4. Sustainable monetization

Keep basic connection, live OBD-II values, fault-code reading, and safety-critical information available without a paywall.

Potential paid value:
- advanced session comparison and long-term trend reports;
- professional PDF/CSV report templates and fleet export;
- expanded vehicle-specific PID packs where licensing and validation permit;
- workshop workflow tools, multi-vehicle management, and team features.

Do not sell claims of guaranteed fault detection, hide safety warnings, or charge to reveal a critical fault already detected. Validate demand and willingness to pay before implementing billing. Billing must be transparent, cancellable, privacy-conscious, and compliant with the distribution platform's rules.

## Release gates

1. Automated tests and static analysis pass.
2. Compatibility claims match verified hardware/vehicle coverage.
3. No diagnostic result is fabricated or promoted from an unverified candidate.
4. Privacy, safety, and data-export behavior are documented.
5. Physical adapter validation is recorded separately from emulator/CI results.
