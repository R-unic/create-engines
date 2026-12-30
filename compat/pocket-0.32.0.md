# Pocket Sized 0.32.0: did not finish

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/52644827125), with its logs and reports.

**No score:** did not finish. What the run left behind is below.

## Failed GameTests

~~~text
arevvedrotarywithatransmissioncarriedintoastructurekeepsbothsidescurrent failed at -136886, -60, 4004822! At tick 1604 (game time 6373) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.012528126, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubricati ...
arevvedrotarywithaloopcarriedintoastructureisneverdrivenbyit failed at -136833, -60, 4004822! At tick 1604 (game time 6373) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.012528126, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.515, st ...
arevvedrotarycarriedintoastructurekeepsitsshaftcurrent failed at -136939, -60, 4004876! At tick 1604 (game time 6373) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.012528126, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.515, starterE ...
~~~

## Errors in the log

~~~text
[30Dec2026 00:28:19.991] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "arevvedrotarywithaloopcarriedintoastructureisneverdrivenbyit
[30Dec2026 00:28:19.992] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
[30Dec2026 00:28:20.017] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "arevvedrotarycarriedintoastructurekeepsitsshaftcurrent
[30Dec2026 00:28:20.017] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
[30Dec2026 00:28:26.826] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "arevvedrotarywithatransmissioncarriedintoastructurekeepsbothsidescurrent
[30Dec2026 00:28:26.826] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
[30Dec2026 00:34:07.823] [Server thread/ERROR] [net.minecraft.server.MinecraftServer/]: Encountered an unexpected exception
[30Dec2026 00:34:07.831] [Server thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 409cb84c-456d-4bcb-a989-0b291073a1e9
[30Dec2026 00:34:07.831] [Server thread/ERROR] [net.minecraft.server.MinecraftServer/]: This crash report has been saved to: /home/runner/work/create-engines/create-engines/run/gametest-pocket/crash-reports/crash-2026-12-30_00.34.07-server.txt
[30Dec2026 00:34:07.833] [Server thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 379b0b3e-42ef-4f43-a7e3-5923a3c06148
[30Dec2026 00:34:07.833] [Server thread/ERROR] [net.minecraft.gametest.framework.GameTestServer/]: Game test server crashed
---- Minecraft Crash Report ----
~~~
