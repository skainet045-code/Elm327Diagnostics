# Repository engineering rules

## Product and stack
- Android OBD-II diagnostics app: Kotlin, Jetpack Compose, Material 3, min API 26, compile/target API 36, JDK 17.
- Keep the Russian-first product experience and Nightshift — Dark Performance visual language consistent.
- Read README.md and relevant docs before making architectural or product changes.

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
- Run or preserve CI commands: `gradle :app:assembleDebug :app:testDebugUnitTest` and emulator `gradle :app:connectedDebugAndroidTest`.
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
