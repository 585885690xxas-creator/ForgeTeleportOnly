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

## Selectors (@s, @p, @a, @e, @r)
Vanilla checks level 2 for selectors inside the argument code, not in the node requirement. So a `CommandEvent` handler does this only when ALL hold: the source is a real player, it has no level 2, and the first parsed node is the patched root `tp`/`teleport`. It cancels the event and runs the same command string once through `performPrefixedCommand` with `source.withPermission(2)` (a ThreadLocal guard prevents recursion). Errors and messages come from the vanilla pipeline. The elevated source exists only for that single tp/teleport execution.

Trade-off: during that one execution the source has level 2. tp/teleport has no other permission-gated branches, so this only unlocks selectors. If you want zero elevation, the alternative is a Mixin on the selector permission check (harder to verify and a hard crash if a target is wrong).
Client suggestions for selectors may be missing when the client has cheats off (the client checks level 2 itself); typing them manually works (to be verified in game).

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
