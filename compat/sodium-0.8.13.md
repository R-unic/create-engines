# Sodium 0.8.13: 93.3% (14/15)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/49088152252), with its logs and reports.

## Errors in the log

~~~text
[13Dec2026 08:52:28.402] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[13Dec2026 08:52:28.986] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[13Dec2026 08:52:28.998] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID a0bcf652-98a9-478c-82da-1e1811ee895a
[13Dec2026 08:52:29.296] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[13Dec2026 08:52:30.162] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 52250b09-e928-43dd-b252-4d708104725f
[13Dec2026 08:52:30.174] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 61b1ba1a-9e2b-4387-b4e9-32eb0f45022b
~~~
