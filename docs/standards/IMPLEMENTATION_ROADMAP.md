# Standards-to-engineering execution roadmap

**Snapshot:** 2026-12-11  
**Purpose:** turn the standards library into a traceable engineering sequence for Elm327Diagnostics. This is a project plan, not a declaration of SAE/ISO compliance or vehicle approval.

## The governing chain

`Regulation and vehicle applicability → normative document set → protocol/profile selection → requirements → implementation → automated tests → vehicle/HIL evidence → release claims`

A break in any link blocks a compliance claim. A feature being present in source code does not establish that it meets a standard or is supported by a particular vehicle.

## Gate 0 — Define the target, not “all OBD”

For each target release, record:
- market/jurisdiction and applicable regulation;
- vehicle class, fuel/powertrain, model year and emissions family;
- diagnostic generation: legacy legislated OBD, OBDonUDS, ZEVonUDS, WWH-OBD or heavy-duty J1939;
- physical interface and transport: K-Line, J1850, DoCAN/ISO-TP, DoIP or J1939;
- adapter chipset/firmware and supported electrical interfaces.

**Exit evidence:** a versioned target-profile document. Without this profile, “all OBD-II standards supported” is not a testable requirement.

## Gate 1 — Freeze the normative baseline

For each profile:
1. Select the applicable regulation and exact amendment/effective date.
2. Record standards incorporated by reference, including their dated editions.
3. Separately record the latest publisher edition; never silently substitute it for the regulation's dated reference.
4. Record digital annex revisions and licensed datasets as separate dependencies.
5. Freeze a standards baseline ID for the release.

**Current lifecycle alerts:**
- ISO 15031-5:2015 was confirmed by ISO on 2026-10-20.
- ISO 15765-4:2021 has an ISO review outcome “to be revised” dated 2026-12-03; Amendment 1 is under development.
- SAE J1978-1_202604 and J1978-2_202512 define distinct first-/second-generation scan-tool requirements.
- SAE J1699/3_202608 and J1699/5_202607 are useful vehicle-side conformance-test references; they do not alone certify the scan tool.

**Exit evidence:** signed-off source manifest with editions, status, jurisdiction and licence/access state.

## Gate 2 — Build requirements and traceability

Each requirement gets a stable project ID and these fields:
- source document, clause/annex and edition (clause numbers only after licensed source review);
- applicability predicate (market, model year, vehicle class, protocol);
- expected request/response behavior and timing;
- parser/transport/API component;
- positive, negative, malformed and timeout test IDs;
- implementation status and unresolved interpretation.

Do not copy copyrighted normative paragraphs into the repository. Store project-authored requirement statements and traceability metadata.

## Gate 3 — Implement in dependency order

### 3A. Electrical and link foundations
- DLC/pin mapping and safe voltage/current assumptions.
- Adapter capability discovery and explicit transport profile.
- K-Line, J1850 and CAN physical/data-link framing as distinct paths.
- No protocol auto-detection based solely on a vendor adapter's ambiguous text response.

### 3B. Transport and session layer
- ISO-TP segmentation/reassembly, flow control, sequence, timeout and addressing.
- Multi-ECU conversation isolation.
- UDS transaction lifecycle, including bounded NRC 0x78 continuation, session timeout and TesterPresent.
- J1939 address claim and TP BAM/RTS-CTS as separate work from DM1 parsing.
- DoIP only when an appropriate Ethernet interface and profile are present.

### 3C. Diagnostic application profiles
- Legacy OBD: Modes 01–0A, PID support maps, frame/ECU attribution and applicable scaling tables.
- OBDonUDS: implement only the SAE J1979-2 service/profile subset actually required by the selected regulation and vehicle set.
- ZEVonUDS: separate profile; do not infer it from generic UDS parsing.
- WWH-OBD: separate ISO 27145/UN GTR No. 5 profile.
- Heavy-duty: J1939 DM and applicable WWH-OBD routes remain distinct.
- OEM DIDs, routines and security-protected services require verified vehicle-specific metadata and authorization.

### 3D. Safety and user experience
- Read-only by default.
- Explicit confirmation for clearing DTCs; report ECU acknowledgement limits.
- No unapproved actuator tests, RoutineControl, coding, programming, reset or SecurityAccess.
- Keep permanent DTC semantics and readiness consequences explicit.
- Preserve ECU identity, raw response provenance, units and timestamps.

## Gate 4 — Verification ladder

Run in this order:
1. Unit tests for byte parsers, scaling, DTC structure, PID bitmaps and boundary conditions.
2. Property/fuzz tests for malformed lengths, invalid PCI, unexpected service IDs and transport reassembly.
3. Simulated ECU tests for positive/negative/timeout/multi-ECU behavior.
4. Adapter matrix tests: genuine and clone hardware separately, all supported transports.
5. Vehicle/HIL tests with recorded make/model/year/engine/ECU/market/adapter/firmware.
6. Applicable vehicle-side suites (e.g. SAE J1699/3 or J1699/5) where licensed and relevant.
7. Regression against the frozen baseline after every standards, parser or transport change.

A passing unit test proves only the tested software behavior. A passing vehicle-side suite is not proof of full scan-tool conformance.

## Gate 5 — Release evidence and claims

A release may claim only the exact tested matrix:
- supported profile and service subset;
- vehicle/market/model-year coverage;
- adapter and transport combinations;
- tests executed and results;
- known limitations and excluded features;
- standards baseline ID and any licensed test evidence.

Block release claims when required editions, annex data, timing behavior, transport integration or physical vehicle evidence are missing.

## Current project blockers

1. ISO-TP codec/reassembly exists, but live raw-CAN transport integration and full session lifecycle are incomplete.
2. UDS NRC 0x78 parsing exists, but bounded wait for the final response is not integrated.
3. J1939 DM1 parser exists for reassembled payloads, but live address claim and transport-protocol integration are not established.
4. Multi-ECU parser exists in part, but live polling attribution/aggregation remains incomplete.
5. The current generic PID catalogue is not a substitute for a licensed, edition-matched J1979-DA.
6. No full vehicle/HIL conformance matrix has been established by the documentation work in this repository.

## Next execution order

1. Freeze a first target profile (for example, legacy 11-bit CAN OBD over ISO 15765-4, explicitly bounded by market and model-year).
2. Close transport integration and ECU attribution for that profile.
3. Build simulator fixtures for all Mode 01–0A response classes and negative cases.
4. Run hardware/vehicle validation and attach evidence to the release.
5. Only then open the OBDonUDS profile as a separate milestone.
