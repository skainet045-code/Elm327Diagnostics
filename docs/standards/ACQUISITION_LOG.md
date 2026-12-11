# Standards acquisition log

**Snapshot:** 2026-12-11  
**Repository:** Elm327Diagnostics  
**Purpose:** distinguish verified source discovery from actual file acquisition. A catalogue link is not a downloaded document.

## Acquisition status

| Document/source | Official source | Repository state | Rights / handling |
|---|---|---|---|
| SAE J1978-1_202604 | [SAE Mobilus](https://saemobilus.sae.org/standards/j1978-1_202604-obd-ii-scan-tool-first-generation-protocols) | Metadata and scope recorded; full text not mirrored | Licensed publisher document |
| SAE J1978-2_202512 | [SAE Mobilus](https://saemobilus.sae.org/standards/j1978-2_202512-obd-ii-scan-tool-second-generation-protocols) | Metadata and scope recorded; full text not mirrored | Licensed publisher document |
| ISO 15031-3:2023 | [ISO](https://www.iso.org/standard/84210.html) | Metadata recorded; full text not mirrored | Licensed publisher document |
| UN GTR No. 5 and amendments | [UNECE GTR catalogue](https://unece.org/transport/standards/transport/vehicle-regulations-wp29/global-technical-regulations-gtrs) | Official document family located (English/French/Russian); no binary copied into this repository | Official intergovernmental source; verify reuse terms for each file before mirroring |
| UN Regulation No. 83, 2026/1086 | [EUR-Lex](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:42026X1086) | Official legal text linked; no PDF mirrored | Public legal publication; retain exact version and legal status |
| Commission Delegated Regulation (EU) 2026/699 | [EUR-Lex ELI](https://eur-lex.europa.eu/eli/reg_del/2026/699/oj/eng) | Official act linked; in force since 2026-06-23; no PDF mirrored | Official Journal text |
| US 40 CFR Part 86 (2025) | [GovInfo](https://www.govinfo.gov/content/pkg/CFR-2025-title40-vol22/xhtml/CFR-2025-title40-vol22-part86.html) | Official HTML source linked; no local copy | US government publication |
| CARB OBD II rules | [CARB regulator page](https://ww2.arb.ca.gov/resources/documents/obd-ii-regulations-and-rulemaking) | Regulator source linked; clean current text must be selected from official state code | Verify version and source terms before mirroring |

## Why there are no PDF binaries here yet

The connected repository write interface used for this work accepts UTF-8 text files, not arbitrary binary uploads. The current repository changes therefore add verified source metadata, official links and original engineering documentation; they do **not** claim that PDF files were downloaded or stored.

## Required procedure before adding a binary

1. Download from the issuing body or official legal publication site, not a third-party mirror.
2. Record the exact source URL, document identifier, edition/amendment, publication date and retrieval date.
3. Verify that the source terms permit repository redistribution. Public accessibility alone is not proof of permission.
4. Calculate and record SHA-256 for the exact downloaded file.
5. Preserve the original filename and language; do not silently replace an older edition.
6. Add a separate entry for each amendment/corrigendum and identify whether it is legally applicable.
7. For licensed ISO/SAE/OEM material, require a licence covering repository redistribution before committing the full text.

## Important distinction

“Found”, “officially linked”, “downloaded”, “licence-cleared” and “committed” are separate states. This log marks only what was actually verified in this repository session.


## December 2026 source additions

- SAE J1978-1_202604 and J1978-2_202512 verified against their respective SAE Mobilus catalogue records; metadata only, full licensed texts not mirrored.
- SAE J1699/3_202608 and J1699/5_202607 identified in SAE's OBD catalogue as current vehicle-side test references; metadata only, licensed test procedures not mirrored.
- ISO 15031-5:2015 review outcome confirmed 2026-10-20; ISO 15765-4:2021 review outcome “to be revised” on 2026-12-03 with Amendment 1 under development.
- ISO Update 2026-11 lists ISO 15031-2:2010 and ISO 27145-4:2016 as reconfirmed.
- [Candidate legacy OBD over CAN profile](PROFILE_LEGACY_OBD_CAN.md) added as original project engineering content; it is not a standard and does not claim regulatory conformance.
