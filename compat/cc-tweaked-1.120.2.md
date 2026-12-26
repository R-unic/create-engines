# CC: Tweaked 1.120.2: 90.9% (20/22)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51977157663), with its logs and reports.

## Failed checks

~~~text
A computer reads a transmission's gear: a transmission offers a computer no method
~~~

## Errors in the log

~~~text
[26Dec2026 17:01:31.576] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[26Dec2026 17:01:32.290] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[26Dec2026 17:01:32.303] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 6df06446-91fe-4007-a152-e2588024db6c
[26Dec2026 17:01:32.598] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[26Dec2026 17:01:33.980] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 74df8ecf-2666-4964-a521-eaeeb2fa1516
[26Dec2026 17:01:33.984] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 58e0e9b0-b0ca-4b0d-8c90-622f4f045e44
~~~
