#!/usr/bin/env python3
"""Generate the app's compact runtime PID asset from the canonical library catalogue.

The reference catalogue is the source of truth. The app asset intentionally
contains only the fields consumed by the runtime parser.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "library/obd2/pid-catalog.json"
TARGET = ROOT / "app/src/main/assets/pids.json"
RUNTIME_FIELDS = ("pid", "name", "unit", "description", "formula")


def render() -> str:
    document = json.loads(SOURCE.read_text(encoding="utf-8"))
    entries = document.get("entries")
    if not isinstance(entries, list):
        raise ValueError("PID catalogue must contain an entries array")
    runtime_entries = []
    for index, entry in enumerate(entries):
        if not isinstance(entry, dict):
            raise ValueError(f"PID catalogue entry {index} must be an object")
        status = entry.get("decoder_status")
        if status not in {"implemented_in_app", "planned", "not_implemented"}:
            raise ValueError(f"PID catalogue entry {index} has invalid decoder_status: {status!r}")
        if status != "implemented_in_app":
            continue
        missing = [field for field in RUNTIME_FIELDS if field not in entry]
        if missing:
            raise ValueError(f"PID catalogue entry {index} missing fields: {', '.join(missing)}")
        if not isinstance(entry.get("formula"), str) or not entry["formula"]:
            raise ValueError(f"implemented PID catalogue entry {index} must name a decoder formula")
        runtime_entries.append({field: entry[field] for field in RUNTIME_FIELDS})
    return json.dumps(runtime_entries, ensure_ascii=False, indent=2) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="fail if the checked-in app asset is stale")
    args = parser.parse_args()
    try:
        expected = render()
        if args.check:
            actual = TARGET.read_text(encoding="utf-8")
            if actual != expected:
                print(f"STALE: {TARGET.relative_to(ROOT)} differs from {SOURCE.relative_to(ROOT)}", file=sys.stderr)
                return 1
            print(f"PID runtime asset is up to date ({SOURCE.relative_to(ROOT)} -> {TARGET.relative_to(ROOT)}).")
            return 0
        TARGET.write_text(expected, encoding="utf-8")
        print(f"Generated {TARGET.relative_to(ROOT)} from {SOURCE.relative_to(ROOT)}.")
        return 0
    except (OSError, UnicodeError, json.JSONDecodeError, ValueError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
