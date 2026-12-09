# Create 6.0.10-281: 92.8% (26/28)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -14139062, -60, 8846325! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -14138992, -60, 8846325! both found: [BlockPos{x=-14138991, y=-58, z=8846326}]
astarterfeelsasmuchstressasitssettingsays failed at -14138964, -60, 8846325! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -14139062, -60, 8846337! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -14139006, -60, 8846337! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -14138953, -60, 8846337! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -14138939, -60, 8846337! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -14138925, -60, 8846337! The wire sees only the two open batteries' 200 sparks: 20000
asparkorastartercanstilldrawonthereservelast failed at -14139006, -60, 8846391! The three are one bank: 1
anothermodswirechargesthewholebank failed at -14139034, -60, 8846391! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at -14139020, -60, 8846391! The reserve fills first: 50.0, 0.0
abankaturningalternatorfeedstakesnothingfromawire failed at -14138978, -60, 8846391! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -14138964, -60, 8846391! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -14139034, -60, 8846403! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -14138981, -60, 8846403! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -14138914, -60, 8846403! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -14138847, -60, 8846403! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -14138900, -60, 8846403! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@73409367, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate ...
analternatorsstressandchargefollowtheirsettings failed at -14139020, -60, 8846457! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -14139006, -60, 8846457! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@365b513e, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pi ...
thelowestspeedaskedgovernsbesideagovernor failed at -14138992, -60, 8846457! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -14138978, -60, 8846457! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -14138981, -60, 8846469! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -14138928, -60, 8846469! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@e1642de, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0. ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -14138914, -60, 8846469! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -14138886, -60, 8846469! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@7488b61a, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false,  ...
apartwornbyhandisnotcountedaswearfromrunning failed at -14139062, -60, 8846523! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -14139048, -60, 8846523! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -14139034, -60, 8846523! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -14139020, -60, 8846523! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@23e3fecb, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fi ...
~~~

And 294 more.

## Errors in the log

~~~text
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:41:30.517] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:02.127] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:42:02.128] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:42:02.129] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:42:02.130] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:42:02.131] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:42:02.132] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:42:02.133] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:42:02.134] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:42:02.135] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:42:02.136] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:42:02.137] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:42:02.138] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:42:02.139] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:42:02.140] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
~~~

And 1042 more.
