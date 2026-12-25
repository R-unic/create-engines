# CC: Tweaked 1.120.2: 90.9% (20/22)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51848832129), with its logs and reports.

## Failed checks

~~~text
A computer reads a transmission's gear: a transmission offers a computer no method
~~~

## Errors in the log

~~~text
[25Dec2026 21:30:13.007] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[25Dec2026 21:30:13.775] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[25Dec2026 21:30:13.783] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 4c6bc74f-0b45-4d88-9002-645cae84cf8c
[25Dec2026 21:30:14.021] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[25Dec2026 21:30:15.261] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 8a39a955-0f78-4b27-b4de-6ed0a751dc17
[25Dec2026 21:30:15.270] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID a90dcc4c-bf3a-413f-8732-3dbb2c4a8cd6
~~~
