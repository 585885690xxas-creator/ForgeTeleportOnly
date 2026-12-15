# Test plan (status: NOT YET RUN in game)

Setup: dedicated Forge 1.20.1 server, player without OP; also singleplayer with cheats off and on.

| # | Test | Expected | Result |
|---|------|----------|--------|
| 1 | non-OP types `/tp`, `/teleport` | suggested, not "Unknown command" | not run |
| 2 | `/tp 100 70 100`, `/tp ~ ~5 ~` | teleports | not run |
| 3 | `/tp <other player name>` | teleports to player | not run |
| 4 | `/tp <playerA> <playerB>` (names) | A moves to B | not run |
| 5 | `/tp @s 0 80 0`, `/tp @a @s`, `/tp @e[type=pig] @s`, `/tp @p` without OP | works (typed manually) | not run |
| 5b | `/tp` with invalid args / unknown player | normal vanilla error message | not run |
| 5c | `/gamemode creative @s` right after a `/tp @s` | still denied (no leftover elevation) | not run |
| 6 | `/gamemode /give /effect /time /weather /ban /kick /op /deop /difficulty /summon /kill /stop` | denied / unknown | not run |
| 7 | other mods' commands | unchanged permissions | not run |
| 8 | OP player | unchanged | not run |
| 9 | server console `tp`, `teleport` | unchanged | not run |
| 10 | singleplayer cheats off / on | works / works | not run |
| 11 | join after start, rejoin, server restart, `/reload` | works every time | not run |
| 12 | with other Forge mods | works | not run |
| 13 | command block `tp` | unchanged behaviour | not run |
