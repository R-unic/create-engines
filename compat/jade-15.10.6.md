# Jade 15.10.6: 80.0% (20/25)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/49197528454), with its logs and reports.

## Failed checks

~~~text
The overlay shows an engine's temperature: the overlay has no temperature line
The overlay shows an engine's load: the overlay has no load line
The overlay shows the condition of an engine's oil: the oil's condition is sent to the overlay and never shown
The overlay shows a transmission's gear: this mod gives Jade nothing for a transmission
~~~

## Errors in the log

~~~text
[14Dec2026 02:22:26.236] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[14Dec2026 02:22:26.770] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[14Dec2026 02:22:26.779] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 49a13678-5305-45de-8d16-e21d9a5afbf0
[14Dec2026 02:22:26.984] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[14Dec2026 02:22:27.872] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 1039a419-b3de-481a-a543-356bfb4e4b0d
[14Dec2026 02:22:27.883] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 2f1b4b12-9db6-41e7-8dbc-037c40a7adf5
~~~
