# Global vehicle ECU and system coverage catalog

## Purpose and truthfulness rules

This catalog defines the system families the app must represent for every vehicle in the global garage catalog. It is a coverage model and **not a claim that every listed ECU exists on every vehicle or is already supported**.

Availability depends on model year, market, platform, engine, trim, options, ECU supplier, software generation and gateway security. A make/model match alone must never enable a diagnostic command.

Every vehicle-to-ECU mapping must record make/model/year/market/platform, engine and transmission, ECU name and supplier, verified hardware/software identifiers, diagnostic address, transport/protocol, adapter requirements, supported operations, source/license, test vehicle/date and confidence.

Support states: unknown, identified, read-only-tested, dtc-tested, live-data-tested, bidirectional-tested, service-tested. No row may be promoted from simulator or successful compilation alone. Unknown means unavailable in the UI, not assumed supported.

## Universal system families

| Domain | ECU / system families to catalog | Typical read-only coverage | Advanced functions, only after validation |
|---|---|---|---|
| Powertrain | Engine ECU/ECM, diesel PCM, hybrid controller, inverter | ECU ID, DTC, freeze frame, live data, readiness | adaptations, injector coding, actuator tests, programming |
| Transmission | TCM, DCT/DSG, CVT, automated manual, transfer case | ID, DTC, temperatures, speeds, selected gear | relearn, clutch adaptation, solenoid tests |
| Brakes/chassis | ABS, ESC/ESP, EBS, brake-by-wire | DTC, wheel speeds, pressures and status | ABS bleed, pump/valve tests, calibration |
| Restraints | SRS/airbag, occupant classification, pretensioner | DTC, ECU identity, status | occupancy calibration under approved procedure |
| Steering | EPS/EHPS, steering column, rear-wheel steering | DTC, assist status, steering angle | SAS calibration, actuator tests |
| Body electronics | BCM, central electronics, fuse/relay, door, tailgate, lighting | DTC, input/output status | coding, actuator tests, configuration |
| Gateway/network | Central gateway, CAN gateway, domain controller, Ethernet gateway | topology where supported, network DTC | gateway coding under OEM procedure |
| Climate | HVAC, auxiliary heater, heat pump | DTC, temperatures, pressure, flap status | flap calibration, compressor/heater tests |
| Instrumentation | Cluster, HUD, driver display | DTC, warnings, identifiers | configuration/coding with verified backup |
| Immobilizer/security | Immobilizer, keyless access, steering lock, anti-theft | status and DTC where permitted | key/security programming only through authorized lawful workflow |
| Charging/12V | Battery management, IBS, DC-DC, onboard charger | battery state, voltage, temperature, DTC | battery registration and controlled tests |
| Hybrid/EV | BMS, HV junction, traction inverter, motor controller, HV interlock, charging and thermal controllers | isolated status/health data exposed by ECU | HV actuator routines only with safety interlocks and trained-user procedures |
| ADAS | Camera, radar, lidar, parking sensors, surround-view, driver monitoring | DTC, sensor/calibration status | calibration requires targets and OEM procedure |
| Parking/access | EPB, parking assist, park-lock, ultrasonic sensors | DTC, status | EPB service mode and actuator tests |
| Emissions | DPF, SCR/AdBlue, NOx, EGR, fuel system, particulate sensor | DTC, soot/ash/load, regeneration status | forced regeneration only with exact support and preconditions |
| Comfort/infotainment | Seats, memory, mirrors, rain/light sensor, audio, telematics, navigation | DTC and selected status | coding/updates only when recoverable |
| Trailer/utility | Trailer module, towbar, PTO, body-builder module | DTC and status | output tests with safe connected load |
| Commercial vehicle | Engine, EBS, retarder, transmission, chassis, body controller, tachograph interface | J1939/J1708 data and DTC where licensed | parameterization/service with suitable VCI |
| Motorcycle/powersports | Engine, ABS, instrument, immobilizer, ride-by-wire, suspension | ECU ID, DTC, live data | adaptations and actuator tests per OEM |

## Applying the taxonomy to every global vehicle

Apply these families to every make/model in GlobalVehicleCatalog, but never copy all families into a vehicle as if installed. Keep two distinct relationships:

1. Candidate systems by platform/vehicle class — inferred, labelled “not verified”.
2. Observed/verified ECU inventory — populated only by a real scan, authoritative licensed vehicle data, or a reproducible documented test.

Vehicle-class hints:
- Passenger ICE: engine, electronically controlled transmission, ABS/ESC, SRS, BCM, cluster, HVAC, EPS and gateway; optional ADAS/EPB/parking.
- Hybrid/PHEV: ICE set plus hybrid controller, inverter, BMS, DC-DC and charging modules.
- Battery EV: VCU, BMS, inverter/motor, onboard charger, DC-DC, thermal management, gateway, ABS/ESC, SRS and BCM; optional ADAS/charging controllers.
- Light commercial: passenger/light-truck systems plus body-builder, trailer and auxiliary modules as fitted.
- Heavy commercial/bus: J1939/J1708 engine, transmission, EBS/ABS, retarder, instrument, body and auxiliary controllers; 24 V-rated VCI required.
- Motorcycle: engine, ABS (if fitted), instrument, immobilizer and ride-by-wire/suspension (if fitted).

These are candidate families only. Vehicle class is not proof of installed hardware.

## Adapter and protocol capability matrix

