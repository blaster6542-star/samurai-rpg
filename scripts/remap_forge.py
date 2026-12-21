# SPDX-License-Identifier: GPL-3.0-only
# Copyright (C) 2026 ChocopieK
"""Use Forge's original renamer and generated Mixin mappings, portably."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import shutil
import struct
import subprocess
import zipfile


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("jar", type=Path)
    ap.add_argument("--gradle-cache", type=Path, required=True)
    ap.add_argument("--java-home", type=Path, default=os.environ.get("JAVA_HOME"))
    args = ap.parse_args()
    jar = args.jar.resolve()
    build = jar.parent.parent
    tools = list(args.gradle_cache.rglob("renamer-2.0.4-all.jar"))
    if not tools:
        raise RuntimeError("Forge renamer 2.0.4 not found in the Gradle cache. Run the ForgeGradle tasks first.")
    java = str(args.java_home / "bin" / ("java.exe" if os.name == "nt" else "java")) if args.java_home else shutil.which("java")
    if not java:
        raise RuntimeError("Set JAVA_HOME to an installed JDK.")
    out = build / "portable-reobf"
    out.mkdir(exist_ok=True)
    mapping = out / "combined.srg"
    mapping.write_text((build / "createMcpToSrg/output.srg").read_text() + "\n" + (build / "mixin.srg").read_text(), "utf-8")
    options = ["-cp", str(tools[0]), "net.minecraftforge.renamer.Main", "--input", str(jar),
               "--output", str(out / "output.jar"), "--names", str(mapping)]
    for entry in json.loads((build / "compile-classpath.json").read_text("utf-8")):
        options += ["--lib", entry]
    options += ["--disable-abstract-param"]
    argfile = out / "java.args"
    argfile.write_text("\n".join('"' + a.replace("\\", "/").replace('"', '\\"') + '"' for a in options), "utf-8")
    subprocess.run([java, "@" + str(argfile)], check=True)
    with zipfile.ZipFile(out / "output.jar") as z:
        assert z.testzip() is None
        entries = {n: z.read(n) for n in z.namelist() if not n.endswith("/")}
    for name, data in entries.items():
        if name.endswith(".class") and struct.unpack(">H", data[6:8])[0] > 61:
            raise RuntimeError("Not Java 17 bytecode: " + name)
    with zipfile.ZipFile(jar, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for name, data in sorted(entries.items()):
            info = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o644 << 16
            z.writestr(info, data, compresslevel=9)
    print(json.dumps({"status": "REOBF_JAVA17_PASS", "jar": str(jar),
                      "sha256": hashlib.sha256(jar.read_bytes()).hexdigest()}))


if __name__ == "__main__":
    main()
