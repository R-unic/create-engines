# EMI 1.1.24: 93.3% (14/15)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/49915152498), with its logs and reports.

## Errors in the log

~~~text
[16Dec2026 22:10:21.568] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[16Dec2026 22:10:22.215] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[16Dec2026 22:10:22.221] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 483f5de8-e15a-4deb-964a-05f47c78491e
[16Dec2026 22:10:22.420] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[16Dec2026 22:10:23.466] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID ce074b5e-8ae7-49ff-8fe1-1b7ea6912d3d
[16Dec2026 22:10:23.470] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 8cf476a1-ddbf-46ea-bde3-cab43036c04d
~~~
