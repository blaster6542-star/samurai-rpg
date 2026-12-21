# Building Samurai 1.0.7

Install a JDK, not just a JRE. Set `JAVA_HOME` and ensure its `bin` directory is
on `PATH`. Python scripts require Python 3.11 or newer and the standard library.
The release build does not use any older Samurai binary as a compilation input.

## NeoForge 1.21.1

The original NeoForge release uses Mojang-named Java source and a direct Java 21
compile against an installed NeoForge server and client. Its portable build
script preserves that procedure instead of converting the sources to a different
development toolchain.

1. Install NeoForge **21.1.262** for Minecraft **1.21.1** on a server and client.
2. Locate the server installation directory, the launcher's `libraries` directory,
   and a directory containing the compile-time APIs listed in
   `neoforge-1.21.1/build-dependencies.json`.
3. Run from this repository root, replacing the example directories with yours:

```sh
python scripts/build_neoforge.py --server-dir /path/to/neoforge-server --client-libraries /path/to/launcher/libraries --api-dir /path/to/compile-mods --java-home /path/to/jdk-21
```

On Windows, use quoted Windows paths and `py -3` if that is your Python command.
Output: `neoforge-1.21.1/build/samurai-rpg-1.0.7.jar`.

The dependency manifest records relative locations, root roles, and SHA-256
hashes in classpath order. It includes both client/server loader artifacts and
the exact API revisions, including optional integrations used at compile time.
API project sources/releases: [Spell Engine](https://github.com/ZsoltMolnarrr/SpellEngine),
[Spell Power](https://github.com/ZsoltMolnarrr/SpellPower),
[Armor Model API](https://github.com/FabricExtras/ArmorModelAPI),
[Better Combat](https://github.com/ZsoltMolnarrr/BetterCombat),
[Player Animator](https://github.com/KosmX/minecraftPlayerAnimator),
[Pufferfish's Skills](https://github.com/PufferfishStudio/puffish-skills),
[Skill Tree](https://github.com/ZsoltMolnarrr/SkillTree),
[Combat Roll](https://github.com/ZsoltMolnarrr/CombatRoll),
[EMF](https://modrinth.com/mod/entity-model-features), and
[ETF](https://modrinth.com/mod/entitytexturefeatures).

If a launcher stores its libraries differently, `--classpath-json local.json`
accepts a JSON array of local files in the manifest's order. The script still
checks every pinned hash. A dependency mismatch is reported rather than silently
building a different compatibility baseline.

This procedure requires the named NeoForge/Minecraft installation artifacts;
it is not a downloader or a standalone Minecraft development kit. Builds on a
fresh machine with different launchers/OSes have not been certified.

## Fabric 1.21.1

Use **JDK 21**. The Gradle wrapper pins **Gradle 9.2.1** and Fabric Loom **1.15.5**.
The build resolves named, pinned dependencies from their original Maven services.

```sh
cd fabric-1.21.1
./gradlew build
```

On Windows: `gradlew.bat build`.
Output: `build/libs/samurai-rpg-1.0.7-fabric-1.21.1.jar`.
Optional integrations in a developer run: `./gradlew runClient -PintegrationMods`.
Inspect `build.gradle` for the exact Modrinth version identifiers. Network access
to Minecraft, Fabric, Modrinth, and Gradle repositories is needed on a fresh build.

## Forge 1.20.1

Use **JDK 17**, **Gradle 8.14**, ForgeGradle **6.0.54**, and Python 3.11+.

First prepare the exact compile APIs without redistributing them in this repo:

```sh
python scripts/prepare_forge_dependencies.py --mods-dir /path/to/forge-mods
```

Alternatively, `--download` retrieves missing original files from Modrinth's
version-file endpoint. Each download must match its pinned SHA-256 hash.
`forge-1.20.1/build-dependencies.json` records the exact files. Nested APIs are
extracted locally from those original mods into an ignored build-input directory.

```sh
cd forge-1.20.1
./gradlew build -PpythonExecutable=python3
```

On Windows: `gradlew.bat build -PpythonExecutable=python` (or a full Python path).
Output: `build/libs/samurai-rpg-1.0.7-forge-1.20.1.jar`.

The Forge build generates Mixin reference mappings and runs Forge's original
Renamer 2.0.4 with the combined official-to-SRG and Mixin mappings. The portable
Python helper locates that tool in the active Gradle cache and uses the active
Java installation. This preserves the release's explicit remapping procedure.

## Build outputs and scope

Generated binaries, caches, fetched mod dependencies, logs, and game directories
are excluded from source archives and ignored by Git. Retain the source tag and
dependency versions for every binary you distribute. The GPL notice changes mean
the corrected binaries intentionally have new whole-file hashes; the original
gameplay classes and game resources are compared separately in verification.

On the verified Fabric rebuild, one anonymous constructor's parameter/debug names
changed from `arg0`/`arg1` to `gson`/`directory` with the regenerated mapping cache.
Its instructions were identical; normalizing only those two constant-pool strings
reproduced the original class bytes. The other classes matched byte for byte.
The prepared license-corrected binaries retain all original class bytes and apply
only the metadata and legal-resource corrections.
