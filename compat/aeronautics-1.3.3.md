# Aeronautics 1.3.3: 84.2% (16/19)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
An engine runs on a moving structure: failed
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at 9667742, -60, -6455121! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at 9667812, -60, -6455121! both found: [BlockPos{x=9667813, y=-58, z=-6455120}]
astarterfeelsasmuchstressasitssettingsays failed at 9667840, -60, -6455121! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at 9667742, -60, -6455109! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at 9667798, -60, -6455109! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at 9667851, -60, -6455109! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at 9667865, -60, -6455109! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at 9667879, -60, -6455109! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at 9667770, -60, -6455055! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at 9667784, -60, -6455055! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at 9667798, -60, -6455055! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at 9667826, -60, -6455055! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at 9667840, -60, -6455055! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at 9667770, -60, -6455043! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at 9667823, -60, -6455043! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at 9667890, -60, -6455043! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at 9667957, -60, -6455043! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at 9667904, -60, -6455043! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@54b187aa, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate= ...
analternatorsstressandchargefollowtheirsettings failed at 9667784, -60, -6454989! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at 9667798, -60, -6454989! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@4e2986ea, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pil ...
thelowestspeedaskedgovernsbesideagovernor failed at 9667812, -60, -6454989! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at 9667826, -60, -6454989! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at 9667823, -60, -6454977! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at 9667876, -60, -6454977! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@11a6bd90, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0. ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at 9667890, -60, -6454977! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at 9667918, -60, -6454977! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@79ff01b7, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, f ...
apartwornbyhandisnotcountedaswearfromrunning failed at 9667742, -60, -6454923! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at 9667756, -60, -6454923! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at 9667770, -60, -6454923! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at 9667784, -60, -6454923! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@1db4c040, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fil ...
~~~

And 297 more.

## Errors in the log

~~~text
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:39:52.714] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:25.615] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:25.616] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:25.617] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:25.618] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:25.619] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:25.620] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:25.621] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:25.622] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:25.623] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:25.624] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:25.625] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:25.626] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:40:25.627] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:25.628] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
~~~

And 994 more.
