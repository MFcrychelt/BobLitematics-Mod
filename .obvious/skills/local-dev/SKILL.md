---
name: local-dev
---

# local-dev — BobLitematics-Mod

## What this repo is

A Fabric client mod for Minecraft 26.3 (Litematica schematic sync). There is
no server, database, or service to bring up — "local dev healthy" means the
Java toolchain resolves, the mod compiles, and the jar is produced.

## Onboarding run (2026-12-13)

1. **Toolchain installed into sandbox** (nothing was preinstalled):
   - Temurin JDK 25 → `~/tools/jdk-25.0.5.1+2`
   - Gradle 9.7.0 → `~/tools/gradle-9.7.0`
     - Note: Gradle 9.2.x FAILS — fabric-loom 1.18.4 requires Gradle plugin
       API 9.7.0 (`No matching variant ... plugin-api-version 9.7.0`).
2. **Missing dependency fetched manually**: build.gradle expects
   `libs/litematica-fabric-26.3-0.29.2.jar` (gitignored, not in repo). It is
   not on any Maven — downloaded from Modrinth:
   `https://cdn.modrinth.com/data/bEpr0Arc/versions/wY6SgUwn/litematica-fabric-26.3-0.29.2.jar`
3. **Build verified**: `gradle build --no-daemon` (with
   `JAVA_HOME=~/tools/jdk-25.0.5.1+2`) →
   `build/libs/MineCavernLitematicaSync-4.0.0.jar`.
4. **Checks verified**: `gradle check --no-daemon` exit 0 (no test sources
   exist; check = compile + lint only).
5. **Primary flow verified** (headless substitute for launching Minecraft):
   jar inspection — entrypoint class
   `me/minecavern/litematicasync/MineCavernLitematicaSyncMod.class` and
   `fabric.mod.json` present in the built jar.
6. Sandbox snapshot captured: `jypvseo9q6bfrgmcuse4:default`
   (2026-12-13T15:50:27.864Z).

## Environment setup for a fresh sandbox

```bash
export JAVA_HOME=~/tools/jdk-25.0.5.1+2
export PATH=$JAVA_HOME/bin:~/tools/gradle-9.7.0/bin:$PATH
ls libs/litematica-fabric-26.3-0.29.2.jar   # must exist; see obvious.md to re-fetch
gradle build --no-daemon
```

## Notes / gotchas

- Loom downloads Minecraft + mapped jars into `.gradle/loom-cache` on first
  build (~45 s with network); subsequent builds are fast.
- `libs/` is gitignored — never commit it.
- Running the mod in-game requires a Minecraft 26.3 client with Fabric
  Loader/API, MaLiLib, and Litematica — not possible headless in the sandbox;
  build + jar inspection is the verification boundary.