| Transport/protocol | Intended use | Adapter requirement | App policy |
|---|---|---|---|
| Generic OBD-II over CAN | Standardized emissions powertrain data | Reliable ELM327-class adapter with CAN support | Enable only PIDs/modes positively reported as supported |
| K-line / ISO 9141 / KWP2000 | Legacy engine and manufacturer modules | Real K-line interface, correct pins and voltage levels | Do not assume Bluetooth ELM clones expose K-line correctly |
| CAN / ISO-TP / UDS | Modern manufacturer ECUs | Adapter with required CAN channels, bitrate and addressing | Require per-ECU definitions and tested parsing |
| J1850 VPW/PWM | Legacy North American vehicles | Adapter explicitly supporting the physical layer | Never emulate support through generic CAN |
| J1939 / J1708 | Trucks, buses and machinery | Suitable 24 V VCI, harness and RP1210/J2534 or vendor SDK | Separate heavy-duty stack; ELM327 alone is insufficient |
| DoIP / automotive Ethernet | Newer vehicle architectures | Ethernet-capable VCI and documented routing/activation | Separate implementation and security review |
| LIN | Body sub-networks | Usually accessed through a gateway ECU | Treat as indirect OEM-gateway diagnostics unless dedicated hardware exists |
| J2534 / RP1210 | Professional pass-through and commercial VCI | Vendor driver/API and platform-compatible integration | Windows DLLs are not Android libraries; use supported SDK/bridge |

## Current app implementation status (2026-12-11)

Implemented in the Android app:
- `EcuSystemFamily` taxonomy with 36 system families.
- `EcuSystemCatalog.candidatesFor(VehicleProfile)` creates a checklist for every garage vehicle.
- The checklist includes passenger-vehicle candidates and adds hybrid, EV and commercial-vehicle families only when make/model/engine text contains matching terms.
- Every family has a representative sensor dictionary; candidate sensors are not evidence of live ECU access or available data.
- Garage vehicle cards show candidate system names, purpose and typical protocols.
- Candidate entries remain explicitly unverified; they are not treated as installed or supported ECUs.
- Existing generic OBD-II responder scan remains separately labelled as a powertrain/emissions scan and does not claim ABS/SRS/body coverage.
- Unit tests cover ordinary vehicles, EV/hybrid classification, false-positive prevention (e.g. Chevrolet is not classified as a hybrid merely because its name contains the letters "hev"), commercial vehicles and every make in the current global catalogue.

Not yet implemented:
- Manufacturer-specific ECU address maps, UDS/KWP/K-Line session definitions or proprietary DIDs.
- Full-vehicle discovery beyond generic OBD-II powertrain responders.
- Vehicle-specific DTC/live-data dictionaries for foreign makes.
- Actuator tests, adaptations, resets and coding for foreign vehicles.
- Physical validation on representative vehicles and adapters.

The candidate classifier uses garage text only. It must not be used as evidence of drivetrain type when the vehicle profile is incomplete or ambiguous. The ECU scan and verified capability records remain the source of truth.

## ELM327 access classification (2026-12-11)

The app now classifies every entry in `EcuSystemFamily` with an explicit access level and displays that level in the garage system checklist:

- **Generic OBD-II:** engine and emissions-related standardized data only, and only for services/PIDs positively supported by the responding ECU.
- **OEM enhanced:** selected transmission, ABS/ESC, SRS, body, steering, climate, cluster and parking functions may be reachable on particular vehicles, but require verified addresses, protocol/session definitions and a compatible adapter. A generic ELM327 connection alone is not proof.
- **Vehicle-specific / gateway:** ADAS, TPMS, immobilizer, gateway, infotainment, hybrid/EV battery, inverter, charging and thermal controllers depend on manufacturer routing, security and ECU definitions; some require separate radio receivers or OEM tools.
- **Specialized interface:** heavy-duty J1939/J1708 and trailer/body-builder networks require a suitable VCI and protocol stack; a consumer ELM327 is not a universal substitute.

The existing live scan only discovers responders to standardized OBD-II functional requests (for example Mode 01 PID 00). It must continue to be labelled as a powertrain/emissions scan. It does not discover the complete vehicle network and must not probe guessed physical addresses. The UI now shows the per-family access classification and limitations alongside the candidate system description.

This classification is an adapter capability guide, not a claim that the corresponding OEM modules are already implemented or physically validated. Manufacturer-specific read-only discovery and data access remain separate work items.

## Delivery plan

1. Add the taxonomy and support-state model to the app data layer.
2. Link vehicle profiles to candidate system families by vehicle class without marking them supported.
3. Add a scan inventory screen distinguishing discovered, unsupported and not-yet-queried ECUs.
4. Implement protocol transports independently, beginning with documented read-only identification.
5. Add make/model/year/engine-specific ECU definitions from lawful, documented or licensed sources.
6. Add DTC and live-data definitions with source/version metadata.
7. Add bidirectional/service operations one ECU at a time, gated by exact capability, safety preconditions and explicit confirmation.
8. Validate on physical vehicles and adapters; record ECU identifiers, traces and outcomes.

## Acceptance criteria

- A global make/model entry never implies every system is installed or supported.
- Every discovered ECU is shown with its actual identity and evidence.
- Unsupported/unverified systems are labelled clearly; no fabricated addresses, PIDs, DTC definitions or test results.
- Read-only, bidirectional, service and programming capabilities are separate.
- High-voltage, airbag, brake, steering, immobilizer and programming operations remain unavailable unless exact hardware, procedure, safety prerequisites and authorization are established.
- Tests cover support-state transitions, unknown ECU handling, duplicate identities and vehicle-profile matching.
- Physical validation is documented separately from CI status.
