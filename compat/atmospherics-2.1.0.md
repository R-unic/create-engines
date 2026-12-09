# Atmospherics 2.1.0: 33.3% (3/9)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
An engine sealed in a hull below the water keeps running, dried by the mod itself: did not report
Its Ballast Valve floods the space and the engine reports it is underwater: did not report
With the space emptied again the engine runs: did not report
An exhaust that opens outside the hull stays flooded: did not report
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at 6431479, -60, 2059689! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at 6431549, -60, 2059689! both found: [BlockPos{x=6431550, y=-58, z=2059690}]
astarterfeelsasmuchstressasitssettingsays failed at 6431577, -60, 2059689! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at 6431479, -60, 2059701! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at 6431535, -60, 2059701! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at 6431588, -60, 2059701! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at 6431602, -60, 2059701! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at 6431616, -60, 2059701! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at 6431507, -60, 2059755! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at 6431521, -60, 2059755! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at 6431535, -60, 2059755! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at 6431563, -60, 2059755! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at 6431577, -60, 2059755! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at 6431507, -60, 2059767! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at 6431560, -60, 2059767! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at 6431627, -60, 2059767! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at 6431694, -60, 2059767! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at 6431641, -60, 2059767! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@5e3d97bb, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0 ...
analternatorsstressandchargefollowtheirsettings failed at 6431521, -60, 2059821! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at 6431535, -60, 2059821! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@180b1334, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilo ...
thelowestspeedaskedgovernsbesideagovernor failed at 6431549, -60, 2059821! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at 6431563, -60, 2059821! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
aballastvalvefloodstheengineroomandclosingitdriesit failed at 6431507, -60, 2059833! Index 0 out of bounds for length 0
apublishedspeedsendseveryblockofthenetworkandnomore failed at 6431560, -60, 2059833! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at 6431613, -60, 2059833! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@5785ee8b, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0 ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at 6431627, -60, 2059833! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at 6431655, -60, 2059833! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@5e01cac9, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fi ...
apartwornbyhandisnotcountedaswearfromrunning failed at 6431479, -60, 2059887! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at 6431493, -60, 2059887! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at 6431507, -60, 2059887! blown, with the gasket worn only 0.0
~~~

And 299 more.

## Errors in the log

~~~text
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:24.017] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:38:14.827] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:38:14.828] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:38:14.829] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:14.830] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:14.831] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:38:14.832] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:14.833] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:14.834] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:14.835] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:14.836] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:38:14.837] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:14.838] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:14.839] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:38:14.840] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
~~~

And 1472 more.
