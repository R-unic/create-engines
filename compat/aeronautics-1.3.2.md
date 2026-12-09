# Aeronautics 1.3.2: 84.2% (16/19)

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
everyconfigsettingatitsextremesleavesanenginesane failed at 2715114, -60, 902298! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at 2715184, -60, 902298! both found: [BlockPos{x=2715185, y=-58, z=902299}]
astarterfeelsasmuchstressasitssettingsays failed at 2715212, -60, 902298! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at 2715114, -60, 902310! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at 2715170, -60, 902310! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at 2715223, -60, 902310! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at 2715237, -60, 902310! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at 2715251, -60, 902310! The wire sees only the two open batteries' 200 sparks: 20000
asparkorastartercanstilldrawonthereservelast failed at 2715170, -60, 902364! The three are one bank: 1
awirecanfillareservewhichfillsfirst failed at 2715156, -60, 902364! The reserve fills first: 50.0, 0.0
anothermodswirechargesthewholebank failed at 2715142, -60, 902364! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
abankaturningalternatorfeedstakesnothingfromawire failed at 2715198, -60, 902364! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at 2715212, -60, 902364! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at 2715142, -60, 902376! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at 2715195, -60, 902376! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at 2715262, -60, 902376! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at 2715329, -60, 902376! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at 2715276, -60, 902376! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@79a6d4b4, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0. ...
analternatorsstressandchargefollowtheirsettings failed at 2715156, -60, 902430! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at 2715170, -60, 902430! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@5abeebf3, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot ...
thelowestspeedaskedgovernsbesideagovernor failed at 2715184, -60, 902430! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at 2715198, -60, 902430! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at 2715195, -60, 902442! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at 2715248, -60, 902442! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@3b2fde43, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at 2715262, -60, 902442! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at 2715290, -60, 902442! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@e1c2477, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, filt ...
apartwornbyhandisnotcountedaswearfromrunning failed at 2715114, -60, 902496! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at 2715128, -60, 902496! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at 2715142, -60, 902496! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at 2715156, -60, 902496! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@24b2f80d, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, filte ...
~~~

And 296 more.

## Errors in the log

~~~text
[09Dec2026 20:43:53.368] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:53.369] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:44:25.101] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:44:25.102] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:44:25.103] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:44:25.104] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:44:25.105] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:44:25.106] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:44:25.107] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:44:25.108] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:44:25.109] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:44:25.110] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:44:25.111] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:44:25.112] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:44:25.113] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:44:25.114] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
~~~

And 1034 more.
