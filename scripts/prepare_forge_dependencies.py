# SPDX-License-Identifier: GPL-3.0-only
# Copyright (C) 2026 ChocopieK
"""Copy hash-pinned APIs from a mod directory, or download original Modrinth files."""
from pathlib import Path
import argparse
import hashlib
import json
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
MODULE = ROOT / "forge-1.20.1"


def sha(data):
    return hashlib.sha256(data).hexdigest()


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "Samurai-RPG-source-build/1.0.7"})
    with urllib.request.urlopen(req, timeout=60) as response:
        return response.read()


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--mods-dir", type=Path)
    ap.add_argument("--download", action="store_true", help="Download missing original files from Modrinth")
    args = ap.parse_args()
    if not args.mods_dir and not args.download:
        ap.error("Supply --mods-dir or --download.")
    pinned = json.loads((MODULE / "build-dependencies.json").read_text("utf-8"))
    by_hash = {}
    for folder in [args.mods_dir, MODULE / "libs", MODULE / "compile-libs"]:
        if folder and folder.is_dir():
            for p in folder.glob("*.jar"):
                by_hash[sha(p.read_bytes())] = p
    for item in pinned:
        target = MODULE / item["folder"] / item["file"]
        target.parent.mkdir(exist_ok=True)
        source = by_hash.get(item["sha256"])
        if source:
            data = source.read_bytes()
        elif args.download:
            version = json.loads(get("https://api.modrinth.com/v2/version_file/" + item["sha512"] + "?algorithm=sha512"))
            files = [f for f in version["files"] if f["hashes"].get("sha512") == item["sha512"]]
            if len(files) != 1:
                raise RuntimeError("No unique original download: " + item["file"])
            data = get(files[0]["url"])
        else:
            raise RuntimeError("Missing exact API: " + item["file"] + "; use the original release or --download.")
        if sha(data) != item["sha256"]:
            raise RuntimeError("Hash mismatch: " + item["file"])
        target.write_bytes(data)
    # Compile APIs nested by the original mods; no nested file is published.
    nested_dir = MODULE / "compile-nested"
    nested_dir.mkdir(exist_ok=True)
    count = 0
    queue = [MODULE / item["folder"] / item["file"] for item in pinned]
    seen = set()
    while queue:
        p = queue.pop(0)
        key = sha(p.read_bytes())
        if key in seen:
            continue
        seen.add(key)
        with zipfile.ZipFile(p) as z:
            for name in z.namelist():
                if name.endswith(".jar"):
                    data = z.read(name)
                    target = nested_dir / (sha(data)[:10] + "-" + Path(name).name)
                    if not target.exists():
                        target.write_bytes(data)
                        count += 1
                    queue.append(target)
    print(json.dumps({"status": "APIS_READY", "top_level_files": len(pinned), "new_nested_files": count}))


if __name__ == "__main__":
    main()
