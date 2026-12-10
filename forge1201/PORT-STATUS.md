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
- `data.py` also ships the structures, `cam_profiles`, `part_effects` and NeoForge's furnace fuel map (read by
  `shim/FurnaceFuels`: soot burns); a data folder it does not know fails the build. `build.gradle` copies the fluid data
  maps and `config_presets`. `assets.py OUT` ships the assets, NeoForge model extensions under Forge names, and fails when a
  blockstate or model names a `create_engines` model or texture that is not shipped.

- `audit_rules.py` holds the client audit's and visual smoke test's rewrites (added to `rules.FILE_RULES`); `HARNESS`
  there names the harness sources that also get `transforms.gametest_calls`. `resources/create_engines.client.mixins.json`
  is the client mixin config; `port.py` checks both configs against the main build's.

## Checks

- Compile: `../gradlew --project-dir . compileJava -Pgenerated`, then `python errors.py LOG`.
- GameTests: `../gradlew --project-dir . runGameTestServer -Pgenerated` (in the background), then grep the log for
  "required tests". The task can say BUILD SUCCESSFUL with failures; trust the count.
- Client audit: `../gradlew --project-dir . runSmokeAudit -Pgenerated` (a compat row: `runSmokeAuditJei -Pgenerated -Pjei`) (in the background; opens a game window for about
  3 minutes). `verifyClientSmoke` runs after it and prints the verdict; the full report, by category, is
  `run/smoke-client/smoke/client/report.txt` (the verdict lumps the game's checks under one `game` row).
- Library lookups for 1.20.1: `python tools/ce_lib.py --port ...` (Create's jar there is in SRG names).
- The built jar (wave 6): `../gradlew --project-dir . jarServer jarClient -Pgenerated` (in the background, about 6
  minutes). The jar to test or hand out is `build/libs/create_engines-<version>-1.20.1.jar` (reobfJar's; the one in
  `build/devlibs` is in Mojang's names and runs nowhere but the dev runs). `jarServer` is the main build's `JarServer`
  against a Forge 47 server install (`../../ce-server-test/forge1201-server`, `-PserverInstall`; made with Forge's
  installer `--installServer`, Create's `-all` jar from maven.createmod.net in its `mods`, the EULA accepted there by the
  author on 2026-12-08). `jarClient` (`jar_client.py`) launches a real client from Forge's `--installClient` folder
  (`../../ce-server-test/forge1201-client`, `-PclientInstall`; vanilla's libraries are fetched once, the assets read from
  the Gradle cache) offline, opens the world `jarServer` left, closes the window, and checks every mixin applied.
  Both run with `-Dmixin.debug.countInjections=true`: the configs' `defaultRequire 0` would otherwise hide an injector
  whose SRG target the refmap does not resolve. Reports: `run/jar-server/report/report.txt`, `run/jar-client/report/report.txt`.

## State (2026-12-08)

- Waves 0 to 5 done; wave 6's jar half done (below), and of its compat rows, JEI's. 100 of the main build's GameTest classes are carried (`KEEP` in `port.py`): every one that names no
  optional mod, Sable, the engine flywheel parts or the client, and wave 3's recipe, advancement and command classes.
- Wave 3: packets go on one `SimpleChannel` (`shim/PayloadRegistrar`); `PacketRoundTripGameTests` sends every registered
  payload through its encoder and decoder. `DataLoadGameTests` checks every shipped recipe, advancement and loot table
  loaded (1.20.1 skips a bad file with only a log line). `CodecFuzzGameTests` is not carried: its subjects are 1.21 codecs
  (stream codecs of recipes, `SimpleFluidContent`) the port does not have.
- Wave 5: the client audit (`client/smoke/`, `smoke/`) and the visual smoke test are carried; `ShowcaseRun*` is not.
  `overlay/.../client/smoke/IntegrationAudit.java` and `RecipeViewerAudit.java` are its no-mod path until wave 6 carries
  the integrations. `creativeTabListsEachItemOnce` is not a GameTest on the port (1.20.1 builds tab contents only on a
  client): `porttest/.../CreativeTabOnce` runs its checks inside the audit. `GoggleOverlayMixin` is ported by hand (Create
  6.0.8 hands `renderOverlay` the screen size). `assets.py` leaves out `ponder/flywheel.nbt`. The port's jar leaves out
  the harnesses, as the main build's does.
- The port's only change to another mod (approved by the author, 2026-12-08): `overlay/.../mixin/CreateSpeedToleranceMixin.java` gives Create 6.0.8 the 1e-4
  speed tolerance 6.0.10 has, only where one side is the mod's block (a transmission broke itself without it; see
  `docs/PORTS.md`, "What may differ").
- Wave 6, the JEI row: `compat_rules.py` holds the compat rewrites and `KEEP` (compat sources are otherwise left out);
  JEI's plugin is carried, built against JEI 15.75.0.244 for 1.20.1 (`jei_version`), whose API has nearly all of JEI 19's
  page calls: only `ForgeTypes` for `NeoForgeTypes` and the refining page's recipe type (the shim `RecipeHolder`, under
  the same id) differ. The main build's `RecipeViewerAudit` replaces the stand-in. JEI 15.75 requires `mezz_config`
  (0.7.1), which the row loads with it. `IntegrationAudit` is the main build's (see the integration rows below).
- Wave 6, the jar: `mods.toml` carries the main build's name, logo, authors and description; the version is
  `mod_version` in `gradle.properties` (`2.9.0-rc` for now, a test build: the release number is the author's, roadmap open
  question 4). The jar's manifest names both mixin configs (`MixinConfigs`), without which Forge 47 loads none of them
  outside the dev runs. `assets.py` also leaves out the two flywheels' blockstates and item models (the jar named blocks it
  does not register); their block models stay, as `CEPartialModels` still declares the flywheel partials.

