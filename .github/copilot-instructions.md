# TORQMAX OBD repository instructions

Follow the repository-wide rules in `/AGENTS.md`. This project is a Kotlin/Jetpack Compose Android OBD-II application, not a generic dashboard.

- Preserve ELM327 transport and diagnostic correctness. Treat protocol, ECU initialization, PID parsing/polling, and DTC code as protected; no opportunistic rewrites.
- Understand existing architecture and tests before editing. Prefer minimal, testable patches.
- Maintain the Russian-first Nightshift — Dark Performance interface: deep blue/graphite surfaces, cool cyan telemetry accents, amber warnings, restrained outlines, consistent spacing.
- Preserve navigation behavior and Compose test tags. Update tests alongside intentional UI changes.
- Keep generic OBD-II claims accurate; never promise manufacturer-specific coverage unless implemented and validated.
- Do not add code clearing, ECU writes, actuator tests, or risky diagnostic operations without explicit authorization and safety review.
- Do not add dependencies or modify Gradle/plugin versions unless needed and verified against the existing toolchain.
- Run unit/build checks and relevant emulator UI tests. Report exact CI status; never infer success.
- Protect secrets and signing material. Avoid broad permissions and unneeded external services.
