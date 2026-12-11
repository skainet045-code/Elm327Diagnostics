---
name: compose-regression-testing
description: Repeatable strategy for writing reliable Jetpack Compose UI regression tests in this OBD diagnostics app.
---

# Compose UI Regression Testing

Use this skill when changing Compose screens, navigation, state, scrolling, accessibility, or interaction behavior.

## Before editing
- Read the composable and its state owner, navigation model, string resources, and nearby tests.
- Identify user-visible behavior and the exact regression being prevented.
- Prefer stable semantic selectors and existing test tags over text-only selectors when labels are localized.
- Avoid tests coupled to implementation-only layout details unless layout itself is the requirement.

## Test design
- Cover the behavior, not just the existence of a composable.
- For navigation, assert the destination's meaningful content is displayed after the action.
- For scrolling, test the actual target section after switching tabs and after entering from summary/hero controls; do not assume a fixed list index proves visibility.
- For telemetry, verify the selected PID/reading and resulting detail state, not only that a row is clickable.
- For language selection, verify translated labels and restoration after navigation where relevant.
- For loading, empty, error, disconnected, unsupported-PID, and partial-data states, assert the correct distinction and recovery path.
- Keep tests deterministic: fake transports, controlled coroutine dispatchers, explicit state, and no physical adapter dependency.
- Check accessibility semantics and touch target behavior for important controls.

## Execution
- Run the focused instrumentation test first.
- Then run unit tests, lint, assembleDebug, and the emulator test suite through CI.
- Diagnose failures from the earliest causal stack trace; never add sleeps or broad retries to hide races.
- Do not assert exact dynamic timestamps or unstable status ordering.

## Acceptance
A UI change is complete only when the intended interaction is covered by a regression test and the relevant CI job passes. State clearly when emulator behavior is verified but physical-device/ELM327 hardware behavior is not.