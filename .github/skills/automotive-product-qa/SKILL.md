---
name: automotive-product-qa
description: End-to-end QA checklist for the OBD diagnostics user experience, navigation, telemetry, DTC, sessions, events, and terminal.
---

# Automotive Product QA

Use for full-app reviews, user-reported UX defects, screen recordings, or navigation regressions.

1. Write down each user journey and its expected destination before editing.
2. Distinguish adapter state, ECU link state, supported PID state, and reading freshness.
3. Inspect every tab at the top, middle, and bottom; verify scroll state resets or is intentionally preserved.
4. Tap every summary metric and count; assert that the destination section is visibly in view.
5. Check every displayed telemetry row opens the correct PID detail, including secondary/optional PIDs.
6. Verify DTC counts and lists are derived from actual Mode 03/07/0A data and label the category; never fabricate a nonzero count.
7. Make session history and events explain what is recorded and what action a tap performs.
8. Treat terminal TX/RX as diagnostic evidence: preserve ordering, timestamps, command/response association, and error meaning. Do not silently hide negative ECU responses.
9. Check localization, narrow layouts, accessibility labels, and touch target size.
10. Add tests for each fixed interaction. Use emulator CI for app behavior and list separate real-hardware checks.
