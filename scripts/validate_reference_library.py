#!/usr/bin/env python3
"""Validate the project's machine-readable diagnostic reference library.

This checks JSON syntax, every paired JSON Schema, manifest file references,
and selected catalogue uniqueness invariants. It does not prove protocol
correctness or independent conformance to licensed standards.
"""
from __future__ import annotations

import json
import math
import re
import sys
from pathlib import Path

from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parents[1]
LIBRARY = ROOT / "library"


def fail(message: str) -> None:
    print(f"ERROR: {message}", file=sys.stderr)


def load_json(path: Path):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except (OSError, UnicodeError, json.JSONDecodeError) as exc:
        fail(f"{path.relative_to(ROOT)}: {exc}")
        return None


def unique_values(items, key, label: str) -> bool:
    seen = set()
    duplicates = set()
    for item in items:
        value = key(item)
        if value in seen:
            duplicates.add(value)
        seen.add(value)
    if duplicates:
        fail(f"{label} contains duplicate keys: {sorted(duplicates)}")
        return False
    return True


def main() -> int:
    errors = 0
    json_files = sorted(LIBRARY.rglob("*.json"))
    documents = {}
    for path in json_files:
        value = load_json(path)
        if value is None:
            errors += 1
        else:
            documents[path] = value

    paired_schemas = 0
    for schema_path in sorted(LIBRARY.rglob("*.schema.json")):
        schema = documents.get(schema_path)
        if schema is None:
            errors += 1
            continue
        dataset_path = schema_path.with_name(schema_path.name.removesuffix(".schema.json") + ".json")
        if not dataset_path.is_file():
            fail(f"{schema_path.relative_to(ROOT)} has no paired dataset {dataset_path.relative_to(ROOT)}")
            errors += 1
            continue
        try:
            Draft202012Validator.check_schema(schema)
            validator = Draft202012Validator(schema)
            validation_errors = sorted(
                validator.iter_errors(documents[dataset_path]),
                key=lambda error: list(map(str, error.absolute_path)),
            )
            for error in validation_errors:
                location = "/".join(map(str, error.absolute_path)) or "<root>"
                fail(f"{dataset_path.relative_to(ROOT)} at {location}: {error.message}")
                errors += 1
            paired_schemas += 1
        except Exception as exc:  # schema errors should fail CI with context
            fail(f"{schema_path.relative_to(ROOT)}: invalid schema: {exc}")
            errors += 1

    manifest_path = LIBRARY / "provenance-manifest.json"
    manifest = documents.get(manifest_path)
    if isinstance(manifest, dict):
        entries = manifest.get("entries", [])
        if not unique_values(entries, lambda item: item.get("path"), "provenance manifest paths"):
            errors += 1
        for entry in entries:
            for field in ("path", "evidence"):
                references = [entry.get(field)] if field == "path" else entry.get(field, [])
                for reference in references:
                    relative = str(reference).split("#", 1)[0]
                    target = ROOT / relative
                    if not target.is_file():
                        fail(f"manifest reference does not exist: {reference}")
                        errors += 1

    checks = [
        (LIBRARY / "obd2/pid-catalog.json", "entries", lambda item: (item.get("service"), item.get("pid")), "OBD PID service/PID"),
        (LIBRARY / "obd2/pid-formulas.json", "entries", lambda item: item.get("id"), "PID formula IDs"),
        (LIBRARY / "j1939/fmi-catalog.json", "entries", lambda item: item.get("fmi"), "J1939 FMI values"),
        (LIBRARY / "uds/negative-response-codes.json", "entries", lambda item: item.get("nrc"), "UDS NRC values"),
        (LIBRARY / "j1939/diagnostic-messages.json", "messages", lambda item: item.get("pgn"), "J1939 diagnostic PGNs"),
    ]
    for path, collection, key, label in checks:
        document = documents.get(path)
        if isinstance(document, dict) and isinstance(document.get(collection), list):
            if not unique_values(document[collection], key, label):
                errors += 1
    pid_catalog = documents.get(LIBRARY / "obd2/pid-catalog.json")
    if isinstance(pid_catalog, dict):
        protocol_entries = pid_catalog.get("protocol_entries", [])
        if not isinstance(protocol_entries, list):
            fail("PID catalogue protocol_entries must be an array")
            errors += 1
        else:
            if not unique_values(protocol_entries, lambda item: item.get("id"), "protocol PID IDs"):
                errors += 1
            for index, entry in enumerate(protocol_entries):
                if not isinstance(entry, dict):
                    fail(f"protocol PID entry[{index}] must be an object")
                    errors += 1
                    continue
                if entry.get("protocol") not in {"UDS", "KWP2000"}:
                    fail(f"protocol PID entry[{index}] has unsupported protocol")
                    errors += 1
                if entry.get("decoder_kind") == "ascii" and entry.get("formula") != "ascii":
                    fail(f"protocol PID entry[{index}] ASCII decoder must declare formula 'ascii'")
                    errors += 1
                offset = entry.get("byte_offset")
                if offset is not None and (isinstance(offset, bool) or not isinstance(offset, int) or offset < 0):
                    fail(f"protocol PID entry[{index}] byte_offset must be a non-negative integer")
                    errors += 1

    j1939_messages = documents.get(LIBRARY / "j1939/diagnostic-messages.json")
    if isinstance(j1939_messages, dict):
        messages = j1939_messages.get("messages", [])
        if isinstance(messages, list):
            if not unique_values(messages, lambda item: item.get("acronym"), "J1939 diagnostic acronyms"):
                errors += 1
            for index, message in enumerate(messages):
                if not isinstance(message, dict):
                    continue
                pgn = message.get("pgn")
                hexadecimal = message.get("hex")
                if isinstance(pgn, int) and not isinstance(pgn, bool) and isinstance(hexadecimal, str):
                    try:
                        parsed_hex = int(hexadecimal, 16)
                    except ValueError:
                        parsed_hex = None
                    if parsed_hex != pgn:
                        fail(
                            f"J1939 diagnostic message[{index}] hex {hexadecimal!r} "
                            f"does not match decimal PGN {pgn}"
                        )
                        errors += 1

    pid_catalog = documents.get(LIBRARY / "obd2/pid-catalog.json")
    pid_formulas = documents.get(LIBRARY / "obd2/pid-formulas.json")
    if isinstance(pid_catalog, dict) and isinstance(pid_formulas, dict):
        formulas = {
            item.get("id"): item
            for item in pid_formulas.get("entries", [])
            if isinstance(item, dict)
        }
        for pid in pid_catalog.get("entries", []):
            if not isinstance(pid, dict):
                continue
            if pid.get("decoder_status") != "implemented_in_app":
                if pid.get("formula") is not None:
                    fail(f"catalog-only OBD PID {pid.get('pid')} must not declare a runtime formula")
                    errors += 1
                continue
            formula_id = pid.get("formula")
            formula = formulas.get(formula_id)
            if formula is None:
                fail(f"OBD PID {pid.get('pid')} references unknown formula: {formula_id}")
                errors += 1
            elif pid.get("response_data_bytes") != formula.get("required_bytes"):
                fail(
                    f"OBD PID {pid.get('pid')} payload length "
                    f"{pid.get('response_data_bytes')} does not match formula "
                    f"{formula_id} requirement {formula.get('required_bytes')}"
                )
                errors += 1

    vector_path = LIBRARY / "obd2/formula-test-vectors.json"
    vector_document = documents.get(vector_path)
    validated_vectors = 0
    if isinstance(pid_formulas, dict) and isinstance(vector_document, dict):
        formula_contracts = {
            item.get("id"): item
            for item in pid_formulas.get("entries", [])
            if isinstance(item, dict)
        }
        vectors = vector_document.get("vectors", [])
        if not isinstance(vectors, list):
            fail("formula-test-vectors.json field 'vectors' must be an array")
            errors += 1
        else:
            for index, vector in enumerate(vectors):
                label = f"formula-test-vectors.json vector[{index}]"
                if not isinstance(vector, dict):
                    fail(f"{label} must be an object")
                    errors += 1
                    continue
                formula_id = vector.get("formula")
                formula = formula_contracts.get(formula_id)
                if formula is None:
                    fail(f"{label} references unknown formula: {formula_id}")
                    errors += 1
                    continue
                data = vector.get("data")
                if not isinstance(data, str) or re.fullmatch(r"[0-9A-Fa-f]+", data) is None or len(data) % 2:
                    fail(f"{label} data must be an even-length hexadecimal byte string")
                    errors += 1
                elif len(data) < 2 * formula.get("required_bytes", 0):
                    fail(
                        f"{label} provides {len(data) // 2} payload bytes, "
                        f"but formula {formula_id} requires at least {formula.get('required_bytes')}"
                    )
                    errors += 1
                expected = vector.get("expected")
                if isinstance(expected, bool) or not isinstance(expected, (int, float)):
                    fail(f"{label} expected value must be numeric")
                    errors += 1
                elif not math.isfinite(expected):
                    fail(f"{label} expected value must be finite")
                    errors += 1
                vector_unit = vector.get("unit")
                if not isinstance(vector_unit, str) or not vector_unit.strip():
                    fail(f"{label} unit must be a non-empty string")
                    errors += 1
                elif vector_unit != formula.get("unit"):
                    fail(
                        f"{label} unit {vector_unit!r} does not match "
                        f"formula {formula_id} unit {formula.get('unit')!r}"
                    )
                    errors += 1
                validated_vectors += 1
            covered_formulas = {vector.get("formula") for vector in vectors if isinstance(vector, dict)}
            for formula_id in sorted(set(formula_contracts) - covered_formulas):
                fail(f"formula {formula_id} has no regression test vector")
                errors += 1

    runtime_asset_path = ROOT / "app/src/main/assets/pids.json"
    runtime_asset = load_json(runtime_asset_path)
    if runtime_asset is None:
        errors += 1
    elif isinstance(pid_catalog, dict):
        if not unique_values(runtime_asset, lambda item: str(item.get("pid", "")).upper(), "runtime PID asset"):
            errors += 1
        catalog_by_pid = {
            str(item.get("pid", "")).upper(): item
            for item in pid_catalog.get("entries", [])
            if isinstance(item, dict) and item.get("decoder_status") == "implemented_in_app"
        }
        runtime_by_pid = {
            str(item.get("pid", "")).upper(): item
            for item in runtime_asset
            if isinstance(item, dict)
        }
        for pid, catalog_entry in catalog_by_pid.items():
            runtime_entry = runtime_by_pid.get(pid)
            if runtime_entry is None:
                fail(f"OBD PID {pid} is missing from runtime pids.json")
                errors += 1
                continue
            for field in ("name", "unit", "description", "formula"):
                if catalog_entry.get(field) != runtime_entry.get(field):
                    fail(
                        f"OBD PID {pid} field {field} differs between reference catalog "
                        f"and runtime pids.json"
                    )
                    errors += 1
        for pid in sorted(set(runtime_by_pid) - set(catalog_by_pid)):
            fail(f"runtime pids.json contains PID {pid} missing from reference catalog")
            errors += 1

    formula_source_path = ROOT / "app/src/main/java/com/example/elmdiag/domain/ObdPidFormula.kt"
    formula_source = formula_source_path.read_text(encoding="utf-8") if formula_source_path.is_file() else ""
    implementation_contract = {
        formula_id: int(byte_count)
        for formula_id, byte_count in re.findall(r'"([a-z][a-z0-9_]*)"\s+to\s+(\d+)', formula_source)
    }
    if not implementation_contract:
        fail(f"could not read formula payload contracts from {formula_source_path.relative_to(ROOT)}")
        errors += 1
    elif isinstance(pid_formulas, dict):
        library_contract = {
            item.get("id"): item.get("required_bytes")
            for item in pid_formulas.get("entries", [])
            if isinstance(item, dict)
        }
        for formula_id in sorted(set(implementation_contract) | set(library_contract)):
            if formula_id not in implementation_contract:
                fail(f"library formula is not supported by Kotlin decoder: {formula_id}")
                errors += 1
            elif formula_id not in library_contract:
                fail(f"Kotlin decoder formula is missing from library: {formula_id}")
                errors += 1
            elif library_contract[formula_id] != implementation_contract[formula_id]:
                fail(
                    f"formula {formula_id} payload length differs from Kotlin decoder: "
                    f"library={library_contract[formula_id]}, "
                    f"implementation={implementation_contract[formula_id]}"
                )
                errors += 1

        for item in pid_formulas.get("entries", []):
            if not isinstance(item, dict):
                continue
            for field in ("implementation", "payload_contract_source"):
                reference = str(item.get(field, "")).split("#", 1)[0]
                if reference and not (ROOT / reference).is_file():
                    fail(f"formula {item.get('id')} has missing {field} file: {reference}")
                    errors += 1

    if errors:
        print(f"Reference library validation FAILED: {errors} issue(s).")
        return 1
    print(
        f"Reference library validation passed: {len(json_files)} JSON files parsed, "
        f"{paired_schemas} dataset/schema pairs validated, provenance references exist, "
        "catalogue uniqueness, runtime PID parity, formula links, Kotlin payload-contract checks, complete formula-vector coverage, and "
        f"{validated_vectors} formula test-vector structure checks passed."
    )
    print("Note: structural validation does not establish protocol correctness or vehicle compatibility.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
