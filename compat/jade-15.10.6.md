# Jade 15.10.6: 76.0% (19/25)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48757427921), with its logs and reports.

## Failed checks

~~~text
The overlay shows an engine's temperature: the overlay has no temperature line
The overlay shows an engine's load: the overlay has no load line
The overlay shows the condition of an engine's oil: the oil's condition is sent to the overlay and never shown
The overlay shows a transmission's gear: this mod gives Jade nothing for a transmission
~~~

## Failed GameTests

~~~text
anenginepublishesnomoreoftenthanmeasured failed at -12074669, -60, 7867254! 1 problems, first: an engine governed at 80 RPM, starting: 13 capacities published, at most 10
~~~

## Errors in the log

~~~text
[11Dec2026 09:57:05.377] [Server thread/ERROR] [com.createengines.CreateEngines/]: Stress test found 1 problems:
~~~
