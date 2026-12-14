# Repository engineering rules

## Product specialization — АВТОСКАН РФ
- Display name: **АВТОСКАН РФ**. Subtitle: **Диагностика ВАЗ / ГАЗ / УАЗ**. Preserve the existing `applicationId` during branding changes.
- АВТОСКАН РФ is a professional automotive diagnostic scanner specialized 100% for the Russian automotive industry: VAZ/Lada passenger cars, GAZ and UAZ passenger/commercial vehicles.
- Product UI, navigation, vehicle/ECU catalogs, examples and validation priorities must focus on domestic makes and their verified ECU families. Do not expose foreign-make catalogues or generic truck-diagnostic modules in the user-facing app.
- Factory-specific KWP2000 and CAN diagnostics are the primary product path. Standard OBD-II Modes 01/02/03/04/09 remain an available baseline for supported modern Lada and other compatible domestic vehicles; OBD-II must not displace factory ECU diagnostics.
- ISO-TP is an internal transport layer only for supported domestic CAN ECUs. Do not expose an ISO-TP laboratory or generic protocol playground in product navigation.
- SAE J1939 is outside product scope and must not appear in the user-facing UI. Do not add J1939 features without a new explicit product-direction change.
- Supported ECU names in a selector are candidates, not compatibility claims. A procedure is available only when the exact ECU/protocol/profile and adapter capability are confirmed.
- Never claim 100% vehicle coverage based on a catalogue. State verified year/engine/ECU/adapter combinations honestly.
- Android app: Kotlin, Jetpack Compose, Material 3, min API 26, compile/target API 36, JDK 17.
- Keep the Russian-first product experience and Nightshift — Dark Performance visual language consistent.
- Read README.md and relevant docs before making architectural or product changes.

## Russian OEM diagnostics
- Prioritize verified VAZ/Lada, GAZ and UAZ ECU profiles, factory KWP2000 sessions, domestic CAN transport, ECU passport/identification, live data, DTC and supported service functions.
- Keep OBD-II generic services as a secondary compatibility layer. Do not run generic background polling while a factory KWP2000/UDS session owns the adapter.
- Vehicle/ECU selection must distinguish VAZ/Lada, GAZ and UAZ and show only the ECU families relevant to the selected make. Auto-detection is evidence-based: KWP passport 21 80 and UDS DIDs F190/F187 may be queried only under the matching confirmed protocol/session.
- Do not guess ECU headers, KWP addresses, CAN IDs, DID layouts, parameter offsets, scaling, actuator commands or adaptation sequences. Unverified definitions stay explicitly unimplemented.
- M74 21 01 parsing must preserve the supplied 60-byte reference vector exactly; the supplied vector is 120 hex characters (60 bytes), not 62. The byte table must use the actual response length and never pad invented bytes.
- Keep actuator tests, adaptation resets, coding and write operations unavailable until an exact ECU-specific command sequence, recovery behavior, safety confirmation and regression tests are reviewed.

## Protected diagnostic behavior
- Treat ELM327 transport, command serialization, ECU initialization, support-bitmap discovery, PID parsing/polling, and DTC handling as safety- and correctness-critical.
- Do not change protocol semantics, command order, timeouts, parser formulas, PID scaling, ECU response handling, or DTC meaning as incidental cleanup.
- Before changing diagnostic behavior, trace the complete call path and add/update focused tests for normal, malformed, timeout, NO DATA, BUS INIT ERROR, and disconnected cases where relevant.
- Never invent vehicle-specific support. Generic OBD-II limitations must remain explicit.
- Do not add code-clearing, actuator-control, or write-mode commands without an explicit product requirement and a separate safety review.
- Never imply that an empty DTC response proves the vehicle is fault-free.

## Android and Compose
- Keep UI state in the established ViewModel/state flow architecture; do not introduce duplicate sources of truth.
- Preserve navigation semantics and stable test tags. Update UI tests when intentional visible labels or navigation change.
- Use accessible touch targets, clear loading/empty/error states, and avoid blocking the main thread.
- Keep Nightshift colors, typography, spacing, card surfaces, and warning/telemetry color meanings consistent.

## Changes and verification
- Make the smallest coherent change. Avoid unrelated refactors and dependency upgrades.
- Inspect existing Gradle, workflows, and tests before changing build configuration.
- Run or preserve CI commands: `./gradlew :app:assembleDebug :app:testDebugUnitTest` and emulator `gradle :app:connectedDebugAndroidTest`.
- Do not claim a build or test passed unless its actual result is available.
- For failures, identify the first actionable compiler/test error from logs; do not guess from a summary.
- Do not add third-party dependencies, MCP servers, secrets, or permissions without a concrete need.
- Never commit credentials, signing keys, API tokens, local.properties, or machine-specific files.
- Document user-visible behavior and compatibility limitations in Russian-first language where appropriate.


## Mandatory review workflow
- For every non-trivial task, first identify the user-visible contract, root cause, affected layers, and regression tests.
- Use focused tests first, then full Android CI and CodeQL. Verify the final checks on the final commit SHA.
- Never weaken assertions, suppress findings, or add blind retries to manufacture a green build.
- For UI navigation, assert destination content is actually visible after the tap; merely existing in the composition is insufficient.
- For summary metrics and counts, verify the action lands on the correct section and scrolls it into view.

