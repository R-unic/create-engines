# Pocket Sized 0.32.0: 63.6% (7/11), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51721724475), with its logs and reports.

## Failed checks

~~~text
An engine runs at the smallest and largest sizes: did not report
An engine pocketed while running and set down on another plot keeps its drive train: Pocket Sized keeps Create's rotation links to the old plot, so a turning drive train comes apart (plain Create shafts do too)
An engine shrunk to the smallest size and left to gravity stays on the ground: it fell below the world in 6 of 6 tries (rows of plain shafts in 3 of 6)
~~~

## Failed GameTests

~~~text
adesignenginereadstheworldatitsanchor failed at 6504110, -60, 7001277! Air at the design cell should be full: 0.9860938450892236
anenginerunsatthesmallestandlargestsizes failed at 6504082, -60, 7007175! The structure should be at 8.0, not 1.0: of 1.0, settled 1.0, isSettled true, removed true, at height unknown
~~~
