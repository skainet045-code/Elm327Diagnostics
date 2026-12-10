# Third-party automotive references and license review

TORQMAX OBD uses its own Kotlin transport, serialized ELM command channel, OBD-II parsers and Compose UI. The projects below were reviewed as feature and protocol references. No application source files from these repositories have been copied into TORQMAX by this review.

| Project | License / data status | Decision |
|---|---|---|
| [kotlin-obd-api](https://github.com/eltonvs/kotlin-obd-api) | Apache-2.0; Kotlin/JVM OBD command and parsing API | Do not add as a runtime dependency yet: it overlaps the existing ElmProtocol, ObdParser, and transports. Revisit only for a clearly isolated missing capability and after API/version verification. |
| [AndrOBD](https://github.com/fr3ts0n/AndrOBD) | GPL-3.0 | Feature reference only. Do not copy source into the MIT-licensed TORQMAX repository unless the product license strategy is deliberately changed and reviewed. |
| [OpenOBD](https://github.com/Foadsf/OpenOBD) | GPL-3.0 | Feature reference only. Do not copy source into this MIT-licensed project. |
| [Wal33D/dtc-database](https://github.com/Wal33D/dtc-database) | MIT code/data license stated by repository; dataset description provenance is not documented | Not imported. A permissive repository license alone does not establish the provenance or redistribution rights of every underlying description. |
| [driveforgelabs/vehicle-db](https://github.com/driveforgelabs/vehicle-db) | MIT; includes third-party DTC rows imported from Wal33D with an explicitly documented provenance gap | Reviewed but not imported. Manufacturer-specific datasets and copied descriptions need independent source review; do not ship them as verified OEM data. |
| [usb-serial-for-android](https://github.com/mik3y/usb-serial-for-android) | Existing project dependency | Already integrated as the USB serial transport; do not add a duplicate serial library. |

## Engineering rules

- Preserve the repository's MIT license unless the owner explicitly chooses another license after review.
- Keep third-party source code, data, and documentation attribution separate.
- A library's license does not automatically grant rights to the datasets it packages.
- Do not scrape, mirror, or redistribute proprietary ECU definitions, calibration files, OEM diagnostic databases, security access keys, or service procedures.
- Manufacturer-specific DTC descriptions and ECU profiles must have a traceable public source or independently documented physical test evidence.
- Every imported DTC row should retain code, make, description, provenance, source version, and review status.
- Do not represent a generic ELM327 link as proof of ABS/SRS/TCM/BCM, UDS, DoIP, J1939, programming, or bidirectional test support.
- Evaluate dependencies for maintenance, Android/Kotlin compatibility, transitive dependencies, license, security advisories, APK size, and actual feature gap before adding them.

## Sources consulted

- [AndrOBD README and GPL-3.0 license](https://github.com/fr3ts0n/AndrOBD)
- [OpenOBD README and GPL-3.0 license](https://github.com/Foadsf/OpenOBD)
- [kotlin-obd-api README and Apache-2.0 license](https://github.com/eltonvs/kotlin-obd-api)
- [Wal33D DTC database](https://github.com/Wal33D/dtc-database)
- [vehicle-db legal notes](https://github.com/driveforgelabs/vehicle-db/blob/main/LEGAL.md)
- [vehicle-db third-party notices](https://github.com/driveforgelabs/vehicle-db/blob/main/THIRD_PARTY_NOTICES.md)
- [USB Serial for Android](https://github.com/mik3y/usb-serial-for-android)