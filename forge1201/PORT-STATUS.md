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
- `data.py OUT` ports the data files: recipes, advancements, tags and loot tables (through `loot.py`) to 1.20.1's folders
  and JSON, `c:` tags to `forge:`, and leaves out what names the flywheel parts. Anything it has not checked against
  1.20.1 fails the build. `errors.py LOG [PATH...]` summarises a javac log.
- `port.py` also fails when a mixin of the main build's config is missing from `resources/create_engines.mixins.json`.

## Checks

- Compile: `../gradlew --project-dir . compileJava -Pgenerated`, then `python errors.py LOG`.
- GameTests: `../gradlew --project-dir . runGameTestServer -Pgenerated` (in the background), then grep the log for
  "required tests". The task can say BUILD SUCCESSFUL with failures; trust the count.

## State (2026-12-08)

- Waves 0 to 3 done (wave 2's server side; its client part is wave 5). 100 of the main build's GameTest classes are
  carried (`KEEP` in `port.py`): every one that names no optional mod, Sable, the engine flywheel parts or the client,
  and wave 3's recipe, advancement and command classes.
- Wave 3: packets go on one `SimpleChannel` (`shim/PayloadRegistrar`); `PacketRoundTripGameTests` sends every registered
  payload through its encoder and decoder. `DataLoadGameTests` checks every shipped recipe, advancement and loot table
  loaded (1.20.1 skips a bad file with only a log line). `CodecFuzzGameTests` is not carried: its subjects are 1.21 codecs
  (stream codecs of recipes, `SimpleFluidContent`) the port does not have.
- The port's only change to another mod (approved by the author, 2026-12-08): `overlay/.../mixin/CreateSpeedToleranceMixin.java` gives Create 6.0.8 the 1e-4
  speed tolerance 6.0.10 has, only where one side is the mod's block (a transmission broke itself without it; see
  `docs/PORTS.md`, "What may differ").

## Last run (2026-12-08)

- **All 749 required GameTests pass.** 3 optional ones fail, each listed with its wave in `OPTIONAL_UNTIL` (`rules.py`):
  `PackCommandGameTests` needs the part_effects files and the config presets, which wave 4 ships.
- A full run takes about 6 minutes.

## Next

1. Wave 4: the rest of the data (structures, cam_profiles, part_effects, config presets, NeoForge's furnace fuel map for
   soot), the assets (lang, models, blockstates, textures, sounds; NeoForge model extensions under Forge names) and a
   check that every structure file reads. Then drop wave 4's lines from `OPTIONAL_UNTIL`.
2. Classes still left out for good reasons: the Sable ones (`EngineHealthGameTests`, `LoadedEdgeGameTests`,
   `MovedBlockDropGameTests`; no 1.20.1 Sable), `OwnPartGameTests` (`FlywheelSpec`, excluded flywheel parts), the
   compat, Pocket, tutorial, smoke and stress-world classes (waves 6 and 7).
3. Not yet run on the port at all: pitest, the client audit, compat rows, the built jar (wave 6 starts with it).
