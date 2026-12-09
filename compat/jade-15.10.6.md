# Jade 15.10.6: 60.0% (15/25)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
The overlay shows an engine over a crankshaft, cylinder, head and rotor housing: did not report
The overlay shows an engine's speed: did not report
The overlay shows an engine's temperature: the overlay has no temperature line
The overlay shows an engine's load: the overlay has no load line
The overlay shows the condition of an engine's oil: the oil's condition is sent to the overlay and never shown
The overlay can show a battery's charge: did not report
The overlay can show an oil sump's fluids: did not report
The overlay shows a transmission's gear: this mod gives Jade nothing for a transmission
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at 5148635, -60, 8864692! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at 5148705, -60, 8864692! both found: [BlockPos{x=5148706, y=-58, z=8864693}]
astarterfeelsasmuchstressasitssettingsays failed at 5148733, -60, 8864692! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at 5148635, -60, 8864704! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at 5148691, -60, 8864704! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at 5148744, -60, 8864704! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at 5148758, -60, 8864704! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at 5148772, -60, 8864704! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at 5148663, -60, 8864758! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at 5148677, -60, 8864758! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at 5148691, -60, 8864758! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at 5148719, -60, 8864758! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at 5148733, -60, 8864758! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at 5148663, -60, 8864770! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at 5148716, -60, 8864770! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at 5148783, -60, 8864770! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at 5148850, -60, 8864770! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at 5148797, -60, 8864770! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@728770b4, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0 ...
analternatorsstressandchargefollowtheirsettings failed at 5148677, -60, 8864824! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at 5148691, -60, 8864824! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@2bcbc7fb, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilo ...
thelowestspeedaskedgovernsbesideagovernor failed at 5148705, -60, 8864824! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at 5148719, -60, 8864824! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at 5148716, -60, 8864836! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at 5148769, -60, 8864836! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@7d2613c4, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0 ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at 5148783, -60, 8864836! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at 5148811, -60, 8864836! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@3d2bd12b, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fi ...
apartwornbyhandisnotcountedaswearfromrunning failed at 5148635, -60, 8864890! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at 5148649, -60, 8864890! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at 5148663, -60, 8864890! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at 5148677, -60, 8864890! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@534e23d, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, filte ...
~~~

And 295 more.

## Errors in the log

~~~text
[09Dec2026 20:43:59.679] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.679] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.679] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.679] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:43:59.680] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:44:15.507] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:44:15.508] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x7)
[09Dec2026 20:44:15.509] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x7)
[09Dec2026 20:44:15.510] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:44:15.511] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x7)
[09Dec2026 20:44:15.512] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:44:15.513] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:44:15.514] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x7)
[09Dec2026 20:44:15.515] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x8)
[09Dec2026 20:44:15.516] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:44:15.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:44:15.518] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x7)
[09Dec2026 20:44:15.519] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x8)
[09Dec2026 20:44:15.520] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x7)
~~~

And 568 more.
