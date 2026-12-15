# ForgeTeleportOnly

Forge 1.20.1 (47.4.29), Java 17. Lets players **without OP** use vanilla `/tp` and `/teleport`. Everything else keeps vanilla permissions.

## How it works (no Mixin)
On `RegisterCommandsEvent` (lowest priority, so after vanilla and other mods) the mod changes the `requirement` predicate of exactly two root Brigadier nodes: `teleport` and `tp` (only if `tp` redirects to `teleport`). New rule: `source entity is a ServerPlayer OR original requirement`.
- The vanilla command code is not replaced.
- No OP, no permission level changes, no other node touched.
- Console / command blocks / RCON: entity is not a player, the original rule applies.
- The requirement is used both for execution and for the command tree sent to clients, so the command is no longer "Unknown" on the client.
- Fail-safe: if reflection fails, vanilla behaviour stays and an error is logged.

No Mixin means no refmap and no obfuscation issues. Brigadier is not obfuscated, so the field name `requirement` is stable.

## Known limitation
Vanilla entity selectors (`@s`, `@p`, `@a`, `@e`, `@r`) require permission level 2 inside the argument parser. This mod does not change that. Without OP use player names and coordinates: `/tp Steve`, `/tp Alex Steve`, `/tp 100 64 -20`, `/tp ~ ~10 ~`.

## Build
Needs JDK 17.
```
gradle wrapper --gradle-version 8.8   # once, if gradlew is missing
./gradlew build
```
JAR: `build/libs/forge_teleport_only-1.0.0.jar` (already reobfuscated by `reobfJar`).
GitHub: push the repo, open Actions → Build → download artifact `ForgeTeleportOnly-jar`.

## Install
Put the JAR into `mods/` of the server (required) and optionally the client (not required: `IGNORE_ALL_VERSION`).
Restart the server. Log line: `[ForgeTeleportOnly] Enabled /teleport for players without OP`.

## Test plan
See TESTING.md.
