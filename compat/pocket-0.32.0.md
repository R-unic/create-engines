# Pocket Sized 0.32.0: 0.0% (0/11), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
A pocketed engine keeps everything it saved: did not report
A coupled engine pocketed at rest starts where it is put: did not report
A spark engine pocketed at rest starts where it is put: did not report
An engine carried to the End starts there: did not report
A running coupled engine put back on its own plot keeps running: did not report
A running spark engine put back on its own plot keeps running: did not report
An engine runs at the smallest and largest sizes: did not report
An engine pocketed while running and set down on another plot keeps its drive train: Pocket Sized keeps Create's rotation links to the old plot, so a turning drive train comes apart (plain Create shafts do too)
An engine shrunk to the smallest size and left to gravity stays on the ground: it fell below the world in 6 of 6 tries (rows of plain shafts in 3 of 6)
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -3616871, -60, -12084371! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -3616801, -60, -12084371! both found: [BlockPos{x=-3616800, y=-58, z=-12084370}]
astarterfeelsasmuchstressasitssettingsays failed at -3616773, -60, -12084371! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -3616871, -60, -12084359! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -3616815, -60, -12084359! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -3616762, -60, -12084359! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -3616748, -60, -12084359! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -3616734, -60, -12084359! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at -3616843, -60, -12084305! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at -3616829, -60, -12084305! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at -3616815, -60, -12084305! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at -3616787, -60, -12084305! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -3616773, -60, -12084305! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -3616843, -60, -12084293! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -3616790, -60, -12084293! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -3616723, -60, -12084293! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -3616656, -60, -12084293! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -3616709, -60, -12084293! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@22aa4f59, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRat ...
analternatorsstressandchargefollowtheirsettings failed at -3616829, -60, -12084239! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -3616815, -60, -12084239! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@538f99b2, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, p ...
thelowestspeedaskedgovernsbesideagovernor failed at -3616801, -60, -12084239! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -3616787, -60, -12084239! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -3616790, -60, -12084227! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -3616737, -60, -12084227! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@3f21e922, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate= ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -3616723, -60, -12084227! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -3616695, -60, -12084227! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@1272e4ab, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, ...
apartwornbyhandisnotcountedaswearfromrunning failed at -3616871, -60, -12084173! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -3616857, -60, -12084173! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -3616843, -60, -12084173! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -3616829, -60, -12084173! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@33f32df9, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, f ...
~~~

And 303 more.

## Errors in the log

~~~text
[09Dec2026 20:37:05.854] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:05.855] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:52.326] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:37:52.327] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:52.328] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:37:52.329] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:52.330] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:52.331] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:37:52.332] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:52.333] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:52.334] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:52.335] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:37:52.336] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:52.337] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:52.338] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:52.339] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
~~~

And 1391 more.
