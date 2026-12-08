# Forge 1.20.1 port: where it stands

Read this first when asked to "continue the forge port". The plan, the waves and the history are in
[docs/ROADMAP-3.0.md](../docs/ROADMAP-3.0.md), "Forge 1.20.1 port"; this page is only the current state and the next steps.

## Where

- Worktree `../create-engines-port` (beside the main checkout), branch `port-wave0`, pushed to `origin/port-wave0`. Not merged
  to master. Merge `origin/master` in before working, so `port.py` ports the current source.
- `forge1201/` is its own Gradle build: `../gradlew --project-dir . <task> -Pgenerated` from inside it.

## How it is built

- `port.py` generates the 1.20.1 tree from `../src/main/java` into `build/ported/java` with the regex rewrites in `rules.py`
  (`RULES`, `GAMETEST_RULES`, one-off `FILE_RULES`, which fail the build when they stop matching) and the transforms in
  `transforms.py` (block use, carried data, vertices, and `gametest_calls`, which moves a call whose receiver is a whole
  chain: a block state's two uses, a level's block capabilities, an item's data components).
- `overlay/` replaces a generated file by path (hand-ported files). `src/main/java/com/createengines/forge/shim/` holds the
  1.21 types and helpers the rewrites point at. `porttest/` is the port-only smoke test.
- `KEEP` in `port.py` lists the main build's GameTest classes carried so far; every other `gametest/` file is left out.
- `OPTIONAL_UNTIL` in `rules.py` marks a carried test `required = false` until the wave that ports what it needs, with
  the wave named. Only for a cause that is understood; an unexplained failure stays required and red.
- `loot.py` ports the block loot tables; `errors.py LOG [PATH...]` summarises a javac log.

## Checks

- Compile: `../gradlew --project-dir . compileJava -Pgenerated`, then `python errors.py LOG`.
- GameTests: `../gradlew --project-dir . runGameTestServer -Pgenerated` (in the background), then grep the log for
  "required tests". The task can say BUILD SUCCESSFUL with failures; trust the count.

## State (2026-12-08)

- Waves 0 and 1 done. Wave 2's server side is done: 91 of the main build's GameTest classes are carried (`KEEP` in
  `port.py`): every one that names no optional mod, Sable, the engine flywheel parts or the client.
- The port's only change to another mod (approved by the author, 2026-12-08): `overlay/.../mixin/CreateSpeedToleranceMixin.java` gives Create 6.0.8 the 1e-4
  speed tolerance 6.0.10 has, only where one side is the mod's block (a transmission broke itself without it; see
  `docs/PORTS.md`, "What may differ").

## Last run (2026-12-08)

- **All 664 required GameTests pass.** 12 optional ones fail, each listed with its wave in `OPTIONAL_UNTIL` (`rules.py`)
  or as a one-off `FILE_RULES` line: 8 need recipes (wave 3), 4 need the common tags (waves 3 and 4). Kerosene,
  methanol and *flowing* fuel are fuels only through the tags, so a falling stream of fuel does not catch fire on the
  port yet.
- A full run takes about 14 minutes.

## Next

1. Wave 3: networking on a `SimpleChannel`, commands, advancements, recipes, tags (`forge:` and `c:`; 1.20.1's common
   tags are `forge:`). When recipes and tags load, delete their lines from `OPTIONAL_UNTIL` so those 12 tests are
   required again, and carry `CrossoverGameTests`, `WearRepairGameTests`, `WearNoFreeRepairGameTests` and the recipe
   classes.
2. Classes still left out for good reasons: the Sable ones (`EngineHealthGameTests`, `LoadedEdgeGameTests`,
   `MovedBlockDropGameTests`; no 1.20.1 Sable), `OwnPartGameTests` (`FlywheelSpec`, excluded flywheel parts), the
   compat, Pocket, tutorial, smoke and stress-world classes (waves 6 and 7).
3. Not yet run on the port at all: pitest, the client audit, compat rows, the built jar (wave 6 starts with it).
