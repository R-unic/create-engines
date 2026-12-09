# Petrochem 1.3.3: 61.5% (8/13)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
An engine runs on its diesel: did not report
A spark engine runs on its gasoline: did not report
A spark engine runs on its kerosene: failed
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -9547675, -60, 7725694! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -9547605, -60, 7725694! both found: [BlockPos{x=-9547604, y=-58, z=7725695}]
astarterfeelsasmuchstressasitssettingsays failed at -9547577, -60, 7725694! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -9547675, -60, 7725706! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -9547619, -60, 7725706! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -9547566, -60, 7725706! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -9547552, -60, 7725706! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -9547538, -60, 7725706! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at -9547647, -60, 7725760! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at -9547633, -60, 7725760! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at -9547619, -60, 7725760! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at -9547591, -60, 7725760! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -9547577, -60, 7725760! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -9547647, -60, 7725772! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -9547594, -60, 7725772! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -9547527, -60, 7725772! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -9547460, -60, 7725772! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -9547513, -60, 7725772! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@365df76, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0 ...
analternatorsstressandchargefollowtheirsettings failed at -9547633, -60, 7725826! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -9547619, -60, 7725826! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@7e7d2a53, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pil ...
thelowestspeedaskedgovernsbesideagovernor failed at -9547605, -60, 7725826! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -9547591, -60, 7725826! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -9547594, -60, 7725838! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -9547541, -60, 7725838! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@3116081b, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0. ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -9547527, -60, 7725838! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -9547499, -60, 7725838! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@1e91a8ab, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, f ...
apartwornbyhandisnotcountedaswearfromrunning failed at -9547675, -60, 7725892! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -9547661, -60, 7725892! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -9547647, -60, 7725892! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -9547633, -60, 7725892! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@3d0babeb, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fil ...
~~~

And 298 more.

## Errors in the log

~~~text
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:12.122] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:32.505] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:41:32.506] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:41:32.507] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:41:32.508] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:41:32.509] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:41:32.510] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:41:32.511] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:41:32.512] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:41:32.513] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:41:32.514] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:41:32.515] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:41:32.516] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:41:32.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:41:32.518] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
~~~

And 731 more.
