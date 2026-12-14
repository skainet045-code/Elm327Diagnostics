# ELM327 adapter self-test and support reporting

**Goal:** Add a safe, user-facing adapter compatibility check, K-Line guidance, and one-tap developer log sharing to АВТОСКАН РФ.

**Architecture:** Extend the existing serialized adapter diagnostics in `MainViewModel`; use a pure domain classifier for testable verdicts. Keep protocol probing in one atomic command sequence and restore the previously negotiated protocol in cleanup. Compose screens display/copy the result and share a privacy-redacted support report through Android's standard text chooser.

**Files:** `domain/ElmAdapterCompatibilityClassifier.kt` and unit test; `MainViewModel.kt`; `ToolsScreen.kt`; `HomeScreen.kt`; `ElmScreen.kt`; `LogScreen.kt`.

**Safety and accuracy:** AT command responses are self-reported capability signals, not proof of a genuine PIC18F25K80 or universal vehicle compatibility. Never disconnect the transport. Always restore the negotiated protocol after the ATSP5 probe. Share the existing bounded, redacted log rather than exposing VIN/IP/MAC.

**Verification:** Unit tests cover v1.5, rejected ATAL, rejected ATPPS, reported v2.1, and unknown adapter identity. Run `./gradlew :app:assembleDebug :app:testDebugUnitTest`; verify the resulting GitHub Actions run before reporting success.
