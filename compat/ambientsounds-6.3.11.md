# AmbientSounds 6.3.11: 93.3% (14/15), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/49226077331), with its logs and reports.

## Errors in the log

~~~text
[14Dec2026 07:27:20.033] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[14Dec2026 07:27:20.846] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[14Dec2026 07:27:20.861] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 45bd972e-f3e4-4e88-9f19-ab3cbe60707d
[14Dec2026 07:27:21.183] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[14Dec2026 07:27:22.208] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 4151a158-529d-4ec3-9819-519ae9b6b62f
[14Dec2026 07:27:22.219] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID b615f400-17a2-4588-8caa-1736f1750f38
~~~
