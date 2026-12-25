# Aeronautics 1.3.2: 89.4% (17/19)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51833227460), with its logs and reports.

## Failed GameTests

~~~text
adesignenginereadstheworldatitsanchor failed at 13267083, -60, 11569173! Air at the design cell should be full: 0.9860938450892236
~~~

## Errors in the log

~~~text
[25Dec2026 19:13:22.029] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[25Dec2026 19:13:22.599] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[25Dec2026 19:13:22.608] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID b0c587e8-3801-4f4a-8409-ac5e58924c73
[25Dec2026 19:13:22.859] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Unreported exception thrown!
[25Dec2026 19:13:24.377] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID fcc88f00-bdf1-428e-b87c-fd90ae0bab19
[25Dec2026 19:13:24.388] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 8e77e321-902b-48d3-9c8b-814b93bf6ddf
~~~
