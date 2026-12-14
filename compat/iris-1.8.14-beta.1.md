# Iris 1.8.14-beta.1: 93.3% (14/15), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/49226077331), with its logs and reports.

## Errors in the log

~~~text
[14Dec2026 06:23:42.981] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[14Dec2026 06:23:43.863] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[14Dec2026 06:23:43.873] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 1df9210d-5c8b-4705-aa6f-6106d0421ae5
[14Dec2026 06:23:44.166] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[14Dec2026 06:23:45.199] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 3db1d6ba-c62e-45af-aa67-349efb5a1a48
[14Dec2026 06:23:45.214] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 37900c7b-da10-4eb0-ae4f-dd72e9e45591
~~~
