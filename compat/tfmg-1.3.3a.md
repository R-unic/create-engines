# TFMG 1.3.3a: 73.9% (17/23)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
An engine runs on its diesel: failed
A spark engine runs on its gasoline: failed
A spark engine runs on its kerosene: failed
A spark engine runs on its naphtha: failed
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at 7339991, -60, 7647479! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at 7340061, -60, 7647479! both found: [BlockPos{x=7340062, y=-58, z=7647480}]
astarterfeelsasmuchstressasitssettingsays failed at 7340089, -60, 7647479! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at 7339991, -60, 7647491! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at 7340047, -60, 7647491! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at 7340100, -60, 7647491! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at 7340114, -60, 7647491! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at 7340128, -60, 7647491! The wire sees only the two open batteries' 200 sparks: 20000
awirecanfillareservewhichfillsfirst failed at 7340033, -60, 7647545! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at 7340047, -60, 7647545! The three are one bank: 1
anothermodswirechargesthewholebank failed at 7340019, -60, 7647545! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
abankaturningalternatorfeedstakesnothingfromawire failed at 7340075, -60, 7647545! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at 7340089, -60, 7647545! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at 7340019, -60, 7647557! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at 7340072, -60, 7647557! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at 7340139, -60, 7647557! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at 7340206, -60, 7647557! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at 7340153, -60, 7647557! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@468aa114, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0 ...
analternatorsstressandchargefollowtheirsettings failed at 7340033, -60, 7647611! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at 7340047, -60, 7647611! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@e056f91, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot ...
thelowestspeedaskedgovernsbesideagovernor failed at 7340061, -60, 7647611! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at 7340075, -60, 7647611! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at 7340072, -60, 7647623! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at 7340125, -60, 7647623! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@3c41a625, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0 ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at 7340139, -60, 7647623! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at 7340167, -60, 7647623! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@55732484, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fi ...
apartwornbyhandisnotcountedaswearfromrunning failed at 7339991, -60, 7647677! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at 7340005, -60, 7647677! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at 7340019, -60, 7647677! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at 7340033, -60, 7647677! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@1000ce92, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, filt ...
~~~

And 297 more.

## Errors in the log

~~~text
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:13.536] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:43.427] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:41:43.428] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:41:43.429] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:41:43.430] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:41:43.431] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:41:43.432] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:41:43.433] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:41:43.434] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:41:43.435] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:41:43.436] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:41:43.437] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:41:43.438] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:41:43.439] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:41:43.440] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
~~~

And 1025 more.
