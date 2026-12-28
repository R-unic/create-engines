# Atmospherics 2.1.0: 77.7% (7/9)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/52302912656), with its logs and reports.

## Failed GameTests

~~~text
ashaftputbackintoarevvinglineturnsatthecurrentspeed failed at 2973397, -60, -14642841! At tick 1502 (game time 6373) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.008883537, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.582, starterEn ...
~~~

## Errors in the log

~~~text
[28Dec2026 13:18:29.730] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "ashaftputbackintoarevvinglineturnsatthecurrentspeed
[28Dec2026 13:18:29.731] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
~~~
