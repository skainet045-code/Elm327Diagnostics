# OBD protocol and standards dependency map

## Layered view

```text
Vehicle ECU / legislated OBD monitor
        |
Application services
  - ISO 15031-5 / SAE J1979 (emissions OBD)
  - ISO 14229-1 (UDS; broader vehicle diagnostics)
  - SAE J1939-73 (heavy-duty diagnostics)
        |
Session / service interface
  - ISO 14229-2 (UDS session-layer primitives)
        |
Transport / network
  - ISO 15765-2 (DoCAN / ISO-TP)
  - ISO 14230-2 (K-Line data link)
  - ISO 15031-5 overlays emissions OBD behavior on legacy links
  - J1939 transport/network mechanisms as applicable
        |
Data link / physical
  - ISO 15765-4 (emissions-related OBD over CAN)
  - ISO 11898 CAN
  - ISO 9141-2 (K-Line)
  - ISO 14230-4 (KWP2000 emissions)
  - SAE J1850 (VPW/PWM)
        |
Diagnostic connector / electrical access
  - ISO 15031-3 / SAE J1962
        |
External test equipment
  - ISO 15031-4 / SAE J1978 family
```

This is a conceptual dependency map, not a complete normative stack diagram. The exact stack depends on vehicle model year, market, powertrain, ECU and the regulation applicable to that vehicle.

## Protocol profiles

| Profile | Typical stack | What the application must not assume |
|---|---|---|
| ISO 9141-2 | J1962 connector → K-Line physical/data-link → emissions OBD services | Do not assume CAN headers, ISO-TP PCI or CAN addressing rules. |
| ISO 14230-4 (KWP2000) | J1962 → K-Line / KWP2000 → emissions OBD services | KWP framing, initialization and timing differ from ISO 9141-2. |
| SAE J1850 VPW/PWM | J1962 → J1850 physical/data link → emissions OBD services | VPW and PWM are distinct signaling modes; do not parse as CAN frames. |
| ISO 15765-4 | J1962 → CAN / DoCAN OBD profile → ISO 15031-5 / J1979 services | ISO 15765-4 is not the same document as ISO 15765-2; OBD profile constraints still apply. |
| UDS over CAN | CAN → ISO 15765-2 transport/network → ISO 14229 session/application | UDS is not automatically generic OBD; OEM DIDs/routines/security may be proprietary or access-controlled. |
| Heavy-duty J1939 | CAN/J1939 network → J1939 diagnostic application (e.g. DM1) | Do not assume passenger-car PID/DTC semantics or treat J1939 PGNs as OBD Mode PIDs. |

## OBD service family (high-level)

The conventional OBD service/mode identifiers commonly encountered by scan tools include:
- Mode 01 — current powertrain data.
- Mode 02 — freeze-frame data.
- Mode 03 — confirmed emissions-related DTCs.
- Mode 04 — clear/reset emissions-related diagnostic information.
- Mode 05 — oxygen sensor monitoring test results (legacy/application-dependent).
- Mode 06 — on-board monitor test results.
- Mode 07 — pending emissions-related DTCs.
- Mode 08 — control of on-board system/test (availability and permitted behavior are vehicle/regulation-dependent).
- Mode 09 — vehicle information.
- Mode 0A — permanent emissions-related DTCs.

Do not infer that every mode or PID is supported by every vehicle. Mode 05 applicability, Mode 08 capability and data availability vary by protocol, model year and vehicle.

## ISO-TP engineering invariants

For DoCAN:
- A Single Frame carries one complete short payload.
- First Frame announces a multi-frame payload length.
- Consecutive Frames carry sequence-numbered payload segments.
- Flow Control governs multi-frame transmission and includes block-size/separation-time behavior.
- Reassembly must validate sequence progression, declared length, timeouts and addressing context.
- Physical/functional addressing and 11-bit/29-bit CAN identifiers must be modeled explicitly.
- CAN FD support must not be inferred solely from ISO 15765-2; the referencing profile determines whether it is permitted/required.

The published ISO 15765-2:2024 is the baseline referenced in this snapshot. ISO/CD 15765-2 edition 5 is a draft project and must not be implemented as a final normative requirement.

## ELM327 adapter boundary

ELM327 is an adapter command interface, not a vehicle diagnostic standard. The adapter may:
- abstract the physical protocol selection;
- filter or format headers;
- expose a serial command channel;
- have incomplete or clone-specific command behavior.

The application should separate:
1. adapter command/response framing;
2. raw bus frames;
3. protocol transport/reassembly;
4. diagnostic service requests/responses;
5. semantic decoding and vehicle applicability.

Never treat an ELM prompt or adapter command acknowledgement as proof that an ECU accepted a diagnostic request.
