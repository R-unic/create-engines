# Pocket Sized 0.32.0: 63.6% (7/11), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48757427921), with its logs and reports.

## Failed checks

~~~text
An engine pocketed while running and set down on another plot keeps its drive train: Pocket Sized keeps Create's rotation links to the old plot, so a turning drive train comes apart (plain Create shafts do too)
An engine shrunk to the smallest size and left to gravity stays on the ground: it fell below the world in 6 of 6 tries (rows of plain shafts in 3 of 6)
~~~

## Failed GameTests

~~~text
anenginepublishesnomoreoftenthanmeasured failed at -13496462, -60, -3132917! 1 problems, first: an engine governed at 80 RPM, starting: 13 capacities published, at most 10
~~~

## Errors in the log

~~~text
[11Dec2026 10:01:10.948] [Server thread/ERROR] [com.createengines.CreateEngines/]: Stress test found 1 problems:
~~~
