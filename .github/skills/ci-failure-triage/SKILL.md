---
name: ci-failure-triage
description: Use when a GitHub Actions workflow, Gradle build, Kotlin compilation, unit test, Compose instrumentation test, or Android emulator job fails.
---

# Android CI failure triage

1. Identify the exact workflow run, commit SHA, job, and failed step.
2. Read the complete job log and locate the first actionable error; later errors may be cascades.
3. Classify the failure: workflow/YAML, dependency resolution, Gradle configuration, Kotlin compilation, unit test, Android instrumentation, emulator startup, artifact upload, or external infrastructure.
4. For Kotlin errors, inspect the exact source lines and surrounding syntax before editing. Do not rely on stale line numbers from older commits.
5. Make the smallest fix and preserve the intent of tests. Never suppress compiler diagnostics or remove meaningful assertions to obtain a green run.
6. Re-run the relevant local/CI task and inspect the new run tied to the fix commit.
7. Report the commit, run URL, final conclusion, failed/skipped steps, and any remaining hardware validation gap.
8. Do not describe queued or in-progress runs as successful.
