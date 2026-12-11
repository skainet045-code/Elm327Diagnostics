---
name: android-ci-triage
description: Root-cause workflow for Android Gradle, lint, unit, instrumentation, emulator, CodeQL, and dependency-review failures.
---

# Android CI Triage

1. Identify the exact commit SHA and workflow run; never mix logs from different commits.
2. Inspect job and step summaries; find the earliest failed step, not the final cascade.
3. Classify failure: source compile, unit test, lint, instrumentation compile, emulator boot, UI assertion, dependency validation, CodeQL, or infrastructure.
4. Retrieve only the relevant log section and test report; capture exact test name, assertion, and stack trace.
5. Reproduce with the narrowest deterministic task where possible.
6. Fix the root cause and add a regression test when behavior is involved.
7. Do not silence lint, skip tests, relax assertions, or add blind retries to force green CI.
8. Push related edits together to avoid canceling in-flight runs through workflow concurrency.
9. Verify the final run is completed successfully on the final commit SHA; CodeQL and Android CI are separate checks.
10. State what emulator CI cannot prove, especially Bluetooth/USB/Wi-Fi adapter behavior and actual vehicle ECU compatibility.
