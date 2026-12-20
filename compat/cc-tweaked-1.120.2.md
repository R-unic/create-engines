# CC: Tweaked 1.120.2: 90.4% (19/21)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/50651764901), with its logs and reports.

## Failed checks

~~~text
A computer reads a transmission's gear: a transmission offers a computer no method
~~~

## Errors in the log

~~~text
[20Dec2026 16:45:59.625] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[20Dec2026 16:46:00.211] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[20Dec2026 16:46:00.217] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 4a6ea84c-7a69-47eb-b8d3-c6fce6fec1da
[20Dec2026 16:46:00.476] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[20Dec2026 16:46:01.780] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 2024347c-c8b9-42df-9153-ed6b5432b249
[20Dec2026 16:46:01.788] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 0aa7c389-537d-4a71-91d8-084cee2c687a
~~~
