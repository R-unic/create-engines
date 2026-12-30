# Pocket Sized 0.32.0: did not finish

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/52657575069), with its logs and reports.

**No score:** did not finish. What the run left behind is below.

## Failed GameTests

~~~text
arevvedrotarywithatransmissioncarriedintoastructurekeepsbothsidescurrent failed at 7601131, -60, 4012027! At tick 1604 (game time 6407) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.012528126, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubricati ...
arevvedrotarywithaloopcarriedintoastructureisneverdrivenbyit failed at 7601184, -60, 4012027! At tick 1604 (game time 6407) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.012528126, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.515, st ...
arevvedrotarycarriedintoastructurekeepsitsshaftcurrent failed at 7601078, -60, 4012081! At tick 1604 (game time 6424) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.012528126, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.515, starterE ...
~~~

## Errors in the log

~~~text
[30Dec2026 01:57:38.574] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "arevvedrotarywithaloopcarriedintoastructureisneverdrivenbyit
[30Dec2026 01:57:38.574] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
[30Dec2026 01:57:38.629] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "arevvedrotarycarriedintoastructurekeepsitsshaftcurrent
[30Dec2026 01:57:38.629] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
[30Dec2026 01:57:45.254] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "arevvedrotarywithatransmissioncarriedintoastructurekeepsbothsidescurrent
[30Dec2026 01:57:45.254] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
[30Dec2026 02:03:35.105] [Server thread/ERROR] [net.minecraft.server.MinecraftServer/]: Encountered an unexpected exception
[30Dec2026 02:03:35.114] [Server thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID cb670d1f-780f-4987-820b-2bd72791ae95
[30Dec2026 02:03:35.115] [Server thread/ERROR] [net.minecraft.server.MinecraftServer/]: This crash report has been saved to: /home/runner/work/create-engines/create-engines/run/gametest-pocket/crash-reports/crash-2026-12-30_02.03.35-server.txt
[30Dec2026 02:03:35.116] [Server thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 63d6471e-35e5-43f2-a0b3-3aa99ec39f55
[30Dec2026 02:03:35.116] [Server thread/ERROR] [net.minecraft.gametest.framework.GameTestServer/]: Game test server crashed
---- Minecraft Crash Report ----
~~~
