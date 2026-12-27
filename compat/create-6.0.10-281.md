# Create 6.0.10-281: 96.4% (27/28)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/52033900628), with its logs and reports.

## Failed GameTests

~~~text
ashaftputbackintoarevvinglineturnsatthecurrentspeed failed at 8911417, -60, 6483751! At tick 1507 (game time 6321) the engine stopped: fuel 250, oil 250, battery 200.0, EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.007995183, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=3, inertia=0.71, lubrication=0.54, starterEngaged=false, firingAngles=[F@7d9b5e80, lines=1, thinn ...
~~~
