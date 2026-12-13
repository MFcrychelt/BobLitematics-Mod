# Codebase map — BobLitematics-Mod

Single Gradle module, Fabric client mod. Depth-2 overview:

| Path | What it is |
|---|---|
| `build.gradle` | Build script: Fabric Loom plugin, dependency list (Fabric API, MaLiLib, Litematica via `libs/`), Java 25 toolchain |
| `settings.gradle` | Root project name: `MineCavernLitematicaSync`; Loom plugin repositories |
| `gradle.properties` | Version pins: MC 26.3, loader 0.19.5, Fabric API, MaLiLib 0.30.3, mod version 4.0.0 |
| `src/main/java/me/minecavern/litematicasync/` | All mod sources (15 classes, package `me.minecavern.litematicasync`) |
| `src/main/java/.../MineCavernLitematicaSyncMod.java` | Fabric client entrypoint |
| `src/main/java/.../ClientSyncHandler.java` | Receives schematic/layer sync packets, writes `.litematic` files (GZIP, size/path safety limits) |
| `src/main/java/.../ClientUploadSender.java` | Background upload of schematics to the server |
| `src/main/java/.../SyncPayload.java`, `UploadPayload.java` | Network payload codecs (64 KB / 4 MB limits) |
| `src/main/java/.../LitematicaGuiIntegration.java` | Hooks into Litematica GUI |
| `src/main/java/.../MineCavern*Screen.java` | Custom in-game screens (client menu, layer sync, HUD editor, push picker, block replace) |
| `src/main/java/.../BobUiTheme.java`, `ChatOverlayButtons.java`, `ClientLayoutConfig.java`, `BlockReplaceCatalog.java` | UI theme, chat overlay buttons, client layout config, block catalog |
| `src/main/resources/fabric.mod.json` | Mod metadata: id `minecavern_litematica_sync`, client environment, depends Litematica >=0.29.2 |
| `dist/` | Prebuilt release jar (`MineCavernLitematicaSync-4.0.0.jar`) |
| `libs/` (gitignored) | Litematica 0.29.2 jar required for compilation |
| `DOCUMENTATION.md` | Full system documentation (server plugin + client mod) |