## Connection and data integrity
- Keep adapter connection, ECU link, supported PID, and reading freshness as separate states.
- Preserve Mode 03 stored, Mode 07 pending, and Mode 0A permanent DTC semantics.
- Do not turn missing/unsupported data into zero or fabricate vehicle telemetry, DTCs, readiness, or ECU status.
- Treat NO DATA, UNABLE TO CONNECT, BUS INIT ERROR, malformed responses, negative responses, timeouts, and stale values as distinct conditions.
- Do not add ECU writes, actuator tests, service routines, or DTC clearing without explicit user authorization and a documented safety review.

## Privacy and supply chain
- Keep VIN, ECU/adapter identifiers, DTCs, telemetry, and session records local by default.
- Do not add analytics, cloud sync, crash-reporting SDKs, or third-party uploads without explicit product approval.
- Minimize Android and GitHub Actions permissions; protect signing material and secrets.
- Pin new third-party GitHub Actions to immutable commit SHAs where practical and review their provenance.

## Completion reporting
- State exact commit SHA, CI run status, and checks not run.
- Separate emulator verification from physical ELM327/vehicle validation. Never claim real-hardware compatibility from CI alone.

## Autonomous Execution & Autopilot Rules

1. **Full-autopilot execution:** Complete the full scope of the assigned task in one continuous work pass whenever the available tools and permissions allow. Do not stop at progress reports, ask avoidable clarification questions, or wait for a “Continue” command. If a genuine blocker, missing authorization, safety boundary, or unavailable capability prevents completion, state that blocker precisely and continue with all independent safe work.
2. **No placeholders or dead ends:** Do not leave TODOs, empty click handlers (`onClick = {}`), mock buttons without working behavior, or disconnected navigation destinations. Every added feature must be wired through its UI and business-logic path. If a feature cannot safely or truthfully be completed, keep it explicitly unavailable with a clear explanation rather than presenting a nonfunctional control.
3. **Mandatory self-verification cycle:** Before the final report, run the following commands in a terminal when a repository terminal/build environment is available:
   - If the PID catalog was changed: `python scripts/generate_pid_asset.py`
   - `./gradlew :app:assembleDebug :app:testDebugUnitTest`
   If compilation or tests fail, inspect the actionable error/stack trace, fix the root cause, and rerun the checks. Do not report a green status unless the commands actually pass. If a terminal is unavailable, use the repository's configured CI workflow and verify the completed run on the final commit SHA; explicitly report any checks that could not be run.
4. **Concise final report:** Once the task is complete, provide only a short list of changed files and the verified build/test status, including any checks not run or remaining blockers.


## Mandatory rules for every future task

1. **Small, precise changes:** Modify only files directly required by the current task. Do not rewrite neighboring modules, perform opportunistic refactors, or change unrelated behavior unless explicitly requested.
2. **No hidden UI functionality:** Never hide or gate implemented screens, tabs, buttons, or sensors behind `isVerified`, `isDebug`, or placeholder/stub conditions. Implemented functionality must remain discoverable and accessible in the UI. Represent unavailable, unverified, loading, or unsupported data with explicit status/empty/error states; do not fabricate readings or claim unsupported functionality works.
3. **KWP2000 / M74 protocol isolation:** Never mix background standard OBD-II polling with an active M74 session (including `10 81` / `21 01` exchanges). Keep session ownership and command sequencing isolated so background polling cannot interleave with M74 traffic. Before parsing ELM327 hexadecimal responses, remove the `BUSINIT:OK` prefix wherever present and strip whitespace; then validate and parse the remaining hex payload. Preserve distinct error and negative-response handling.
4. **Required build and unit-test check:** Before completing every task, run exactly `./gradlew :app:assembleDebug :app:testDebugUnitTest`. Fix compilation and test failures before reporting completion, then rerun the command. Never claim success without an actual successful result. If the terminal/build environment is unavailable, report that explicitly and use CI on the final commit as a fallback; do not represent CI as having run the local command.
5. **Concise completion report:** Report only (a) the list of changed files, (b) the actual build/test status and any checks not run, and (c) where in the UI the functionality was added or changed, when applicable.


## Branch and scope discipline
- Do not create extra branches or pull requests on top of unmerged work. Continue in the existing task branch/PR when appropriate; otherwise stop and report the dependency/blocker rather than stacking changes.
- Keep the patch limited to files directly required by the task. Do not pull unrelated work from other unmerged PRs into the current branch.
- Do not finish a coding task until `./gradlew :app:assembleDebug :app:testDebugUnitTest` completes successfully. If the command cannot be run in the available environment, report the exact blocker and do not claim completion.
- Final response: only the changed-file list and actual build/test status.


## Release UI discoverability
- Never gate an implemented screen, tab, sensor or read-only feature behind `isVerified`, `isDebug` or a placeholder flag. Keep it visible and explain its capability status.
- Unsupported write/actuator operations must not be made executable without exact ECU-specific procedures and safety review.
- Required pre-completion minimum: `./gradlew :app:assembleDebug :app:testDebugUnitTest`. Release gate: `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.

- This repository currently has no `gradlew` or wrapper JAR. Until an official wrapper is committed, CI must provision Gradle 9.9.4 and run equivalent `gradle` tasks; do not claim the wrapper command ran.