## Last run (2026-12-08)

- **All 751 required GameTests pass**, none optional (`OPTIONAL_UNTIL` is empty), with the harness classes now in the
  server's tree. `StructureFilesGameTests` reads every shipped Ponder scene and template and finds every block they name.
  The log's two ERROR lines are not the mod's: the flat world's empty `generator-settings` ("No key layers") and Create's
  "Failed to remove config create-server.toml from tracker" at shutdown (cause not looked into). A run takes about 6 minutes.
- **The client audit passes**: 2,274 checks, none failed, 175 Ponder storyboards played, 71 gallery blocks (the main
  build's 73 less the two flywheels). Skips: no battery near the player (the main build skips it too), flywheel goggles.
  Two log warnings, both Forge 47's "Correcting" as it writes a new config file (it does so for every mod's new file).
  The fourth thread churn break took 48 ticks to bring its note back (main build: 2); inside the audit's limit, one run.
- A plain `runClient` reaches the title screen with no error and no model, blockstate or texture warning.
- **The JEI row passes** (`runSmokeAuditJei -Pgenerated -Pjei`, report in `run/smoke-client-jei`): 2,277 checks, none
  failed; JEI was given every page (8 refining routes, 7 fuels, 17 parts). 
- **The EMI row passes** (`runSmokeAuditEmi -Pgenerated -Pemi`, EMI 1.1.24+1.20.1, report in `run/smoke-client-emi`): 2,311 game checks, none
  failed; 8 refining routes shown. 1.20.1's EMI has `ForgeEmiStack` only (no ingredient helper: a tag's fluids go in as a list of
  stacks) and backs a page with the recipe, not a holder (`compat_rules.py`). EMI itself logs 800 ERRORs for its own vanilla brewing
  pages (ids with no leading `/`); they are allowed in `forge1201/log-allowlist-port.txt`, the port's own list, which the `portAllowlist`
  task joins to the main build's for the port's verify tasks.
