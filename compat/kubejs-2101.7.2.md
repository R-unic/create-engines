# KubeJS 2101.7.2: 80.9% (17/21)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
A server script is told when an engine starts running: failed
A server script can ask about a running engine: failed
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -12131820, -60, 2827648! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -12131750, -60, 2827648! both found: [BlockPos{x=-12131749, y=-58, z=2827649}]
astarterfeelsasmuchstressasitssettingsays failed at -12131722, -60, 2827648! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -12131820, -60, 2827660! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -12131764, -60, 2827660! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -12131711, -60, 2827660! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -12131697, -60, 2827660! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -12131683, -60, 2827660! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at -12131792, -60, 2827714! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at -12131778, -60, 2827714! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at -12131764, -60, 2827714! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at -12131736, -60, 2827714! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -12131722, -60, 2827714! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -12131792, -60, 2827726! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -12131739, -60, 2827726! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -12131672, -60, 2827726! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -12131605, -60, 2827726! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -12131658, -60, 2827726! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@5f694f94, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate ...
analternatorsstressandchargefollowtheirsettings failed at -12131778, -60, 2827780! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -12131764, -60, 2827780! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@6a2d3fc2, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pi ...
thelowestspeedaskedgovernsbesideagovernor failed at -12131750, -60, 2827780! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -12131736, -60, 2827780! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -12131739, -60, 2827792! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -12131686, -60, 2827792! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@6cdfac1f, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0 ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -12131672, -60, 2827792! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -12131644, -60, 2827792! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@66994027, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false,  ...
apartwornbyhandisnotcountedaswearfromrunning failed at -12131820, -60, 2827846! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -12131806, -60, 2827846! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -12131792, -60, 2827846! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -12131778, -60, 2827846! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@18983eda, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fi ...
~~~

And 295 more.

## Errors in the log

~~~text
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:28.713] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:51.797] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:39:51.798] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:39:51.799] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:39:51.800] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:39:51.801] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:39:51.802] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:39:51.803] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:39:51.804] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:39:51.805] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:39:51.806] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:39:51.807] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:39:51.808] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:39:51.809] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:39:51.810] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
~~~

And 884 more.
