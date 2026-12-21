# AmbientSounds 6.3.11: 93.3% (14/15), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/50888230170), with its logs and reports.

## Errors in the log

~~~text
[21Dec2026 20:13:20.451] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[21Dec2026 20:13:20.981] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[21Dec2026 20:13:20.987] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID f69cbe45-96c0-4829-968d-62bf09abec1b
[21Dec2026 20:13:21.151] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Unreported exception thrown!
[21Dec2026 20:13:22.335] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID f5fe7d14-83c9-4adf-8d74-8029bdd5e13d
[21Dec2026 20:13:22.339] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 0d2b5c8b-69d9-49f6-933d-7f072e4acb5e
~~~
