# Electro Energetics 1.1.4: 60.0% (6/10)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
Its source Converter takes Forge Energy from a running Alternator: failed
A battery its Alternator is charging takes nothing back from the circuit: failed
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -5451508, -60, 8659127! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -5451438, -60, 8659127! both found: [BlockPos{x=-5451437, y=-58, z=8659128}]
astarterfeelsasmuchstressasitssettingsays failed at -5451410, -60, 8659127! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -5451508, -60, 8659139! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -5451452, -60, 8659139! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -5451399, -60, 8659139! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -5451385, -60, 8659139! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -5451371, -60, 8659139! The wire sees only the two open batteries' 200 sparks: 20000
asparkorastartercanstilldrawonthereservelast failed at -5451452, -60, 8659193! The three are one bank: 1
awirecanfillareservewhichfillsfirst failed at -5451466, -60, 8659193! The reserve fills first: 50.0, 0.0
anothermodswirechargesthewholebank failed at -5451480, -60, 8659193! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
abankaturningalternatorfeedstakesnothingfromawire failed at -5451424, -60, 8659193! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -5451410, -60, 8659193! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -5451480, -60, 8659205! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -5451427, -60, 8659205! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -5451360, -60, 8659205! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -5451293, -60, 8659205! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -5451346, -60, 8659205! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@226520f1, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate= ...
analternatorsstressandchargefollowtheirsettings failed at -5451466, -60, 8659259! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -5451452, -60, 8659259! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@6004bf26, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pil ...
thelowestspeedaskedgovernsbesideagovernor failed at -5451438, -60, 8659259! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -5451424, -60, 8659259! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -5451427, -60, 8659271! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -5451374, -60, 8659271! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@6a812b9a, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0. ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -5451360, -60, 8659271! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -5451332, -60, 8659271! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@185ad4b7, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, f ...
apartwornbyhandisnotcountedaswearfromrunning failed at -5451508, -60, 8659325! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -5451494, -60, 8659325! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -5451480, -60, 8659325! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -5451466, -60, 8659325! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@7f7c35c4, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fil ...
~~~

And 296 more.

## Errors in the log

~~~text
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.498] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:38:07.460] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:38:07.461] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:38:07.462] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:38:07.463] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:38:07.464] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:38:07.465] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:38:07.466] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:38:07.467] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:38:07.468] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:07.469] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:07.470] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:38:07.471] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:38:07.472] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:38:07.473] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
~~~

And 895 more.
