# CC: Tweaked 1.120.2: did not finish

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/52678687435), with its logs and reports.

**No score:** did not finish. What the run left behind is below.

## Failed GameTests

~~~text
ashaftputbackintoarevvinglineturnsatthecurrentspeed failed at 13133747, -60, 12648958! At tick 1578 (game time 6362) the engine stopped: fuel 250, oil 250, battery 199.56783, raining false, wear mode false, speed limit 1024, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.19619861, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.55854255, s ...
~~~

## Errors in the log

~~~text
[30Dec2026 04:30:54.409] [Server thread/ERROR] [net.minecraft.Util/]: Error saving [1 minecraft:writable_book]. Original cause: java.lang.IllegalStateException: String "ashaftputbackintoarevvinglineturnsatthecurrentspeed
[30Dec2026 04:30:54.409] [Server thread/ERROR] [net.minecraft.world.level.chunk.LevelChunk/]: A BlockEntity type net.minecraft.world.level.block.entity.LecternBlockEntity has thrown an exception trying to write state. It will not persist, Report this to the mod author
~~~
