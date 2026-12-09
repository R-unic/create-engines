# Create 6.0.11-346: 89.2% (25/28)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48399155870), with its logs and reports.

## Failed in the client audit

~~~text
[headphones] the client notices the headphones coming off - the headphones are off but the client still sees them worn
[headphones] no playing sound is muffled once they are off (15 of 15) - 15 world sounds and 0 exempt sounds are still muffled
~~~

## Failed GameTests

~~~text
everyconfigsettingatitsextremesleavesanenginesane failed at -7296950, -60, -5929241! Didn't succeed or fail before the timeout
aradiatortouchingthecrankoraheadjoinstheengine failed at -7296880, -60, -5929241! both found: [BlockPos{x=-7296879, y=-58, z=-5929240}]
astarterfeelsasmuchstressasitssettingsays failed at -7296852, -60, -5929241! cranking false should cost nothing: 0.0
wornpartsleavethestampandachangedenginemakesitstale failed at -7296950, -60, -5929229! the plate takes the run: PlateFigures[peakTorque=0.0, torqueRpm=0, peakPower=0.0, powerRpm=0]
anotherfiringengineisadriveandisneveroverstressed failed at -7296894, -60, -5929229! A firing engine should count as a drive
abankwithnoreserveissharedasitalwayswas failed at -7296841, -60, -5929229! An essential draw is in proportion to what each holds: 0.0, 50.0, 50.0
analternatorfillsareservefirst failed at -7296827, -60, -5929229! A reserve fills first: 150.0, 0.0, 0.0
anothermodswirecannotdrawonareserve failed at -7296813, -60, -5929229! The wire sees only the two open batteries' 200 sparks: 20000
asparkorastartercanstilldrawonthereservelast failed at -7296894, -60, -5929175! The three are one bank: 1
anothermodswirechargesthewholebank failed at -7296922, -60, -5929175! 100 sparks' worth is shared by the bank: 20000, 100.0, 0.0
awirecanfillareservewhichfillsfirst failed at -7296908, -60, -5929175! The reserve fills first: 50.0, 0.0
abankaturningalternatorfeedstakesnothingfromawire failed at -7296866, -60, -5929175! The alternator charges the whole bank: 0.0
anoiledpistonseizeswhentheblockstayscritical failed at -7296852, -60, -5929175! seized from heat with good oil: 119.0
arotarykeepsitsspeedwhenabatteryisaddedtoitsbank failed at -7296922, -60, -5929163! Both engines should be running first
acrowdofenginesrunstogetherwithinabudget failed at -7296869, -60, -5929163! 16 smoke failures:
twoenginesononenetworkdonotholdeachotherup failed at -7296802, -60, -5929163! The starter should be turning the geared line too
twodryenginesononelinelendonlyastheycoast failed at -7296735, -60, -5929163! The pair should still be coasting
alineiscarriedwhenitsfiringenginestops failed at -7296788, -60, -5929163! The fuelled engine should be running: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@b97f5e5, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate= ...
analternatorsstressandchargefollowtheirsettings failed at -7296908, -60, -5929109! charge should be made again: 0.0
switchingthemodeoffrunsarotorwithfailedseals failed at -7296894, -60, -5929109! Fires with the mode off: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@6c858563, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pi ...
thelowestspeedaskedgovernsbesideagovernor failed at -7296880, -60, -5929109! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
thespeedfollowsthesignalunderload failed at -7296866, -60, -5929109! At tick 700 the shaft should be near 60.0 RPM, it is at 0.0
apublishedspeedsendseveryblockofthenetworkandnomore failed at -7296869, -60, -5929097! Cannot read field "members" because "network" is null
astoppedrotorsspentsealsholduntilitturns failed at -7296816, -60, -5929097! Once it turns, the spent set goes: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@38215892, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0 ...
theexampleassistmotoraddsagogglelinetoarunningengine failed at -7296802, -60, -5929097! the engine never reported the example's goggle line
acoldbiomegivesanenginemoreandahotoneless failed at -7296774, -60, -5929097! every one runs: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=false, firingAngles=[F@61f775ac, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false,  ...
apartwornbyhandisnotcountedaswearfromrunning failed at -7296950, -60, -5929043! and a running engine adds some
awearrateofzerostopsarunningenginewearing failed at -7296936, -60, -5929043! and it wears once the rate is back: 0.0
asoundgasketcanblowfromheatalone failed at -7296922, -60, -5929043! blown, with the gasket worn only 0.0
withthemodeoffarotorssealsneverwear failed at -7296908, -60, -5929043! The rotor is firing: EngineSummary[state=STALLED, rpm=0.0, availableTorque=0.0, loadTorque=0.0, fuelPerMinute=0.0, ripple=0.0, firing=0, cylinders=0, inertia=0.0, lubrication=0.0, starterEngaged=true, firingAngles=[F@737428d8, lines=1, thinning=0.0, roughness=0.0, condition=1.0, temperature=0.0, coolantRate=0.0, pilot=false, fi ...
~~~

And 295 more.

## Errors in the log

~~~text
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -1, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -12, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -23, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -1 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -12 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -23 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:01.289] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE crowd FAIL [crowd] engine at -34, 1, -34 runs - state STALLED, 0.0 rpm
[09Dec2026 20:37:21.176] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong:
[09Dec2026 20:37:21.177] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x2)
[09Dec2026 20:37:21.178] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x5)
[09Dec2026 20:37:21.179] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:21.180] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x6)
[09Dec2026 20:37:21.181] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:21.182] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:21.183] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:21.184] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x3)
[09Dec2026 20:37:21.185] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:21.186] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:21.187] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:21.188] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
[09Dec2026 20:37:21.189] [Server thread/ERROR] [com.createengines.CreateEngines/]: Tutorial steps that went wrong: (x4)
~~~

And 679 more.
