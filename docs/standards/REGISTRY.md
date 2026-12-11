# OBD standards and regulation registry

**Status snapshot:** 2026-12-11. Publisher catalogue pages can change; re-check before implementation or release.

Legend:
- **Publisher page** — official catalogue record; the full text is generally licensed/purchased.
- **Official public text** — government/intergovernmental legal text publicly accessible at the cited source.
- **Edition verified** — edition/status explicitly visible in the official catalogue at research time.
- **Needs verification** — exact current edition or amendment set not confirmed; do not silently assume one.

## 1. Emissions-related OBD core

| Designation | Scope / engineering role | Edition/status verified | Official source / access |
|---|---|---|---|
| ISO 15031-1 | General information and use-case definition for emissions-related diagnostics | Series part; exact current edition not confirmed in this pass | [ISO catalogue search](https://www.iso.org/search.html?q=ISO%2015031-1) — publisher page |
| ISO 15031-2 | Terms, definitions, abbreviations and acronyms | ISO 15031-2:2010 was reconfirmed in ISO Update 2026-11 | [ISO catalogue search](https://www.iso.org/search.html?q=ISO%2015031-2) — publisher page |
| ISO 15031-3 | Diagnostic connector and associated electrical circuits/pin use | 2023, edition 3, published | [ISO 15031-3:2023](https://www.iso.org/standard/84210.html) — publisher page |
| ISO 15031-4 | External test equipment requirements; based on SAE J1978 | ISO OBP record identifies edition 2; verify current lifecycle before release | [ISO OBP record](https://www.iso.org/obp/ui?_escaped_fragment_=iso%3Astd%3Aiso%3A15031%3A-4%3Aed-2%3Av1%3Aen) — licensed text/preview |
| ISO 15031-5 | Emissions-related diagnostic services, message formats, request/response behavior and timing | 2015, edition 3; ISO review closed 2026-09-03 and confirmed 2026-10-20 | [ISO 15031-5:2015](https://www.iso.org/standard/66368.html) — publisher page |
| ISO 15031-6 | Standardized DTC format/rules; references SAE J2012-DA for code content | 2015, edition 3; catalogue says confirmed/current in 2026 | [ISO 15031-6:2015](https://www.iso.org/standard/66369.html) — publisher page |
| ISO 15031-7 | Data-link security for emissions-related diagnostics | Exact current edition not confirmed in this pass | [ISO catalogue search](https://www.iso.org/search.html?q=ISO%2015031-7) — publisher page |
| SAE J1979 | E/E diagnostic test modes (legacy/first-generation OBD services) | Edition must be selected by applicable regulation/model year; do not infer one universal current edition | [SAE Mobilus OBD topic](https://saemobilus.sae.org/topics/electrical-electronics-and-avionics/on-board-diagnostics-obd) — publisher catalogue |
| SAE J1979-DA | Digital Annex for standardized data identifiers and definitions | Licensed digital annex; revision/status must be checked at publisher | [SAE Mobilus OBD topic](https://saemobilus.sae.org/topics/electrical-electronics-and-avionics/on-board-diagnostics-obd) — licensed content |
| SAE J1979-2 | E/E Diagnostic Test Modes: OBDonUDS | SAE catalogue surfaced 2026-04 revision as Current | [SAE Mobilus OBD topic](https://saemobilus.sae.org/topics/electrical-electronics-and-avionics/on-board-diagnostics-obd) — licensed standard |
| SAE J1979-3 | ZEVonUDS | Exact current revision not verified in this pass | [SAE Mobilus OBD topic](https://saemobilus.sae.org/topics/electrical-electronics-and-avionics/on-board-diagnostics-obd) — publisher catalogue |

ISO 15031-5 states that its services cover regulated emissions-related diagnostic data and that applicability depends on the specific vehicle, engine, model year and region. It also references SAE J1979-DA for PID/OBDMID/TID/INFOTYPE definitions. This is why a generic PID list must not be treated as universally supported.

## 2. DTC and connector standards

| Designation | Scope / engineering role | Edition/status verified | Official source / access |
|---|---|---|---|
| ISO 15031-6:2015 | DTC format, standardized DTC rules and failure-type conventions | Edition 3; confirmed in 2026 | [ISO record](https://www.iso.org/standard/66369.html) — licensed |
| SAE J2012 | Diagnostic Trouble Code Definitions; standardized and manufacturer-reserved ranges | J2012_202509, revised 2025-09-01 | [SAE J2012_202509](https://saemobilus.sae.org/standards/j2012_202509-diagnostic-trouble-code-definitions) — licensed |
| SAE J2012-DA | Digital Annex containing standardized DTCs, text descriptors and failure types | Licensed digital annex; current revision to verify with SAE | [SAE Mobilus OBD topic](https://saemobilus.sae.org/topics/electrical-electronics-and-avionics/on-board-diagnostics-obd) |
| SAE J1962 | Diagnostic connector and physical pin assignment | Referenced by ISO 15031-3:2023; exact SAE revision to verify | [SAE Mobilus](https://saemobilus.sae.org/) — publisher catalogue |
| SAE J1978-1 | First-generation OBD-II scan-tool functions and protocol determination across J1979/J1979-2/J1979-3 | J1978-1_202604, revised 2026-04-20 | [SAE J1978-1_202604](https://saemobilus.sae.org/standards/j1978-1_202604-obd-ii-scan-tool-first-generation-protocols) — licensed |
| SAE J1978-2 | Second-generation scan-tool functions for OBDonUDS and ZEVonUDS | J1978-2_202512, revised 2025-12-10 | [SAE J1978-2_202512](https://saemobilus.sae.org/standards/j1978-2_202512-obd-ii-scan-tool-second-generation-protocols) — licensed |
| ISO 15031-3:2023 | Standardized diagnostic connector; technically equivalent to SAE J1962 with identified differences | Edition 3, published 2023 | [ISO record](https://www.iso.org/standard/84210.html) — licensed |

## 3. Physical/data-link and transport protocols

| Designation | Scope / engineering role | Edition/status verified | Official source / access |
|---|---|---|---|
| ISO 9141-2 | Legacy K-Line diagnostic communication requirements | 1994 edition 1, one amendment; catalogue says confirmed/current in 2026 | [ISO 9141-2:1994](https://www.iso.org/standard/16738.html) — licensed |
| ISO 14230-2 | K-Line (DoK-Line) data-link layer | 2013 edition referenced by ISO material; verify lifecycle | [ISO catalogue search](https://www.iso.org/search.html?q=ISO%2014230-2) — publisher page |
| ISO 14230-4 | KWP2000 requirements for emissions-related systems | 2000 edition 1; catalogue says reviewed/confirmed in 2026 | [ISO 14230-4:2000](https://www.iso.org/standard/28826.html) — licensed |
| SAE J1850 | Class B vehicle data communications; VPW/PWM physical implementations | SAE J1850_200606 record is reaffirmed; publisher history shows J1850_202212 stabilization | [SAE J1850 record](https://saemobilus.sae.org/standards/j1850_200606-class-b-data-communications-network-interface) — licensed |
| ISO 15765-2 | DoCAN transport protocol and network layer services; ISO-TP segmentation/reassembly | 2024 edition 4 published; ISO/CD 15765-2 edition 5 is under development | [ISO 15765-2:2024](https://www.iso.org/standard/84211.html), [next draft project](https://www.iso.org/standard/94385.html) — licensed |
| ISO 15765-4 | DoCAN requirements for emissions-related systems (OBD over CAN) | 2021 edition 4 remains published but ISO lifecycle records review outcome “to be revised” on 2026-12-03; Amendment 1 is under development. Do not treat 2021 as a fresh confirmation | [ISO 15765-4:2021](https://www.iso.org/standard/78384.html) — licensed |
| ISO 11898-1/-2 | CAN data-link and physical-layer foundations | Exact editions applicable to each vehicle/protocol profile must be checked | [ISO catalogue search](https://www.iso.org/search.html?q=ISO%2011898) — licensed |

## 4. UDS and adjacent diagnostic families

| Designation | Scope / engineering role | Edition/status verified | Official source / access |
|---|---|---|---|
| ISO 14229-1 | UDS application-layer services | 2026 edition 4 published (2026-06) | [ISO 14229-1:2026](https://www.iso.org/standard/87962.html) — licensed |
| ISO 14229-2 | UDS session-layer services and transport-independent service primitives | 2021 edition 2 published | [ISO 14229-2:2021](https://www.iso.org/standard/77322.html) — licensed |
| ISO 14229 family | Additional UDS parts cover data link, network and implementation topics | Enumerate only parts actually used; verify each edition individually | [ISO catalogue search](https://www.iso.org/search.html?q=ISO%2014229) |
| SAE J1699/3 | Vehicle-side test cases for first-generation SAE J1979/ISO 15031-5 communication | J1699/3_202608 listed Current, 2026-08-15 | [SAE OBD topic](https://saemobilus.sae.org/topics/electrical-electronics-and-avionics/on-board-diagnostics-obd) — licensed |
| SAE J1699/5 | Vehicle-side test cases for OBDonUDS/ZEVonUDS | J1699/5_202607 listed Current, 2026-07-23; scope notes that a successful test is not proof of full standard compliance | [SAE OBD topic](https://saemobilus.sae.org/topics/electrical-electronics-and-avionics/on-board-diagnostics-obd) — licensed |
| SAE J1939-21 | Data link layer for J1939 networks | Exact current edition not confirmed in this pass | [SAE Mobilus](https://saemobilus.sae.org/) — publisher catalogue |
| SAE J1939-73 | Application-layer diagnostics (including DM messages) | Exact current edition not confirmed in this pass | [SAE Mobilus](https://saemobilus.sae.org/) — publisher catalogue |
| SAE J1939-81 | Network management | US CFR references an incorporated edition; not sufficient to establish latest SAE edition | [SAE Mobilus](https://saemobilus.sae.org/) — publisher catalogue |
| ISO 27145 series | Worldwide harmonized OBD (WWH-OBD) | Relevant adjacent standard family; editions to verify per part | [ISO catalogue search](https://www.iso.org/search.html?q=ISO%2027145) |
| UN GTR No. 5 | Technical requirements for WWH-OBD for road vehicles | Official UNECE page lists base text, corrigendum and amendment; verify amendment applicability before implementation | [UNECE GTR catalogue](https://unece.org/transport/standards/transport/vehicle-regulations-wp29/global-technical-regulations-gtrs) — public intergovernmental documents |

**Important separation:** legislated emissions OBD (ISO 15031 / SAE J1979), UDS (ISO 14229) and heavy-duty J1939 diagnostics are related but not interchangeable. UDS service availability, security access and OEM DIDs are not implied by generic OBD-II support.

## 5. Public regulations and official legal texts

| Jurisdiction/source | Why it matters | Access |
|---|---|---|
| UNECE Regulation No. 83 | Vehicle emissions/type-approval requirements and OBD provisions in the relevant annexes | **2026/1086** publication in OJ L, 29 May 2026, incorporating 09 series text; EUR-Lex says entry into force is pending/unknown and points to UNECE status record. The original UNECE text is legally authentic. [EUR-Lex 2026/1086](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:42026X1086), [UN Treaty depositary notice](https://treaties.un.org/doc/Publication/CN/2026/CN.415.2026-Eng.pdf), [older 2015/1038 text](https://eur-lex.europa.eu/eli/reg/2015/83/oj/eng) — official public legal text; do not treat 2015 edition as current without amendments |
| EU Regulation (EC) No 715/2007 | Euro 5/6 light-duty emissions framework and access to repair/maintenance information | [EUR-Lex](https://eur-lex.europa.eu/eli/reg/2007/715/oj/eng) — official public legal text |
| Commission Regulation (EU) 2017/1151 | Detailed Euro 5/6 type-approval and OBD provisions; Annex XI | Consolidated text identified as **02017R1151-20260813** in the version history as of 2026-11-22; Annex XI is the OBD section. Use EUR-Lex Official Journal acts and the applicable consolidated version; a consolidation is a documentation aid, not the authentic act. [EUR-Lex base act](https://eur-lex.europa.eu/eli/reg/2017/1151/oj/eng), [Annex XI reading / version history](https://regelex.com/legislation/32017R1151/anx_XI) — official base act and secondary version navigator |
| US 40 CFR Part 86 | US vehicle emissions and OBD requirements; incorporated-by-reference SAE documents | 2025 CFR annual edition is publicly available; §86.1806-27 references ISO 15765-4:2005, SAE J1939, SAE J1979 and SAE J1978 for specified requirements. The incorporated dated editions matter independently of newer publisher revisions. [GovInfo 2025 Part 86](https://www.govinfo.gov/content/pkg/CFR-2025-title40-vol22/xhtml/CFR-2025-title40-vol22-part86.html) — official public government publication |
| US 40 CFR Part 1036 | Heavy-duty engine emissions and OBD diagnostic controls | [GovInfo 2024 CFR, Title 40, Vol. 36](https://www.govinfo.gov/content/pkg/CFR-2024-title40-vol36/xhtml/CFR-2024-title40-vol36-chapI.html) — official public government publication |
| California CARB OBD II | California-specific OBD II and enforcement rules (13 CCR §§1968.2/1968.5 and related rules) | CARB directs users to the latest OAL-approved versions in the Barclays Official California Code of Regulations. The page also lists 2021/2022 amendments and data-record reporting material for SAE J1979-2. [CARB OBD II regulations and rulemaking](https://ww2.arb.ca.gov/resources/documents/obd-ii-regulations-and-rulemaking), [CARB LEV regulations page with clean §§1968.2/1968.5 versions](https://ww2.arb.ca.gov/our-work/programs/advanced-clean-cars-program/lev-program/low-emission-vehicle-regulations-test) — official regulator pages |

### Legal-source caution

A government regulation may incorporate a specific dated SAE edition by reference. That incorporated edition can remain legally relevant even when SAE has since published a newer edition. Always record both (a) the standard's current publisher edition and (b) the exact edition incorporated by the applicable regulation.

## 6. Acquisition and mirroring log

At this snapshot:
- SAE/ISO publisher pages and abstracts are linked; no complete proprietary standards have been copied.
- Government legal texts are linked at official/public repositories. A future mirror must record the exact downloaded URL, publication/version date, terms of use, checksum and file format.
- No third-party PDF is accepted solely because it appears on a forum, file-sharing site, mirror or search result.
- Digital annexes (SAE J1979-DA/J2012-DA), DTC databases and OEM-specific diagnostic datasets require separate licence review.


## 7. December 2026 regulatory update

- **UN Regulation No. 83:** EUR-Lex published document 2026/1086 on 2026-05-29, incorporating the 09 series of amendments. Its EUR-Lex record explicitly says the entry-into-force date is unknown/pending notification and that only the original UN/ECE texts have legal effect under international public law. The UN depositary notice CN.415.2026 confirms the amendment notification process. Do not mark the 09 series effective for a particular contracting party without checking the current UNECE status document.
- **EU 2017/1151:** the Annex XI OBD material has changed over time. A version navigator identifies consolidated text 02017R1151-20260813 as the latest dated text available in its 2026-11-22 view. Verify the Official Journal acts and applicability dates before relying on any consolidated wording.
- **US Part 86:** the 2025 annual CFR text explicitly names dated incorporated protocol/tool references. For legal compliance, the incorporated edition in the regulation is not interchangeable with the latest commercial SAE/ISO catalogue edition.
- **CARB:** the regulator's own OBD landing page points to the latest OAL-approved sections 1968.2 and 1968.5, and separately lists historical rulemaking packages. Use the clean current regulation text for a compliance analysis, not a redline excerpt alone.


## 8. December 2026 diagnostic-tool and access update

- **SAE J1978-1_202604:** SAE's catalogue identifies a revision dated 2026-04-20. Its scope covers first-generation OBD-II scan-tool functions and automatic protocol determination for SAE J1979, J1979-2 and J1979-3 content.
- **SAE J1978-2_202512:** revised 2025-12-10; covers scan-tool functions for second-generation protocols defined by SAE J1979-2 and J1979-3. These are licensed publisher documents, not repository downloads.
- **UN GTR No. 5 (WWH-OBD):** UNECE provides the base text plus corrigendum and amendment, with English, French and Russian versions. The landing page is a document index; track each amendment separately and check the applicable legal status for the target jurisdiction.
- **Commission Delegated Regulation (EU) 2026/699:** published in the Official Journal on 2026-06-03 and in force since 2026-06-23; amends Annex X to Regulation (EU) 2018/858 on standardized access to vehicle OBD and repair/maintenance information, including secure access requirements. This is a regulatory access/RMI source, not a replacement for the OBD service specifications.



## 9. Lifecycle corrections and conformance test references

- **ISO 15031-5:2015:** the ISO catalogue lifecycle shows systematic review closed 2026-09-03 and the edition confirmed 2026-10-20. The 2015 edition remains the published edition in the catalogue snapshot.
- **ISO 15765-4:2021:** the review closed 2026-12-03 with the outcome “to be revised”; Amendment 1 is under development. The 2021 text remains published, but must not be described as newly confirmed/current without qualification. Monitor the amendment project and perform an impact review when it publishes.
- **ISO 15031-2:2010:** included in ISO Update 2026-11 as reconfirmed.
- **SAE J1699/3_202608:** SAE catalogue lists it as Current (2026-08-15) for vehicle-side test cases associated with first-generation J1979/ISO 15031-5 communications.
- **SAE J1699/5_202607:** SAE catalogue lists it as Current (2026-07-23) for J1979-2/J1979-3 UDS-based vehicle tests. SAE explicitly cautions that passing the suite does not assure complete compliance with every aspect of J1979-2/J1979-3. Use it as a vehicle-side reference, not as a substitute for scan-tool conformance evidence.

