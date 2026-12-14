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
PROTOCOL_TARGET = ROOT / "app/src/main/assets/protocol-pids.json"
RUNTIME_FIELDS = ("pid", "name", "unit", "description", "formula")
PROTOCOL_FIELDS = ("id", "protocol", "ecu_header", "command", "byte_offset", "name", "unit", "description", "formula", "decoder_kind", "decoder_status")


def render_outputs() -> dict[Path, str]:
    document = json.loads(SOURCE.read_text(encoding="utf-8"))
    entries = document.get("entries")
    if not isinstance(entries, list):
        raise ValueError("PID catalogue must contain an entries array")
    runtime_entries = []
    seen_pids: set[str] = set()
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
        pid = str(entry["pid"]).upper()
        if pid in seen_pids:
            raise ValueError(f"duplicate implemented OBD PID: {pid}")
        seen_pids.add(pid)
        runtime_entries.append({field: entry[field] for field in RUNTIME_FIELDS})

    protocol_entries = document.get("protocol_entries", [])
    if not isinstance(protocol_entries, list):
        raise ValueError("PID catalogue protocol_entries must be an array")
    normalized_protocol_entries = []
    seen_ids: set[str] = set()
    for index, entry in enumerate(protocol_entries):
        if not isinstance(entry, dict):
            raise ValueError(f"protocol PID entry {index} must be an object")
        missing = [field for field in PROTOCOL_FIELDS if field != "byte_offset" and field not in entry]
        if missing:
            raise ValueError(f"protocol PID entry {index} missing fields: {', '.join(missing)}")
        if entry["decoder_status"] not in {"implemented_in_app", "planned", "not_implemented"}:
            raise ValueError(f"protocol PID entry {index} has invalid decoder_status")
        if entry["protocol"] not in {"UDS", "KWP2000"}:
            raise ValueError(f"protocol PID entry {index} has unsupported protocol")
        if entry["decoder_kind"] not in {"expression", "ascii"}:
            raise ValueError(f"protocol PID entry {index} has unsupported decoder_kind")
        if entry["decoder_kind"] == "ascii" and entry["formula"] != "ascii":
            raise ValueError(f"ASCII protocol PID entry {index} must use formula 'ascii'")
        if "byte_offset" in entry and (isinstance(entry["byte_offset"], bool) or not isinstance(entry["byte_offset"], int) or entry["byte_offset"] < 0):
            raise ValueError(f"protocol PID entry {index} byte_offset must be a non-negative integer")
        if entry["id"] in seen_ids:
            raise ValueError(f"duplicate protocol PID id: {entry['id']}")
        if entry["decoder_status"] != "implemented_in_app":
            continue
        seen_ids.add(entry["id"])
        normalized_protocol_entries.append({field: entry[field] for field in PROTOCOL_FIELDS if field in entry})

    return {
        TARGET: json.dumps(runtime_entries, ensure_ascii=False, indent=2) + "\n",
        PROTOCOL_TARGET: json.dumps(normalized_protocol_entries, ensure_ascii=False, indent=2) + "\n",
    }

def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="fail if a generated runtime asset is stale")
    args = parser.parse_args()
    try:
        outputs = render_outputs()
        stale = []
        for target, expected in outputs.items():
            if args.check:
                actual = target.read_text(encoding="utf-8")
                if actual != expected:
                    stale.append(str(target.relative_to(ROOT)))
            else:
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(expected, encoding="utf-8")
        if args.check:
            if stale:
                print("STALE: generated assets differ: " + ", ".join(stale), file=sys.stderr)
                return 1
            print("Generated PID assets are up to date.")
            return 0
        print("Generated PID runtime assets: " + ", ".join(str(path.relative_to(ROOT)) for path in outputs))
        return 0
    except (OSError, UnicodeError, json.JSONDecodeError, ValueError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

if __name__ == "__main__":
    raise SystemExit(main())
