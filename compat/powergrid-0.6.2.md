# Power Grid 0.6.2: 55.5% (5/9)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
Its FE Inverter takes the Forge Energy an Alternator makes: failed
A battery its Alternator is charging takes nothing back from the circuit: failed
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -6510192, -60, -5148573! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -6510122, -60, -5148573! both found: [BlockPos{x=-6510121, y=-58, z=-5148572}]
astarterfeelsasmuchstressasitssettingsays failed at -6510094, -60, -5148573! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -6510192, -60, -5148561! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -6510136, -60, -5148561! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -6510083, -60, -5148561! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -6510069, -60, -5148561! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -6510055, -60, -5148561! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at -6510164, -60, -5148507! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at -6510150, -60, -5148507! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at -6510136, -60, -5148507! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at -6510108, -60, -5148507! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -6510094, -60, -5148507! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -6510164, -60, -5148495! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -6510111, -60, -5148495! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -6510044, -60, -5148495! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -6509977, -60, -5148495! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -6510030, -60, -5148495! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@162afc0d, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate ...
analternatorsstressandchargefollowtheirsettings failed at -6510150, -60, -5148441! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -6510136, -60, -5148441! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@19767057, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pi ...
thelowestspeedaskedgovernsbesideagovernor failed at -6510122, -60, -5148441! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -6510108, -60, -5148441! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -6510111, -60, -5148429! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -6510058, -60, -5148429! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@159c3fbb, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0 ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -6510044, -60, -5148429! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -6510016, -60, -5148429! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@7f4a3f53, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false,  ...
apartwornbyhandisnotcountedaswearfromrunning failed at -6510192, -60, -5148375! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -6510178, -60, -5148375! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -6510164, -60, -5148375! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -6510150, -60, -5148375! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@33d64e91, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fi ...
~~~

And 296 more.

## Errors in the log

~~~text
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:03.157] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:42:29.638] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:42:29.639] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:42:29.640] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:42:29.641] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:42:29.642] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:42:29.643] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:42:29.644] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:42:29.645] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:42:29.646] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:42:29.647] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:42:29.648] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:42:29.649] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:42:29.650] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:42:29.651] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
~~~

And 753 more.
