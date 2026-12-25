# Curios 9.5.1: 95.0% (19/20)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51826567097), with its logs and reports.

## Errors in the log

~~~text
[25Dec2026 18:26:27.283] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[25Dec2026 18:26:28.024] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[25Dec2026 18:26:28.036] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID c1d0f1d0-0219-4163-b928-0de0972889f9
[25Dec2026 18:26:28.287] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[25Dec2026 18:26:29.383] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID a312738c-91e7-4bc8-8730-9df9649b77c6
[25Dec2026 18:26:29.387] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID ae2535a1-d8a5-44ce-8aa7-6db6c626ea15
~~~
