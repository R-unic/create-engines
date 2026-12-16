# Jade 15.10.6: 80.0% (20/25)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/49721654005), with its logs and reports.

## Failed checks

~~~text
The overlay shows an engine's temperature: the overlay has no temperature line
The overlay shows an engine's load: the overlay has no load line
The overlay shows the condition of an engine's oil: the oil's condition is sent to the overlay and never shown
The overlay shows a transmission's gear: this mod gives Jade nothing for a transmission
~~~

## Errors in the log

~~~text
[16Dec2026 05:00:35.422] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[16Dec2026 05:00:35.821] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[16Dec2026 05:00:35.830] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 9457ff86-3fb1-43f7-a8f7-361a6d963ac2
~~~
