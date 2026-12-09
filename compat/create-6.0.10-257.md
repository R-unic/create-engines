# Create 6.0.10-257: 84.6% (11/13)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -6883577, -60, -5342594! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -6883507, -60, -5342594! both found: [BlockPos{x=-6883506, y=-58, z=-5342593}]
astarterfeelsasmuchstressasitssettingsays failed at -6883479, -60, -5342594! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -6883577, -60, -5342582! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -6883521, -60, -5342582! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -6883468, -60, -5342582! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -6883454, -60, -5342582! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -6883440, -60, -5342582! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at -6883549, -60, -5342528! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at -6883535, -60, -5342528! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at -6883521, -60, -5342528! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at -6883493, -60, -5342528! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -6883479, -60, -5342528! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -6883549, -60, -5342516! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -6883496, -60, -5342516! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -6883429, -60, -5342516! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -6883362, -60, -5342516! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -6883415, -60, -5342516! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@25c450f3, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate ...
analternatorsstressandchargefollowtheirsettings failed at -6883535, -60, -5342462! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -6883521, -60, -5342462! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@5d5687e6, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pi ...
thelowestspeedaskedgovernsbesideagovernor failed at -6883507, -60, -5342462! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -6883493, -60, -5342462! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -6883496, -60, -5342450! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -6883443, -60, -5342450! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@7d39f2d4, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0 ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -6883429, -60, -5342450! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -6883401, -60, -5342450! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@1ed7fd23, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false,  ...
apartwornbyhandisnotcountedaswearfromrunning failed at -6883577, -60, -5342396! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -6883563, -60, -5342396! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -6883549, -60, -5342396! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -6883535, -60, -5342396! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@161f299d, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fi ...
~~~

And 294 more.

## Errors in the log

~~~text
[09Dec2026 20:36:13.124] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.124] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:13.125] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:31.895] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:36:31.896] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x7)
[09Dec2026 20:36:31.897] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:36:31.898] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:36:31.899] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:36:31.900] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:36:31.901] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:36:31.902] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:36:31.903] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:36:31.904] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:36:31.905] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:36:31.906] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:36:31.907] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:36:31.908] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
~~~

And 538 more.
