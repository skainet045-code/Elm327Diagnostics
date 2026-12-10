# OBD-II sensor library and vehicle coverage

## Scope and compatibility

TORQMAX separates three data layers:

1. **Global vehicle identity** — makes and representative model names in `GlobalVehicleCatalog`. These are search/garage presets, not a compatibility promise.
2. **Standardized OBD-II signals** — Mode 01/02 PIDs in `app/src/main/assets/pids.json`. A signal is queried only when the responding ECU advertises that PID in its supported-PID bitmap.
3. **Manufacturer / ECU-specific signals** — proprietary UDS DIDs, legacy K-Line/KWP parameters and other OEM data. These require an exact ECU profile, source/version metadata and physical validation. A make/model name alone must never enable them.

Generic ELM327 OBD-II normally exposes emissions-related powertrain data. It does not automatically expose ABS wheel speeds, SRS crash sensors, transmission temperature, steering angle, TPMS, ADAS, hybrid cell voltages or EV battery temperatures. Those values need the relevant ECU, addressing, protocol and often an OEM-capable VCI.

## Newly decoded standardized signals

| Mode 01 PID | Signal | Decoding |
|---|---|---|
| `59` | Absolute fuel-rail pressure | 16-bit value × 10 kPa |
| `66` | MAF sensor 1 | 5-byte payload: bytes B–C / 32 g/s; byte A is a support bitmap |
| `67` | Coolant temperature sensor 1 | 3-byte payload: byte B − 40 °C; byte A is a support bitmap |
| `68` | Intake-air temperature sensor 1 | Byte B − 40 °C; byte A is a support bitmap |
| `78` / `79` | Exhaust-gas temperature, bank 1 / 2 sensor 1 | 9-byte payload: bytes B–C / 10 − 40 °C; byte A is a support bitmap |
| `7C` | DPF temperature | 9-byte payload; first channel uses bytes A–B / 10 − 40 °C |
| `8E` | Engine friction torque | Byte A − 125 % |
| `A6` | Odometer | 32-bit value / 10 km |

The PID 67/68 payloads can contain more than one sensor channel. This implementation deliberately labels and displays only channel 1; it does not reinterpret the support bitmap as a measurement or merge sensor channels.

The live-data discovery chain now follows the ECU-advertised Mode 01 support bitmaps through ranges `00`, `20`, `40`, `60`, `80`, `A0`, `C0` and `E0`. This is required to discover later signals such as EGT and odometer; the parser rejects any bitmap bit that would produce a PID above `FF`.

## Existing standardized signal families

The bundled PID asset already includes common readings for:

- Engine speed, vehicle speed, calculated/absolute load and torque.
- Coolant, intake-air, ambient-air, oil, catalyst, exhaust-gas and DPF temperatures.
- MAF, manifold pressure, fuel pressure and fuel rate.
- Throttle and accelerator-pedal positions.
- Short/long-term fuel trims and oxygen-sensor lambda/voltage.
- EGR, EVAP purge/pressure, fuel level and ethanol content.
- ECU supply voltage, engine runtime, distance and readiness-related counters.
- Hybrid/EV battery pack remaining-life PID where the ECU implements it.

Not every vehicle implements every signal. A missing PID means unavailable from that ECU using this standardized request; it does not prove the physical sensor is absent.

## Vehicle and ECU library expansion

The global garage catalogue contains representative manufacturers and models across Europe, Asia, North America, Oceania and South America. The ECU-system taxonomy includes engine, transmission, ABS/ESC, SRS, BCM, EPS, HVAC, gateway, cluster, EPB, TPMS, ADAS, immobilizer, 12 V battery management, emissions, hybrid, HV battery, inverter/motor, charging, thermal management, infotainment, trailer, heavy-duty and motorcycle systems.

OEM libraries should be added as independently versioned packs with, at minimum:

- Make, model/platform, model year range, market, engine and transmission.
- ECU family, supplier, hardware/software/calibration identifiers.
- Diagnostic transport, protocol, physical request/response addressing and session requirements.
- PID/DID identifier, payload length, signedness, scaling, offset, unit and valid range.
- Source/license, source revision, evidence trace, test vehicle/adapter and validation state.

Profiles must distinguish **candidate**, **identified**, **read-only tested**, **DTC tested**, **live-data tested** and **service tested**. Only exact physically validated profiles may enable OEM-specific requests. Proprietary definitions must not be guessed or copied from unlicensed databases.

## Cross-system sensor dictionary

`VehicleSensorCatalog` now contains a typed cross-vehicle dictionary linked to every `EcuSystemFamily`. It describes candidate sensor families for engine, transmission, brakes, SRS, steering, body, HVAC, TPMS, ADAS, 12 V power, diesel aftertreatment, hybrid/EV battery, inverter, charging, thermal management, heavy-duty and motorcycle systems.

Each definition records its system, unit, value kind and access class:
- `STANDARD_OBD`: standardized PID; still gated by the ECU's supported-PID bitmap.
- `OEM_DIAGNOSTIC`: requires a verified ECU-specific data definition and addressing.
- `SPECIALIZED_ADAPTER`: requires a suitable interface such as a heavy-duty VCI.

`forVehicle()` returns candidate sensors based on the existing vehicle-system candidate model. It does not claim those sensors are fitted, discovered or currently readable. This dictionary is metadata for coverage planning; it does not fabricate live values or send unsupported requests.

## Adapter boundaries

- ELM327: generic OBD-II modes and only those physical protocols the specific adapter genuinely supports.
- K-Line/KWP: requires working K-Line hardware and ECU-specific initialization/definitions.
- CAN/UDS: requires exact ECU addressing and tested service/data definitions.
- J1939/J1708: heavy-duty VCI and a separate protocol/data stack; generic ELM327 support is not implied.
- DoIP: Ethernet-capable VCI and routing/activation support.
- LIN: usually reached through a vehicle gateway, not directly through a basic ELM327.

No universal app can expose every sensor on every production vehicle through one generic ELM327 adapter. The correct goal is broad, evidence-backed coverage with clear unsupported states rather than fabricated readings.

## References

- [OBD2 PID Knowledge — standardized Mode 01 PID catalogue](https://obd2pid.com/pids)
- [OBD-DATA — Mode 01 PID reference and formulas](https://obd-data.com/pids/)
- [SAE J1979 / ISO 15031 OBD services overview](https://www.omniinstruments.co.uk/wp-content/uploads/2025/02/File-1440051195.pdf)
- [TORQMAX global ECU/system coverage plan](GLOBAL_ECU_SYSTEM_COVERAGE.md)
- [TORQMAX third-party data and license review](../THIRD_PARTY_NOTICES.md)


## UDS extended DTC data record selector

The read-only UDS 0x19/0x06 UI requests exactly one extended-data record. It accepts
record numbers 0x01–0xEF only. Per ISO 14229, 0x01–0x8F are manufacturer-specific,
0x90–0x9F are regulated emissions OBD records, and 0xA0–0xEF are regulated records.
0xF0–0xFD are reserved; 0xFE and 0xFF are multi-record selectors and are intentionally
not accepted by this single-record parser. The record payload remains opaque unless
verified ECU-specific metadata defines its fields and scaling.
