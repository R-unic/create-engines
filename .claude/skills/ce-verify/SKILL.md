---
name: ce-verify
description: Build, test and verify Create Engines (unit tests, GameTests, runData, pitest, smoke) and diagnose a red or odd run. Use before running any Gradle task in this repo, and when a test fails, hangs, or passes suspiciously.
---

# Verify

Use `tools/ce_run.py`. It adds `--offline` and `--rerun`, keeps the full output in a log file, and prints only the verdict
and failures. Do not run `gradlew` by hand and then grep the log.

| Need | Command |
|---|---|
| One unit test class while iterating | `python tools/ce_run.py unit --tests "*WearTest"` |
| Does it compile | `python tools/ce_run.py compile` |
| All unit tests | `python tools/ce_run.py unit` |
| A few GameTests while iterating (`,` for or; part of a test's method name, which holds no class name, any case; about 40 s) | `python tools/ce_run.py gametest --tests "pack,designer" --copy NAME`, also with a mod's row (`runGameTestServerBitsNBobs`). It says it was not the whole suite |
| GameTests, all of them (shipped config, clean world; about 3 min, on up to 3 servers at once) | `python tools/ce_run.py gametest --copy NAME`. Each server's log is in `run/gametest-shard-N/logs`; failures say which |
| Generated files | `python tools/ce_run.py data` |
| Mutation check, after changing `engine/sim` | `python tools/ce_run.py pitest --changed --copy NAME`: only the classes changed since the last full run that passed. Then `python tools/pit_survivors.py ../create-engines-NAME/build/reports/pitest/mutations.xml --lines` |
| The whole mutation gate (release gate; long) | `python tools/ce_run.py pitest --copy NAME`. Reuses earlier results (docs/STABILITY.md 2.1) |
| Dedicated server from the built jar | `python tools/ce_run.py jarServer --copy NAME` |
| Everything unattended | `python tools/ce_run.py smoke --copy NAME` |
| Re-read the last results | `python tools/ce_run.py parse gametest --copy NAME` |
| Does the change port to 1.20.1 | `python tools/ce_run.py port-compile --copy NAME` |
| 1.20.1 build, GameTests, client audit | `python tools/ce_run.py port --copy NAME` (`port-rows`, `port-jar`, `port-jar-neo` for the rest) |
| A hand-ported file fell behind | `python tools/port_overlays.py`: carry the main file's change into `forge1201/overlay/`, then `--accept PATH` |

Python is `/c/Python315/python.exe` from Git Bash (plain `python3` there is the Store stub).

## Spend less time

- Iterate with `--tests` (one per call: a repeated `--tests` keeps only the last). Run the full unit and GameTest suites once, when the change is finished, not after each edit.
- A test that changes a setting everyone reads needs a batch of its own: the GameTests are spread over several servers and
  ordered by time limit (`GameTestShards`), so which tests run side by side is not the order of the file.
- Chain steps in one call: `unit gametest --copy NAME`.
- Anything with `gametest`, `pitest` or `smoke` goes in the background (`run_in_background: true`). You are told when it
  exits. Never wait with `sleep` or `until grep` loops.
- Use one `--copy` name for the whole session. A reused copy keeps its build cache.
- `--copy` mirrors the whole checkout, including other sessions' unfinished edits. A failure in a file you did not touch
  may be theirs: check `git diff --stat` and `ListAgents`.

## When a run is red or strange

A red guard follows CLAUDE.md: the default answer is that the code is wrong. Rule out these environment causes only with
evidence, and never rerun until it passes.

| Symptom | Cause |
|---|---|
| `NoClassDefFoundError` for our class, "Unable to delete directory build/..." | another Gradle run shares `build/`: use `--copy` |
| GameTests "never finished" | crash, or another server holds the world lock |
| `OutOfMemoryError`, hang after "All N required tests passed" | stale `run/gametest/world` (`--copy` deletes it; a shard empties its own) |
| Many unrelated config tests red | a broken config sweep left extreme values in `run/gametest/config` (`--copy` deletes it) |
| All tests pass, then "Could not save data", "Failed to save level" | another run used the same `--copy` name and deleted the test world mid-run: make the name yours alone, or use a detached worktree of the commit |
| A mid-test config value reverts | a save elsewhere copies the config to `Tuning` again: set the value through `GameTestConfig`. The GameTest runs turn the file watcher off (`gradle/compat-rows.gradle`) |
| Client `NoSuchMethodError` | it was running during a rebuild: restart it |

Do not kill another session's Java process. A leftover `runServer` JVM (ports 25565/25599) shares `run/config` with a
GameTest server and rewrites the server toml in a loop, flipping `Tuning` toggles mid-test: use a private copy. A running
`runClient` does the same to a smoke run's client toml (harmless).

## Writing GameTests

- The `empty` template is 9x7x6 with a barrier ring: blocks facing outward read as covered, and long rows spill into the
  neighbouring test. Use `empty_large` (48x20x48) for anything long.
- Mock players from `makeMockServerPlayerInLevel` make Create throw "sync_edge_group may not be sent to the client"
  intermittently: do not test advancement awards with them.
- Run something every tick with `EveryTick.run(helper, task)`, never `helper.onEachTick`: the vanilla method costs the square
  of the timeout (`GameTestTickingTest` fails it).
- The unit test classpath has no Minecraft: keep sim, recorder and synth classes free of `net.minecraft` imports.
- To see whether a block was sent (`SentBlocks.marked`), look in the same task that called `sendData`: the server sends and
  forgets the marks before the next task runs. A block entity's own tick marks it before the test's task looks.
- A forced chunk far from the test area ticks only once the chunks round it are generated and its entities read, both on
  other threads: in a full batch that took 319 ticks once. Start a far test's clock when its chunk ticks
  (`LoadedEdgeGameTests.ticking`), never at a fixed tick or when it is merely loaded (`hasChunk`).
- The GameTest server does not wait between ticks (an idle batch runs 20 ticks in 13 ms), so a tick count is no measure of
  work on other threads. Call `NormalPace.hold(level)` on each tick a test waits on chunk loading, saving or generation, and
  never on the ticks it measures an engine over.
- The 1.20.1 GameTest world runs with default game rules, unlike NeoForge's: weather cycles, fire ticks and burns out, mobs
  spawn. A test that changes the weather must put back a clear spell longer than the run (`StressWorldGameTests`), and a test
  that needs a flame must use it within a few seconds.

## In-game looks and sound

A green run says nothing about looks or sound. Short client runs, each opens a window (add `--offline`):
`runVisualSmokeTest -PsmokeScenes` (about 8 min), `-PsmokeEffects` (about 90 s, search the log for "SOUND SMOKE"),
`-PsmokeWear` (about 7 min;
  needs `wearMode = true` in that checkout's `run/config` server toml, or no damage is drawn). See `docs/SMOKE.md`. Report anything not looked at or listened to as unverified.

- `-PsmokeScenes` ends with `VisualSmokeTestScenes.newBlocks`. A vanilla comparator's `FACING` is its input side. A Ponder speech
  bubble can hide what a step is about: check the neighbouring frames. Crop `-PsmokeEffects` screenshots with Pillow before
  judging them.
- Sound: `SoundAssetsTest`, plus `soundCheck`/`soundReport` in `VisualSmokeTestEffects.effects` (the report lists events never
  started).
