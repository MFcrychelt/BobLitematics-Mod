# obvious.md — MFcrychelt/BobLitematics-Mod

Client-side Fabric mod for Minecraft 26.3 that synchronizes server `.litematic`
schematics and layers with Litematica (companion to the BobLitematics-Plugin
server plugin). Pure Gradle Java project — no Docker, no external services, no
runtime environment variables.

## Stack

- **Java 25** (Temurin JDK 25, source/target 25) — installed at `~/tools/jdk-25.0.5.1+2`
- **Gradle 9.7.0** (Loom 1.18.x requires Gradle plugin API 9.7.0; do NOT use 9.2.x) — installed at `~/tools/gradle-9.7.0`
- **Fabric Loom** (`net.fabricmc.fabric-loom` 1.18.+), Fabric Loader 0.19.5, Fabric API 0.166.2+26.3, MaLiLib 0.30.3
- **Litematica 0.29.2** — NOT on any Maven; must be placed in `libs/` (gitignored)

## Required manual setup before building

`libs/litematica-fabric-26.3-0.29.2.jar` must exist. Already present in this
sandbox. To restore it elsewhere:

```bash
mkdir -p libs
curl -sL 'https://cdn.modrinth.com/data/bEpr0Arc/versions/wY6SgUwn/litematica-fabric-26.3-0.29.2.jar' \
  -o libs/litematica-fabric-26.3-0.29.2.jar
```

## Environment for every shell

```bash
export JAVA_HOME=~/tools/jdk-25.0.5.1+2
export PATH=$JAVA_HOME/bin:~/tools/gradle-9.7.0/bin:$PATH
```

## Commands

| Purpose | Command |
|---|---|
| Compile | `gradle compileJava --no-daemon` |
| Full build (jar) | `gradle build --no-daemon` |
| Checks | `gradle check --no-daemon` |
| Clean | `gradle clean --no-daemon` |

Build output: `build/libs/MineCavernLitematicaSync-4.0.0.jar`.
A prebuilt copy of the same version ships in `dist/`.

## Local verification

There is no server, database, or service to run. Verification = build + checks:

1. `gradle build --no-daemon` — must exit 0 and emit `build/libs/MineCavernLitematicaSync-4.0.0.jar`.
2. `gradle check --no-daemon` — must exit 0.
3. Inspect the jar: entrypoint class
   `me/minecavern/litematicasync/MineCavernLitematicaSyncMod.class` and
   `fabric.mod.json` must be present.

No test sources exist yet; `gradle check` currently runs compile + lint only.

## Codebase map

See [codebase-map.md](codebase-map.md).

## Snapshot

- Sandbox snapshot captured during onboarding: `jypvseo9q6bfrgmcuse4:default`
  (2026-12-13T15:50:27.864Z), taken with the toolchain installed, `libs/`
  dependency in place, and a successful build in `build/libs/`.
