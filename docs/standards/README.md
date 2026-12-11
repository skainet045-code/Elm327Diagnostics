# OBD-II / EOBD / UDS standards library

**Snapshot date:** 2026-12-11  
**Repository:** `Elm327Diagnostics`

This directory is a standards research and engineering reference library. It separates:
1. official legal/regulatory texts that can be accessed without purchasing an SAE/ISO standard;
2. publisher catalogue records and licensed standards that must be obtained from the rights holder;
3. original engineering notes, implementation mappings and test plans written for this project.

## Important rights notice

Permission from the project owner does not grant permission to reproduce material owned by SAE International, ISO, CEN, national standards bodies, vehicle manufacturers or other third parties. Full copyrighted standards, paywalled previews, digital annexes and licensed DTC databases are **not copied into this repository** unless a separate redistribution licence is documented.

The public catalogue records linked below identify documents and summarize their publicly stated scope. Project-authored notes are original summaries, not substitutes for normative text. Government legislation is linked to its official publication source; check the source's terms and legal status before mirroring a file.

## Contents

- [Standards and regulatory source registry](REGISTRY.md)
- [Machine-readable standards registry](standards.yaml)
- [Acquisition and mirroring log](ACQUISITION_LOG.md)
- [Protocol and document dependency map](PROTOCOL_MAP.md)
- [Elm327Diagnostics implementation/compliance matrix](FEATURE_MATRIX.md)
- [Verification and conformance test plan](VERIFICATION_PLAN.md)
- [Standards-to-engineering implementation roadmap](IMPLEMENTATION_ROADMAP.md)
- [Candidate legacy OBD over CAN profile](PROFILE_LEGACY_OBD_CAN.md)
- [Test evidence map](TEST_EVIDENCE_MAP.md)
- [UDS NRC 0x78 response lifecycle design](UDS_PENDING_RESPONSE_DESIGN.md)
- [Glossary](GLOSSARY.md)
- [Unified engineering reference library (OBD-II / UDS / J1939)](../../library/README.md)
- [OBD-II reference datasets](../../library/obd2/README.md)
- [UDS negative-response catalogue](../../library/uds/negative-response-codes.json)
- [J1939 diagnostic messages and FMI catalogue](../../library/j1939/diagnostic-messages.json)

## Library rules

- Every entry must have an exact designation, edition/year when verified, status and official publisher/regulator URL.
- “Current” is used only when the publisher's catalogue explicitly says so. A publication date alone does not establish current status.
- Drafts and committee projects are marked **under development**, never treated as published requirements.
- SAE/ISO standards and digital annexes remain licensed content unless the publisher explicitly grants redistribution rights.
- Regulatory requirements are jurisdiction- and vehicle/model-year-specific. A generic OBD-II scan tool is not automatically compliant with every regional or OEM diagnostic requirement.
- Implementation status in this repository is not a declaration of vehicle type-approval or regulatory certification.

## Acquisition status

No proprietary SAE or ISO full-text document is intentionally stored in this directory. The registry links to official publisher pages and identifies public government sources. Add a PDF only after verifying the exact document, source authenticity, licence/redistribution terms and checksum. Record those facts in the registry and commit history.

## Review cadence

Review publisher catalogue status and regulatory amendments at least quarterly, and before each release that claims standards or regional compliance.
