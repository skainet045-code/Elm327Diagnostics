# Test evidence map: OBD and transport layers

**Snapshot:** 2026-12-11  
**Purpose:** map observed test source files to engineering requirements. File presence is not a test result. CI run status must be checked for the exact commit.

## 1. Parser and application layer

| Requirement area | Existing test source | Coverage indicated by test suite name / inspection | Remaining evidence |
|---|---|---|---|
| Generic OBD parsing | `app/src/test/java/com/example/elmdiag/domain/ObdParserTest.kt` | OBD parser behavior | Add profile-specific fixtures and vehicle evidence |
| DTC catalog/format | `DtcCatalogTest.kt`, `DtcCodeClassifierTest.kt` | Catalog and code classification | Confirm current licensed data source and complete DTC coverage |
| UDS DID and DTC parsing | `UdsDataIdentifierParserTest.kt`, `UdsDtcParserTest.kt`, `UdsVinParserTest.kt` | Individual UDS response parsing | End-to-end ECU/transport validation |
| UDS client | `UdsDiagnosticClientTest.kt` | Read-only request sequence, positive/negative response, NRC 0x78 classification, invalid request guards | Final-response continuation is not implemented; see [UDS pending-response design](UDS_PENDING_RESPONSE_DESIGN.md). Add fake-reader lifecycle tests, transport integration, configurable addressing/link profile and vehicle/HIL evidence |
| Negative response catalog | `UdsNegativeResponseCatalogTest.kt` | NRC catalogue behavior | Edition traceability against licensed ISO 14229 source |

## 2. Transport and protocol

| Requirement area | Existing test source | Coverage indicated by test suite | Remaining evidence |
|---|---|---|---|
| ISO-TP frame codec | `IsoTpFrameCodecTest.kt` | Frame encode/decode | Fuzz/property tests and adapter integration |
| ISO-TP reassembly | `IsoTpReassemblerTest.kt` | Multi-frame payload assembly | Live receive routing, timing and concurrent ECU tests |
| ISO-TP receive policy | `IsoTpReceiveSessionTest.kt` | FC response policy | Actual CAN FC transmission and timing |
| ISO-TP transmit policy | `IsoTpTransmitSessionTest.kt` | FC/WAIT/STmin/block state | Actual CAN sender, scheduling and timeout integration |
| Adapter protocol classification | `app/src/test/java/com/example/elmdiag/data/AdapterProtocolClassifierTest.kt` | ELM protocol-number classification | Physical adapter matrix and protocol negotiation evidence |
| J1939 DM1 | `J1939Dm1ParserTest.kt`, `J1939FmiCatalogTest.kt` | Payload parsing and FMI catalog | Address claim, TP BAM/RTS-CTS and live bus evidence |

## 3. Catalog and data integrity

- `PidCatalogValidatorTest.kt` — PID catalog validation.
- `EcuCapabilityGateTest.kt` — capability gating.
- `VerifiedEcuProfileRegistryTest.kt` — verified ECU profile registry.
- `VehicleSensorCatalogTest.kt` — vehicle sensor catalog.
- `PidCatalogLoaderTest.kt` (androidTest) — Android catalog loading.
- `NavigationTest.kt` (androidTest) — UI navigation.

## 4. CI evidence policy

The Android workflow on `main` runs:
1. `:app:assembleDebug` and `:app:testDebugUnitTest`;
2. `:app:lintDebug`;
3. `:app:connectedDebugAndroidTest` on an Android emulator;
4. debug APK artifact upload.

CodeQL runs separately. A queued or in-progress run is not a pass. Record the exact workflow run ID, head SHA, conclusion and artifact availability in the release evidence. Do not copy a pass from an earlier commit onto a later commit.

## 5. Current session CI status

The standards documentation commits triggered Android CI and CodeQL runs on 2026-12-11. At the time this file was authored, the latest run for the then-current head was queued/in progress; no pass is asserted here. Check Actions before making any build/test claim.
