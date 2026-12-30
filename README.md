# Samurai RPG Class

A katana-focused Minecraft RPG class by **ChocopieK**, with timed parries, six
combat techniques, tiered equipment, and optional skill-tree integration.

This repository contains the editable source for the **1.0.8** release line:

| Directory | Minecraft / loader | Java |
| --- | --- | --- |
| `neoforge-1.21.1/` | Minecraft 1.21.1 / NeoForge 21.1.262 | 21 |
| `fabric-1.21.1/` | Minecraft 1.21.1 / Fabric Loader 0.16.14 | 21 |
| `forge-1.20.1/` | Minecraft 1.20.1 / Forge 47.4.28 | 17 |

## Skill Tree compatibility

Version 1.0.8 supports Skill Tree (RPG Series) 1.7.0 and keeps the previous
1.6.x minimums (1.6.1 on Forge and 1.6.0 on NeoForge and Fabric). Skill Tree
remains optional. Use Pufferfish's Skills 0.19.2 for the tested shared tabs.
The integration adds 28 class nodes and 3 weapon nodes. Skills, combat balance,
node IDs and save data formats are unchanged from 1.0.7.

Install the matching Samurai JAR on both the client and server. Replace the
previous Samurai JAR and keep a single copy. See [BUILDING.md](BUILDING.md)
for build instructions and [VERIFICATION.json](VERIFICATION.json) for results.

## License

The original Samurai code and resources are licensed under GNU GPL version 3
only (`GPL-3.0-only`). See [LICENSE](LICENSE), [NOTICE](NOTICE), and
[THIRD_PARTY.md](THIRD_PARTY.md). Earlier valid grants remain in effect.
