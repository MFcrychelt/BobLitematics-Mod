# BobLitematics — Client Mod

A Fabric mod for **Minecraft 26.3** that synchronizes server `.litematic` schematics and layers with Litematica. It adds convenient schematic loading from the in-game menu and background uploads to the server.

## Download

- **Latest release:** [GitHub Releases](https://github.com/MFcrychelt/BobLitematics-Mod/releases/latest)
- **Artifact:** `MineCavernLitematicaSync-4.0.0.jar`
- **Repository copy:** [`dist/MineCavernLitematicaSync-4.0.0.jar`](dist/MineCavernLitematicaSync-4.0.0.jar)

## Requirements

- Minecraft `26.3`
- Fabric Loader `>= 0.19.5`
- Fabric API
- MaLiLib `>= 0.30.3`
- Litematica `>= 0.29.2`

The mod is optional for playing on the server: GUI screens, storage, quests, and rewards work without it. It is required for automatic schematic and layer synchronization.

## Installation

1. Install Fabric Loader and Fabric API.
2. Place `MineCavernLitematicaSync-4.0.0.jar` in `.minecraft/mods/`.
3. Install Litematica and MaLiLib.
4. Launch Minecraft.

## Build

JDK 25 and Gradle 9.x are required. Build Litematica 0.29.2 for 26.3 and place its jar in `libs/`:

```bash
mkdir -p libs
# libs/litematica-fabric-26.3-0.29.2.jar
gradle build
```

Output: `build/libs/MineCavernLitematicaSync-4.0.0.jar`.

## Documentation

- [Full Bob Litematics documentation](DOCUMENTATION.md)

## Server Plugin

- [BobLitematics-Plugin](https://github.com/MFcrychelt/BobLitematics-Plugin)

## License

MIT — see [LICENSE](LICENSE).
