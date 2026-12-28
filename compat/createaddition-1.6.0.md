# Crafts & Additions 1.6.0: 81.8% (9/11)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/52222165853), with its logs and reports.

## Failed GameTests

~~~text
ashaftputbackintoarevvinglineturnsatthecurrentspeed failed at 4226127, -60, 389081! At tick 1602 (game time 6394) the engine stopped: fuel 250, oil 250, battery 200.0, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.011317325, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.5, starterEngaged ...
~~~

## Errors in the log

~~~text
[28Dec2026 04:26:45.114] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "ashaftputbackintoarevvinglineturnsatthecurrentspeed
[28Dec2026 04:26:45.114] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
~~~
