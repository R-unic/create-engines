# Low-Heated 6.0.10-4: 83.3% (10/12)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at 534015, -60, -8501725! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at 534085, -60, -8501725! both found: [BlockPos{x=534086, y=-58, z=-8501724}]
astarterfeelsasmuchstressasitssettingsays failed at 534113, -60, -8501725! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at 534015, -60, -8501713! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at 534071, -60, -8501713! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at 534124, -60, -8501713! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at 534138, -60, -8501713! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at 534152, -60, -8501713! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at 534043, -60, -8501659! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at 534057, -60, -8501659! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at 534071, -60, -8501659! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at 534099, -60, -8501659! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at 534113, -60, -8501659! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at 534043, -60, -8501647! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at 534096, -60, -8501647! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at 534163, -60, -8501647! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at 534230, -60, -8501647! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at 534177, -60, -8501647! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@dc4a9f6, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0. ...
analternatorsstressandchargefollowtheirsettings failed at 534057, -60, -8501593! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at 534071, -60, -8501593! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@1a862be5, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilo ...
thelowestspeedaskedgovernsbesideagovernor failed at 534085, -60, -8501593! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at 534099, -60, -8501593! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at 534096, -60, -8501581! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at 534149, -60, -8501581! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@120ac423, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0 ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at 534163, -60, -8501581! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at 534191, -60, -8501581! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@517cf4ea, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fi ...
apartwornbyhandisnotcountedaswearfromrunning failed at 534015, -60, -8501527! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at 534029, -60, -8501527! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at 534043, -60, -8501527! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at 534057, -60, -8501527! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@31a5dbfe, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, filt ...
~~~

And 294 more.

## Errors in the log

~~~text
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:42.121] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:59.872] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:39:59.873] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:39:59.874] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:39:59.875] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:39:59.876] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:39:59.877] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:39:59.878] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:39:59.879] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:39:59.880] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:39:59.881] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:39:59.882] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:39:59.883] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:39:59.884] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:39:59.885] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
~~~

And 637 more.
