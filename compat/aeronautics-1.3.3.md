# Aeronautics 1.3.3: 89.4% (17/19)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/52024505083), with its logs and reports.

## Failed GameTests

~~~text
adesignenginereadstheworldatitsanchor failed at -5317177, -60, -13912434! Air at the design cell should be full: 0.9860938450892236
~~~

## Errors in the log

~~~text
[26Dec2026 23:30:43.227] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[26Dec2026 23:30:43.747] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[26Dec2026 23:30:43.754] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 3952bfcb-6413-44df-9b14-5cebd8a208f4
[26Dec2026 23:30:43.993] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[26Dec2026 23:30:45.042] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID b0685938-992c-4504-9647-71db50126178
[26Dec2026 23:30:45.050] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID fde648ca-ba3e-4803-8f5d-de979d420f76
~~~
