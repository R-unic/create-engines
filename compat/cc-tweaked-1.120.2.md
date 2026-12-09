# CC: Tweaked 1.120.2: 71.4% (15/21)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
A computer's program reads a running engine: did not report
A computer reads a battery's charge: did not report
A computer reads an oil sump's tanks: did not report
A computer reads a transmission's gear: a transmission offers a computer no method
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -14344321, -60, -9380932! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -14344251, -60, -9380932! both found: [BlockPos{x=-14344250, y=-58, z=-9380931}]
astarterfeelsasmuchstressasitssettingsays failed at -14344223, -60, -9380932! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -14344321, -60, -9380920! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -14344265, -60, -9380920! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -14344212, -60, -9380920! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -14344198, -60, -9380920! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -14344184, -60, -9380920! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at -14344293, -60, -9380866! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at -14344279, -60, -9380866! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at -14344265, -60, -9380866! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at -14344237, -60, -9380866! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -14344223, -60, -9380866! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -14344293, -60, -9380854! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -14344240, -60, -9380854! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -14344173, -60, -9380854! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -14344106, -60, -9380854! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -14344159, -60, -9380854! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@5ea54bf6, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRat ...
analternatorsstressandchargefollowtheirsettings failed at -14344279, -60, -9380800! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -14344265, -60, -9380800! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@72b5e0, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pil ...
thelowestspeedaskedgovernsbesideagovernor failed at -14344251, -60, -9380800! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -14344237, -60, -9380800! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -14344240, -60, -9380788! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -14344187, -60, -9380788! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@1012441c, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate= ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -14344173, -60, -9380788! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -14344145, -60, -9380788! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@774b677f, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, ...
apartwornbyhandisnotcountedaswearfromrunning failed at -14344321, -60, -9380734! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -14344307, -60, -9380734! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -14344293, -60, -9380734! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -14344279, -60, -9380734! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@6f003ced, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, f ...
~~~

And 296 more.

## Errors in the log

~~~text
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:00.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:40:26.971] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:40:26.972] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:26.973] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:26.974] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:26.975] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:40:26.976] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:26.977] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:26.978] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:26.979] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:26.980] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:26.981] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:26.982] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:40:26.983] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:40:26.984] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
~~~

And 988 more.
