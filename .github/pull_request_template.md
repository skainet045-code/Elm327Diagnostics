## Summary
<!-- What changed and why? -->

## Diagnostic and safety impact
- [ ] No change to ELM327 command sequencing, timeouts, PID formulas, DTC meaning, or ECU write behavior.
- [ ] If diagnostic behavior changed, the protocol rationale and safety review are documented.
- [ ] Empty/unsupported ECU responses are not presented as proof that the vehicle is fault-free.

## Verification
- [ ] Relevant unit tests pass.
- [ ] Relevant Android emulator/UI tests pass.
- [ ] Android lint and CodeQL results reviewed.
- [ ] Screenshots or recordings attached for visible UI changes.
- [ ] Physical adapter/vehicle testing status stated explicitly (never inferred from CI).

## Compatibility and privacy
- [ ] RU/EN/DE strings and narrow-screen layouts checked where relevant.
- [ ] No credentials, signing keys, personal vehicle data, or unnecessary telemetry added.
- [ ] Dependencies and permissions are justified.
- [ ] Documentation and reference-library provenance updated where needed.

## Reviewer notes
<!-- Risks, limitations, migration notes, or follow-up work. -->
