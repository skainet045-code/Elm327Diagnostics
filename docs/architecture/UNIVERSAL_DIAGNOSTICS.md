# TORQMAX universal diagnostic architecture

## Product boundary

TORQMAX is a multimake diagnostic application. Vehicle make/model is data selected by identification and a verified vehicle/ECU profile; it is not a transport or protocol implementation. No single adapter, bus protocol, or profile is assumed to cover every vehicle or ECU.

The architecture must allow new adapter families, physical links, network/transport protocols, diagnostic services, and vehicle profiles to be added independently.

## Layered architecture

```text
UI / workflows
  Vehicle identification · ECU scan · DTC · live data · service procedures · reports
                         |
Application orchestration
  VehicleSession · AdapterSession · ECU discovery · ScanCoordinator
  Capability negotiation · command scheduling · session ownership
                         |
Diagnostic service layer
  OBD-II / SAE J1979 · UDS / ISO 14229 · KWP2000 / ISO 14230
  J1939 diagnostics · OEM-specific services
                         |
Transport protocol layer
  ISO-TP / DoCAN · J1939 transport · K-Line framing · J1850 framing
                         |
Adapter boundary
  ELM command channel · raw CAN frames · vendor-native APIs
                         |
Physical connection
  Bluetooth Classic · BLE · Wi-Fi · USB · future Ethernet / pass-thru
                         |
Vehicle networks and ECUs
```

A layer may only use capabilities explicitly exposed by the layer below it. An ELM text adapter is not a raw CAN interface; a raw CAN adapter does not automatically implement ISO-TP, UDS, or OEM access.

## Adapter contracts

Keep connection mechanics separate from diagnostic semantics.

- **ELM command adapter:** request/response command channel with prompt framing. Existing `ElmTransport` implementations cover Bluetooth Classic, BLE, Wi-Fi and USB. `ElmProtocol` owns ELM initialization, command serialization, protocol selection and adapter-specific fallback.
- **Raw CAN adapter:** ordered incoming `CanFrame` stream plus frame transmission. Existing `RawCanTransport` is the boundary for real CAN frames. It must not be emulated by parsing ELM text output.
- **Vendor-native / pass-thru adapter:** add a separate adapter implementation when a device exposes a documented native API. Do not force vendor-specific features into ELM commands.
- **Virtual adapter:** deterministic simulation for tests only; never report it as a connected physical vehicle.

Each adapter implementation must declare observed connection type and verified capabilities separately from its self-reported model name. Capability discovery is evidence-based and may return unknown/unsupported; it must not infer OEM access from a successful socket connection or an `ATDPN` response.

## Protocol and service plug-ins

Protocol handlers are independent of connection type wherever their input/output contract permits it.

| Family | Link / transport | Diagnostic services |
|---|---|---|
| Legislated OBD-II | ISO 9141-2, ISO 14230-4, SAE J1850, ISO 15765-4 | SAE J1979 modes / supported legislated services |
| CAN diagnostics | Classical CAN; ISO-TP / ISO 15765-2 | UDS / ISO 14229 and verified OEM services |
| Legacy K-Line | K-Line initialization, framing and timing | KWP2000 / ISO 14230 and verified OEM profiles |
| Heavy duty | J1939 CAN and applicable transport protocols | J1939-73 diagnostic messages, including DM1 |
| Future networks | Separate implementation per supported link/transport | Service implementations only when the stack is validated |

Do not merge protocol families into one parser. OBD mode/PID data, UDS DIDs/routines, KWP local identifiers and J1939 PGNs/SPNs have different addressing, framing, scaling and error semantics.

## Session ownership and scheduling

A single coordinator owns each physical adapter session.

1. Connection establishes the adapter channel; it does not imply a vehicle ECU is reachable.
2. Adapter initialization and capability assessment complete before protocol-specific work.
3. Vehicle identification (VIN where available) and ECU discovery are separate from adapter identification.
4. A selected ECU session owns the command channel for the duration of a request/response exchange. Background polling cannot interleave with initialization, multi-frame transport, security/session transitions or OEM procedures.
5. The scheduler applies protocol-specific timing, flow control, retries and cancellation. A failed/negative response remains distinct from timeout, unsupported service, no data and transport loss.
6. Disconnect or adapter change cancels pending work, releases transport resources and invalidates session-bound capabilities.
7. Only positive ECU responses create confirmed support or diagnostic results. Unsupported and unverified functions remain visible with an explicit reason.

## Vehicle and ECU profiles

