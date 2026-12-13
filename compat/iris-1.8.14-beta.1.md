# Iris 1.8.14-beta.1: 93.3% (14/15), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/49088152252), with its logs and reports.

## Errors in the log

~~~text
[13Dec2026 08:51:56.370] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[13Dec2026 08:51:57.111] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[13Dec2026 08:51:57.118] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID f5bc1e40-149c-418e-9c7d-4dc566b0ff26
[13Dec2026 08:51:57.441] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[13Dec2026 08:51:58.509] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 69355bf3-23c4-4ed8-8deb-c2101ce368c2
[13Dec2026 08:51:58.516] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID e4d33b4e-5b91-4075-b49b-276cf21336e6
~~~
