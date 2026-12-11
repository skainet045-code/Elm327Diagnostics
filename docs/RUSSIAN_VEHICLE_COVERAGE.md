# Russian vehicle and ECU catalogue

This catalogue separates **vehicle identity presets** from **verified ECU compatibility**.

## Vehicle presets

The garage offers quick selection for LADA/VAZ, GAZ, UAZ, ZAZ, Moskvich, Aurus, Evolute, Sollers and older/other domestic makes. The model names are convenience presets for vehicle records. A model appearing in the garage does **not** mean its ECUs are supported.

## ECU families in the first coverage dataset

The ECU/system list is transcribed from the public OpenDiag Mobile compatibility page:
https://opendiag.pro/android

It includes published families for:
- Engine management: VAZ/LADA, GAZ/UAZ and ZAZ.
- ABS: VAZ/LADA, GAZ and UAZ.
- Airbags: VAZ/LADA and UAZ.
- Automatic transmission: VAZ/LADA AMT ZF and Jatco AY-K3.
- Electric power steering: listed VAZ/LADA EPS/EMUR families.
- HVAC: listed VAZ/LADA and UAZ climate/heater controllers.
- Body electronics: listed VAZ/LADA electric-package controllers.

The catalogue intentionally does not invent a one-to-one mapping from a model/year/engine to an ECU. The exact ECU must be identified on the actual vehicle. This list is a coverage reference, not a statement that this app can already communicate with every listed controller.

## Adapter constraints retained in metadata

The source explicitly notes that some GAZ/UAZ engine controllers require USB K-Line; some protected-mode / long-request controllers may not work through ELM327; and additional misfire counters for certain Mikas controllers require USB K-Line. These requirements are visible in the catalogue instead of being hidden behind a generic “ELM327 supported” label.

Source details and footnotes: https://opendiag.pro/android

## Work required before enabling diagnostics for a controller

For each ECU profile, implementation must add:
1. ECU identification rules (protocol, address, init sequence, response IDs).
2. Read-only live parameter definitions with scaling, units and validity bounds.
3. DTC decoding and status semantics for that exact ECU.
4. Supported actuator/service procedures, if any, with explicit preconditions and confirmations.
5. Parser fixtures from documented examples or captured, anonymized traffic.
6. Hardware validation against the exact ECU, vehicle, adapter chipset/firmware and transport.
7. A versioned compatibility record; unsupported commands remain disabled.

No proprietary protocol database, calibration, firmware or protected vendor code is copied. Vehicle-specific coverage must be built from documented/licensed material and independently validated.


## Worldwide vehicle identity catalogue

The garage now uses a separate worldwide make/model index in `GlobalVehicleCatalog`. It includes a broad set of manufacturers from Europe, Asia, North America, South America and Oceania, including passenger cars, EV brands, premium/sports manufacturers and selected commercial-vehicle makers. Search accepts make names, known aliases, country names and representative model names. The user can still type any make/model manually when a local, historical or low-volume manufacturer is not listed.

The model entries are representative quick-select values, not an exhaustive global homologation/production database. Model names, trim names and market availability vary by country and model year. The catalogue is intentionally independent from the ECU compatibility catalogue.

**Important distinction:** being able to select Toyota, BMW, BYD, Ford or another make in the garage does not mean manufacturer-specific modules, coding, adaptations, actuator tests or all powertrain ECUs are supported. Generic OBD-II remains limited to the standards and PIDs the actual ECU exposes. Enhanced diagnostics must be implemented and marked per exact ECU, protocol, model-year/market combination, adapter and validation status.

A safe expansion path is:
1. Identify the vehicle from VIN where lawful and available, but never infer exact ECU support from VIN alone.
2. Discover responding ECUs and retain their raw identification evidence.
3. Match exact ECU hardware/software IDs to a versioned compatibility profile.
4. Enable only documented read-only parameters and DTC decoding initially.
5. Add service functions only with documented procedures, preconditions, explicit confirmation and recovery handling.
6. Label each profile separately as catalogued, protocol documented, implemented, and hardware verified.

This global index is a garage usability feature. It is not a claim that every car in the world has been implemented or tested.