- **The jar runs on a real Forge 1.20.1 server and client.** `jarServer`: every block with a blockstate placed and
  ticking, the diesel, spark and rotary fixtures built from console commands turn on both boots, `/ce api` answers, no
  failure; one warning, Forge's "Correcting" as it writes the new server config. `jarClient`: the client opens that world
  and closes cleanly with no crash and no mixin, refmap, model or mod error; 11 of the 12 mixins applied, the twelfth
  (`GameTestStartMixin`) is for GameTests only (`NOT_IN_PLAY`). Not checked: how it looks (no screenshot is judged), a
  client joining the dedicated server, and any optional mod.

## Wave 6, the integration rows (2026-12-09)

- **Jade, Curios, CC: Tweaked and KubeJS are carried** and each row passes (`runSmokeAuditJade -Pjade`, `...Curios -Pcurios`, `...Cc -Pcc`,
  `...Kubejs -Pkubejs`; mods by Modrinth version id in `gradle.properties`: Jade 11.13.3, Curios 5.14.1, CC: Tweaked 1.122.0, KubeJS
  2001.6.5-build.26 with Rhino and Architectury). The main build's own `IntegrationAudit` now runs (the stand-in is gone);
  `compat_rules.py` holds the rewrites: KubeJS 6's `EventJS`, a `KubeJSPlugin` class and `BindingsEvent`; CC asks a registered
  peripheral provider (`overlay/.../ComputerCraftCompat`, registered from `CreateEngines` when CC is loaded, and the audit asks
  `Peripherals.getPeripheral`); Curios' inventory is a `LazyOptional`. `kubejs.plugins.txt` ships. The Curios stub overlay is deleted.
- The CC row failed twice on the audit's timing checks (server 410 and 491 ticks in 1000 client ticks during the churn; once also
  the note gap), then passed with the code unchanged, and a run with the provider switched off passed those checks too. Cause not
  found; the limits are untouched. If it comes back, look at the machine's load first.

## Wave 7 so far (2026-12-09)

- 12 more GameTest classes carried (`KEEP`): **all 815 (before the Stress classes) required tests pass** (a run is about 15 minutes now).
- `shim/StrictFields` (applied to `CEDataMaps` by a `rules.FILE_RULES` entry): 1.20.1's `optionalFieldOf` reads a bad value as
  absent and takes the default, so `PartStatsProperties` accepted `inertia: 0`; 1.21 refuses the entry.
- `StressGameTests` and `StressWorldGameTests` carried: **all 831 required tests pass** (11m44s). The earlier "hang" was not one: the
  block-state walk makes blocks drop themselves (~72,000 items, never ticked there), and on 1.20.1 each later `ItemEntity` tick
  checked collisions against all of them, so the server fell 17,000 ticks behind. A `rules.FILE_RULES` entry sweeps the drops
  after each state. `CE_PORT_ONLY=ClassA,ClassB` (env var) carries only those test classes so one runs alone; delete
  `build/ported` first, Gradle does not see the variable.

## NeoForge 1.20.1 (47.1.106), 2026-12-09

