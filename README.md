# Samurai RPG Class

A katana-focused Minecraft RPG class by **ChocopieK**, with timed parries, six
combat techniques, tiered equipment, and optional skill-tree integration.

This repository contains the editable source for the **1.0.7** release line:

| Directory | Minecraft / loader | Java |
| --- | --- | --- |
| `neoforge-1.21.1/` | Minecraft 1.21.1 / NeoForge 21.1.262 | 21 |
| `fabric-1.21.1/` | Minecraft 1.21.1 / Fabric Loader 0.16.14 | 21 |
| `forge-1.20.1/` | Minecraft 1.20.1 / Forge 47.4.28 | 17 |

The release adds Issen, Noto, Tenko, Shinto Mekkyaku, Bushido, Roar of the Full
Moon, and katana parrying. Spell Engine and Armor Model API provide the required
frameworks; additional integrations are documented in [BUILDING.md](BUILDING.md).

## Build

See [BUILDING.md](BUILDING.md) for the pinned dependencies, loader-specific build
commands, and the NeoForge release compilation procedure. Third-party mod JARs
and Minecraft binaries are obtained separately, rather than redistributed here.

`SOURCE_RECORD.json` identifies the original local release binaries and the exact
source inputs. `VERIFICATION.json` records the checks actually performed on this
publication. Do not interpret a compiler check as a new gameplay certification.

## License

The original Samurai code and resources in this repository are offered under
**GNU GPL version 3 only (`GPL-3.0-only`)**. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
You may use, modify, and redistribute this material under that license. There is
no warranty. Dependencies retain their own licenses; see [THIRD_PARTY.md](THIRD_PARTY.md).

This publication corrects the licensing presentation of the 1.0.7 source line.
The original binaries used an ARR metadata label, while the project listing
displayed MIT. The source publication does not revoke any earlier valid grants.
Prepared license-corrected binaries, when used, add GPL notices and update the
license field without changing gameplay classes. Refer to the recorded hashes
to distinguish an original binary from a corrected binary.

## Releases

For an existing `1.0.7` binary, retain a permanent source reference such as the
`v1.0.7` tag or an immutable release source archive. The `main` branch may later
contain newer code. [UPLOAD.md](UPLOAD.md) explains the GitHub and download-page
steps for publishing this prepared source tree.
