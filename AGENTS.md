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