- The unchanged `2.9.0-rc` jar runs on NeoForge 47.1.106 (it keeps Forge's `net.minecraftforge` packages and `mods.toml`). Both
  halves of the jar check passed: `JarServer` (14 pass, 1 warn: Forge's first-run "config corrected" line, 0 fail) and
  `jar_client.py` (reached the world, 11 of 12 mixins applied, the twelfth is the expected `GameTestStartMixin`).
- Installs: `../../ce-server-test/neoforge1201-server` and `neoforge1201-client` (NeoForge's installer, `--installServer` and
  `--installClient`; the EULA accepted by the author on 2026-12-09). The `java` on PATH here is a 32-bit Java 8 that cannot start
  it; use Java 17 (Gradle's copy in `~/.gradle/jdks`).
- A regular row: `../gradlew --project-dir . jarServer jarClient -Pgenerated -Pneoforge` (`neoforge_1201_version` in
  `gradle.properties`; reports in `run/jar-server-neo` and `run/jar-client-neo`). Passed through Gradle, 3m49s.
- The dev environment runs on NeoForge too: `-Pneoforge` on `runGameTestServer`, `runSmokeAudit*` etc. sets `neoForgeVersion` (artifact
  `1.20.1-47.1.106`) instead of Forge's; run folders get a `-neo` suffix (`run/gametest-neo`, `run/smoke-client-neo`), so Forge's
  reports stay. Only `runGameTestServer` has been run so far (2026-12-09, ~12 min): 2 required failures in each of two full runs,
  and none is the loader's. (1) `aServerFileFromBeforeTheTopicSectionsKeepsItsValuesWhenCorrected`: master's committed test
  lacks `transmission` in its expected sections (499419ca added the section; the fix is uncommitted in the main checkout), red on
  Forge too. (2) `aRunningAlternatorWithNothingToChargeAllocatesNothingATick`: 64 bytes a tick on Forge and on NeoForge alone
  (a new test since the last Forge run; likely 1.20.1's `LazyOptional` capability lookups; not looked into). (3) `aSourceOnATowerBurnsOutAboveAFlame`
  failed in the first full NeoForge run only; passes alone on both loaders and in the second full run, so flaky (cause not looked into).
- Not run on NeoForge: the client audit and the compat rows.

## Next

1. Wave 6's second half: the optional mods, one compat row at a time (PORTS.md lists them), replacing the two stand-in
   audits. Each row needs its compat package ported to that mod's 1.20.1 API (`compat/` and `client/compat/` are in
   `EXCLUDE_DIRS`; add each to `compat_rules.py`) and a run with that mod in the port's build (as `-Pjei` does). JEI is
   done. Suggested order for the rest, cheapest API gap first: done (EMI, Jade, Curios,
   CC: Tweaked, KubeJS). Then
   Diesel Generators, TFMG and Pollution of the Realms, which need only a run.
2. Not yet run: the visual smoke test (`-Dcreate_engines.visualSmokeTest`; compiles, no run config on the port), pitest,
   the compat rows, `SmokeAuditGameTests` (its `ServerAudit` now compiles on the port, the class is not in `KEEP`).
3. Classes still left out for good reasons: the Sable ones (`EngineHealthGameTests`, `LoadedEdgeGameTests`,
   `MovedBlockDropGameTests`; no 1.20.1 Sable), `OwnPartGameTests` (`FlywheelSpec`, excluded flywheel parts), the
   compat, Pocket, tutorial, smoke and stress-world classes (waves 6 and 7).

## Master merged in (2026-12-09)

- `master` (through the used-oil Flare Stack) is merged into `port-wave0`. The stub `PollutionCompat` gained `releaseAbove`
  (the Flare Stack's call; nothing on the port, as `release`). `FlareStackOilGameTests` is not carried yet (it needs the pollution
  mod's air, which the port does not wire up).
- `aServerFileFromBeforeTheTopicSectionsKeepsItsValuesWhenCorrected` had master's stale list (no `transmission`); the same
  one-line fix is in this branch's `CrossoverGameTests`.
- `shim/BlockCapabilityCache` keeps the last present capability and uses `getChunkNow` in place of `Level.isLoaded` (which
  allocates 24 bytes a call on 1.20.1, measured), and a `rules.FILE_RULES` entry does the same in `TouchingBatteries`.
- `aRunningAlternatorWithNothingToChargeAllocatesNothingATick`: passes in a full Forge run, but run alone (`CE_PORT_ONLY`) it
  reads 64 bytes a tick, and with the measuring code added it read 3. The allocation is not in the capability lookups, the
  ghost check, Create's tick or the config reads (each measured); it is JIT-dependent on Java 17. Cause not found; the limit is untouched.

## Publishing (2026-12-10)

- `publish.yml` builds and uploads this jar beside the main one on every tag (job `port`, `-Pmod_version` from the tag; channel
  from the release record). The `2.9.0-rc` in `gradle.properties` is for local builds only. CI runs `build` and nothing else here.
- `overlay/.../CEComponents.java` gained `SEAL_LEAK` (the port did not compile after the diesel runaway). `build -Pgenerated` is
  green from a clean export; GameTests and the client audit have not been run since.
