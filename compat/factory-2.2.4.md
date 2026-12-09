# Ultimate Factory 2.2.4: 62.5% (5/8)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
An engine runs on this mod's fuel beside it: failed
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -10617316, -60, 12233283! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -10617246, -60, 12233283! both found: [BlockPos{x=-10617245, y=-58, z=12233284}]
astarterfeelsasmuchstressasitssettingsays failed at -10617218, -60, 12233283! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -10617316, -60, 12233295! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -10617260, -60, 12233295! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -10617207, -60, 12233295! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -10617193, -60, 12233295! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -10617179, -60, 12233295! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at -10617288, -60, 12233349! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at -10617274, -60, 12233349! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at -10617260, -60, 12233349! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at -10617232, -60, 12233349! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -10617218, -60, 12233349! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -10617288, -60, 12233361! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -10617235, -60, 12233361! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -10617168, -60, 12233361! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -10617101, -60, 12233361! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -10617154, -60, 12233361! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@737d65d8, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRat ...
analternatorsstressandchargefollowtheirsettings failed at -10617274, -60, 12233415! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -10617260, -60, 12233415! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@64f7d061, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, p ...
thelowestspeedaskedgovernsbesideagovernor failed at -10617246, -60, 12233415! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -10617232, -60, 12233415! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -10617235, -60, 12233427! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -10617182, -60, 12233427! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@1fc91520, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate= ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -10617168, -60, 12233427! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -10617140, -60, 12233427! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@24d11d63, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, ...
apartwornbyhandisnotcountedaswearfromrunning failed at -10617316, -60, 12233481! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -10617302, -60, 12233481! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -10617288, -60, 12233481! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -10617274, -60, 12233481! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@7917c250, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, f ...
~~~

And 295 more.

## Errors in the log

~~~text
[09Dec2026 20:37:17.206] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.206] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.206] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.206] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.206] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.206] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.206] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.207] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.207] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.207] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.207] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.207] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.207] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.207] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.207] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:17.207] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:40.452] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:40.453] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:40.454] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:40.455] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:37:40.456] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:37:40.457] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:40.458] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:40.459] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:40.460] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:40.461] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:37:40.462] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:37:40.463] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:37:40.464] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:37:40.465] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
~~~

And 734 more.
