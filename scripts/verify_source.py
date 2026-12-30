# SPDX-License-Identifier: GPL-3.0-only
# Copyright (C) 2026 ChocopieK
"""Verify original Java hashes, complete source coverage, and GPL metadata."""
from pathlib import Path
import hashlib
import json
import re

ROOT = Path(__file__).resolve().parents[1]


def main():
    record = json.loads((ROOT / "SOURCE_RECORD.json").read_text("utf-8"))
    checked = 0
    for module, info in record["modules"].items():
        base = ROOT / module
        for name, expected in info["java_sha256"].items():
            p = base / name
            if hashlib.sha256(p.read_bytes()).hexdigest() != expected:
                raise RuntimeError("Original release Java changed: " + str(p))
            checked += 1
        actual = {p.relative_to(base).as_posix() for p in (base / "src/main/java").rglob("*.java")}
        if actual != set(info["java_sha256"]):
            raise RuntimeError("Java file set changed: " + module)
        sources = {p.relative_to(base).as_posix(): hashlib.sha256(p.read_bytes()).hexdigest()
                   for p in (base / "src").rglob("*") if p.is_file()}
        if sources != info["source_sha256"]:
            raise RuntimeError("Release source or resources changed: " + module)
        meta = (ROOT / info["license_metadata"]).read_text("utf-8")
        if not re.search(r'license["\s]*[:=]\s*"GPL-3.0-only"', meta):
            raise RuntimeError("Incorrect license metadata: " + module)
        if (base / "src/main/resources/META-INF/LICENSE").read_bytes() != (ROOT / "LICENSE").read_bytes():
            raise RuntimeError("Embedded GPL text differs: " + module)
    print(json.dumps({"status": "SOURCE_PASS", "modules": len(record["modules"]), "original_java_files": checked}))


if __name__ == "__main__":
    main()
