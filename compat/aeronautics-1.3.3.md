# Aeronautics 1.3.3: 89.4% (17/19)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51877645191), with its logs and reports.

## Failed GameTests

~~~text
adesignenginereadstheworldatitsanchor failed at -6725195, -60, -8308546! Air at the design cell should be full: 0.9860938450892236
~~~

## Errors in the log

~~~text
[26Dec2026 01:33:37.244] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[26Dec2026 01:33:37.807] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[26Dec2026 01:33:37.816] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID d31cf5da-630b-4a54-bc3d-571fb9d54e88
[26Dec2026 01:33:38.031] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[26Dec2026 01:33:39.164] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 4cf8d3cc-750e-4461-a281-70b7965c1a0c
[26Dec2026 01:33:39.173] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID b5571633-07de-4fa2-909d-4978001a5ae7
~~~
