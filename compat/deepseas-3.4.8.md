# Deep Seas 3.4.8: 77.7% (7/9)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/52611356460), with its logs and reports.

## Failed GameTests

~~~text
arevvedrotarywithatransmissioncarriedintoastructurekeepsbothsidescurrent failed at 8885231, -60, -8881075! At tick 1604 (game time 7019) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.012528126, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubricat ...
arevvedrotarywithaloopcarriedintoastructureisneverdrivenbyit failed at 8885284, -60, -8881075! At tick 1604 (game time 7019) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.012528126, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.515, s ...
arevvedrotarycarriedintoastructurekeepsitsshaftcurrent failed at 8885178, -60, -8881021! At tick 1604 (game time 7034) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.012528126, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.515, starter ...
~~~

## Errors in the log

~~~text
[29Dec2026 21:05:34.880] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "arevvedrotarywithaloopcarriedintoastructureisneverdrivenbyit
[29Dec2026 21:05:34.881] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
[29Dec2026 21:05:34.918] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "arevvedrotarycarriedintoastructurekeepsitsshaftcurrent
[29Dec2026 21:05:34.919] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
[29Dec2026 21:05:41.770] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "arevvedrotarywithatransmissioncarriedintoastructurekeepsbothsidescurrent
[29Dec2026 21:05:41.770] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
~~~
