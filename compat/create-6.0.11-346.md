# Create 6.0.11-346: 96.4% (27/28)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/52033900628), with its logs and reports.

## Errors in the log

~~~text
[27Dec2026 01:11:14.872] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[27Dec2026 01:11:15.544] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[27Dec2026 01:11:15.551] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 26ad0002-e5c3-4bf2-87ba-91b67f58f54c
[27Dec2026 01:11:15.816] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Unreported exception thrown!
[27Dec2026 01:11:17.388] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 62ea04b6-192d-4ab9-92e0-66f3eeb40a8f
[27Dec2026 01:11:17.397] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 89b5d19e-9c9f-4cb9-9e70-62275eab09bf
~~~
