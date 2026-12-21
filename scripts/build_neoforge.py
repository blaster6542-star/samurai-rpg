# SPDX-License-Identifier: GPL-3.0-only
# Copyright (C) 2026 ChocopieK
"""Compile the NeoForge port against user-installed, hash-pinned libraries."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import shutil
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
MODULE = ROOT / "neoforge-1.21.1"


def sha(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--server-dir", type=Path, help="NeoForge 21.1.262 server installation")
    ap.add_argument("--client-libraries", type=Path, help="NeoForge/Minecraft launcher libraries directory")
    ap.add_argument("--api-dir", type=Path, help="Directory with the exact compile-time mod JARs")
    ap.add_argument("--java-home", type=Path, default=os.environ.get("JAVA_HOME"))
    ap.add_argument("--classpath-json", type=Path, help="Alternative JSON array of local classpath files, in pinned order")
    ap.add_argument("--output-dir", type=Path, default=MODULE / "build")
    args = ap.parse_args()
    java = args.java_home / "bin" if args.java_home else None
    javac = str(java / ("javac.exe" if os.name == "nt" else "javac")) if java else shutil.which("javac")
    if not javac:
        ap.error("Install JDK 21 and set JAVA_HOME or --java-home.")
    pinned = json.loads((MODULE / "build-dependencies.json").read_text("utf-8"))
    if args.classpath_json:
        cp = [Path(p).resolve() for p in json.loads(args.classpath_json.read_text("utf-8"))]
        if len(cp) != len(pinned):
            ap.error("The alternative classpath must have the same length and order as build-dependencies.json.")
    else:
        roots = {"server": args.server_dir, "client_libraries": args.client_libraries, "api": args.api_dir}
        if not all(roots.values()):
            ap.error("Supply --server-dir, --client-libraries, and --api-dir; see BUILDING.md.")
        cp = [roots[item["root"]] / item["path"] for item in pinned]
    issues = []
    for p, item in zip(cp, pinned):
        if not p.is_file():
            issues.append("Missing: " + str(p))
        elif sha(p) != item["sha256"]:
            issues.append("Hash mismatch: " + str(p))
    if issues:
        ap.error("\n".join(issues))
    if any(p.name.startswith(("samurai-rpg-", "server-samurai-")) for p in cp):
        ap.error("A precompiled Samurai JAR must not be a compilation input.")
    args.output_dir.mkdir(parents=True, exist_ok=True)
    run = Path(tempfile.mkdtemp(prefix="compile-", dir=args.output_dir))
    classes = run / "classes"
    classes.mkdir()
    universal = next(p for p in cp if p.name == "neoforge-21.1.262-universal.jar")
    with zipfile.ZipFile(universal) as z:
        nested = [n for n in z.namelist() if "mixinextras" in n.lower() and n.endswith(".jar")]
        if len(nested) != 1:
            raise RuntimeError("Expected the original NeoForge MixinExtras compile API.")
        api = run / Path(nested[0]).name
        api.write_bytes(z.read(nested[0]))
    sources = sorted((MODULE / "src/main/java").rglob("*.java"))
    options = ["-encoding", "UTF-8", "--release", "21", "-proc:none", "-classpath",
               os.pathsep.join(str(p) for p in [api, *cp]), "-d", str(classes), *map(str, sources)]
    argfile = run / "javac.args"
    argfile.write_text("\n".join('"' + a.replace("\\", "/").replace('"', '\\"') + '"' for a in options), "utf-8")
    subprocess.run([javac, "@" + str(argfile)], check=True)
    entries = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob("*.class")}
    resources = MODULE / "src/main/resources"
    entries.update({p.relative_to(resources).as_posix(): p.read_bytes() for p in resources.rglob("*") if p.is_file()})
    jar = args.output_dir / "samurai-rpg-1.0.7.jar"
    with zipfile.ZipFile(jar, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for name, data in sorted(entries.items()):
            info = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o644 << 16
            z.writestr(info, data, compresslevel=9)
    with zipfile.ZipFile(jar) as z:
        assert z.testzip() is None
    print(json.dumps({"status": "BUILD_PASS", "jar": str(jar), "sha256": sha(jar),
                      "classes": sum(n.endswith(".class") for n in entries)}, ensure_ascii=False))


if __name__ == "__main__":
    main()
