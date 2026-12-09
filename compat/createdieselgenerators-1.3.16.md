# Diesel Generators 1.3.16: 70.8% (17/24)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed checks

~~~text
An engine runs on its diesel: failed
A spark engine runs on its gasoline: failed
An engine runs on its biodiesel: failed
A spark engine runs on its ethanol: failed
An engine runs on its plant oil: failed
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at 11131095, -60, 5004945! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at 11131165, -60, 5004945! both found: [BlockPos{x=11131166, y=-58, z=5004946}]
astarterfeelsasmuchstressasitssettingsays failed at 11131193, -60, 5004945! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at 11131095, -60, 5004957! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at 11131151, -60, 5004957! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at 11131204, -60, 5004957! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at 11131218, -60, 5004957! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at 11131232, -60, 5004957! The wire sees only the two open batteries' 200 sparks: 20000
anothermodswirechargesthewholebank failed at 11131123, -60, 5005011! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at 11131137, -60, 5005011! The reserve fills first: 50.0, 0.0
asparkorastartercanstilldrawonthereservelast failed at 11131151, -60, 5005011! The three are one bank: 1
abankaturningalternatorfeedstakesnothingfromawire failed at 11131179, -60, 5005011! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at 11131193, -60, 5005011! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at 11131123, -60, 5005023! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at 11131176, -60, 5005023! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at 11131243, -60, 5005023! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at 11131310, -60, 5005023! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at 11131257, -60, 5005023! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@3282ae12, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate= ...
analternatorsstressandchargefollowtheirsettings failed at 11131137, -60, 5005077! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at 11131151, -60, 5005077! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@64794782, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pil ...
thelowestspeedaskedgovernsbesideagovernor failed at 11131165, -60, 5005077! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at 11131179, -60, 5005077! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at 11131176, -60, 5005089! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at 11131229, -60, 5005089! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@2823cd4c, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0. ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at 11131243, -60, 5005089! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at 11131271, -60, 5005089! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@1c1d0456, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, f ...
apartwornbyhandisnotcountedaswearfromrunning failed at 11131095, -60, 5005143! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at 11131109, -60, 5005143! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at 11131123, -60, 5005143! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at 11131137, -60, 5005143! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@62709dda, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fil ...
~~~

And 299 more.

## Errors in the log

~~~text
[09Dec2026 20:36:56.324] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.324] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.324] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.324] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.324] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:36:56.325] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:26.974] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:37:26.975] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:26.976] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:26.977] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:26.978] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:26.979] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:26.980] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:26.981] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:26.982] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:26.983] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:26.984] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:26.985] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:26.986] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:26.987] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
~~~

And 1012 more.
