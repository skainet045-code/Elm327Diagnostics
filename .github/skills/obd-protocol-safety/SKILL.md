---
name: obd-protocol-safety
description: Use when changing or reviewing ELM327 transports, OBD-II commands, ECU initialization, PID discovery/parsing/polling, DTC handling, or diagnostic error states.
---

# OBD-II protocol safety playbook

1. Map the full path: adapter transport → ELM327 initialization → serialized command queue → raw response normalization → OBD parser → ViewModel state → UI.
2. Identify the applicable OBD-II service/PID and verify response-byte layout, units, scaling, signedness, and support-bitmap rules against the existing implementation and reliable protocol references.
3. Preserve command serialization and transport lifecycle. Avoid concurrent command writes unless the transport explicitly supports them.
4. Define behavior for valid response, NO DATA, malformed response, timeout, disconnect, BUS INIT ERROR, and stale cached readings.
5. Do not treat missing data as zero. Do not infer engine stop or ECU sleep from silence without an explicit, tested freshness policy.
6. Keep Mode 03, 07, and 0A DTC categories distinct. An empty generic DTC list is not proof that no faults exist.
7. Do not add Mode 04 clearing, actuator tests, ECU writes, or other active commands in routine refactors.
8. Add focused deterministic tests for parser and state transitions. Include regression tests for every corrected edge case.
9. State limitations: CI cannot validate real adapter firmware, vehicle ECU compatibility, or live bus behavior.
10. Review the diff for accidental changes to formulas, supported PID lists, polling intervals, command ordering, and user-facing diagnostic claims.