Profiles are data, not transport classes. A profile identifies applicable vehicle/ECU variants, addressing, initialization, supported services, request/response definitions, scaling, units, and evidence. A profile must be scoped tightly enough to avoid applying one ECU's byte offsets or OEM commands to another ECU.

Use layered resolution:

1. Generic standards profile (e.g. legislated OBD-II).
2. Vehicle identification hints (make, model, year, market, powertrain, VIN/WMI).
3. Discovered ECU identity (address, supplier, hardware/software identifiers).
4. Verified ECU profile, selected only when its applicability criteria match.
5. Optional user-confirmed profile override with a visible compatibility warning.

A profile may add capabilities; it cannot grant capabilities the adapter or protocol stack does not expose. Store evidence and verification status alongside each non-standard definition.

## Capability model

Represent capabilities as independent facts, not a single “supported vehicle” boolean. At minimum distinguish:

- connection transport: Classic Bluetooth, BLE, Wi-Fi, USB, vendor-native;
- adapter interface: ELM command channel, raw CAN, pass-thru;
- physical/network link: CAN 11/29-bit and bitrate, K-Line, J1850, J1939;
- transport: ISO-TP, KWP framing, J1939 transport;
- diagnostic service: OBD modes, UDS services, KWP services, J1939 diagnostics;
- ECU/profile scope: discovered ECU and verified vehicle/ECU applicability;
- operation level: read-only, clear DTC, actuator, adaptation, coding/programming.

Every capability should carry a state such as detected, verified, unsupported, unknown, or blocked, plus evidence/reason and (where relevant) the adapter/ECU session it belongs to. Never present “detected protocol” as proof of all higher-layer features.

## Safety and data integrity

- Read-only discovery is the default. Mutating operations require explicit confirmation, an applicable profile, and a safety policy.
- Never send security access, coding, programming, actuator or reset commands merely because a profile contains them.
- Preserve negative responses and raw diagnostic evidence for troubleshooting.
- Never synthesize sensor readings. Missing, unsupported, stale and failed data have distinct UI states.
- Do not silently fall back from one protocol to another after a state-changing request.
- Adapter identity strings are self-reported unless cryptographically or physically authenticated.

## Current implementation map

The repository already contains these building blocks:

- `ElmTransport` and Bluetooth Classic, BLE, Wi-Fi, USB and virtual implementations;
- `RawCanTransport` for true raw-frame adapters;
- adapter identity/protocol classifiers and ECU capability/profile registries;
- OBD parsing, ELM command handling and profile loaders;
- ISO-TP codec/reassembly/receive/transmit components;
- UDS clients/parsers and J1939 identifier, transport and DM1 components;
- KWP2000 and a vehicle-specific M74 decoder.

These are not equivalent to end-to-end hardware support. In particular, a concrete raw-CAN hardware adapter must exist before raw CAN/ISO-TP/UDS can be claimed over that adapter. Protocol unit tests validate software behavior, not physical compatibility.

## Implemented session ownership primitive

`DiagnosticSessionCoordinator` is the first shared orchestration primitive. It owns one selected adapter session (ELM command channel or raw CAN), switches by disconnecting the previous adapter, serializes complete ELM transactions and raw-CAN transmit transactions, and exposes the raw-CAN receive flow without holding the command mutex for the lifetime of collection. It deliberately does not claim that a concrete raw-CAN hardware adapter exists. Higher-level scan workflows must route their full multi-command sequences through this coordinator rather than calling transports directly.

## Implementation sequence

1. Stabilize a common adapter-session lifecycle and capability report without collapsing ELM and raw-CAN interfaces.
2. Route all diagnostic requests through one session owner/scheduler; prohibit concurrent command writers and cross-protocol polling.
3. Make adapter discovery report connection, interface and verified capabilities separately.
4. Connect raw-CAN hardware adapters to ISO-TP and J1939 receive/transmit pipelines; retain ELM adapters for the command sets they actually support.
5. Expand generic OBD and verified multi-make ECU profiles incrementally, driven by real ECU identifiers and repeatable test vectors.
6. Add adapter × protocol × ECU compatibility tests and physical hardware test records. Publish support only at the level actually tested.

## Definition of done for a new adapter or protocol

- Connection lifecycle, permissions, cancellation, timeout, concurrency and resource release are tested.
- Capability discovery is conservative and has explicit unknown/unsupported states.
- Protocol framing, addressing, timing, multi-frame behavior and negative responses have reference-vector tests.
- The adapter is tested against a real device; protocol claims identify the tested model/firmware and limitations.
- Existing adapters and protocol sessions pass regression tests.
- UI shows the actual active adapter, link, protocol, ECU and capability evidence.
