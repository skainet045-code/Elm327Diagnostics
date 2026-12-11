# Contributing

Thank you for helping improve Elm327Diagnostics.

## Before opening a pull request

- Keep changes focused and explain the user-visible or safety impact.
- Add or update tests for behavior changes. Prefer a failing regression test before the implementation.
- Run the relevant checks locally when possible:
  - `python scripts/generate_pid_asset.py --check`
  - `python scripts/validate_reference_library.py`
  - `gradle :app:assembleDebug :app:testDebugUnitTest`
  - `gradle :app:lintDebug`
- Do not claim physical adapter or vehicle validation unless it was actually performed and the adapter/vehicle setup is documented.
- Keep diagnostic support evidence-based. Do not invent ECU addresses, OEM service support, PID formulas, or vehicle compatibility.
- Separate generic OBD-II capabilities from OEM-enhanced, UDS, J1939, and specialized-interface capabilities.
- Do not add destructive ECU operations or safety-critical writes without a reviewed design, explicit user confirmation, and verified vehicle-specific capability gates.

## Pull requests

Describe the problem, implementation, tests run, and any known limitations. Include screenshots for UI changes when practical. Mention protocol references and trace provenance for diagnostic changes.

## Reports and data

Never commit VINs, license plates, customer logs, credentials, adapter MAC addresses, or other identifying vehicle/user data. Redact diagnostic traces before sharing them.
