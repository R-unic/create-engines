# EMI 1.1.24: 93.3% (14/15)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51977157663), with its logs and reports.

## Errors in the log

~~~text
[26Dec2026 16:47:42.467] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[26Dec2026 16:47:43.074] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[26Dec2026 16:47:43.091] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 0c07788d-504d-46ad-9b6c-ba4a2b6d8253
[26Dec2026 16:47:43.410] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[26Dec2026 16:47:44.413] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID e38d0a8a-fca5-4197-9364-ca519371b8c0
[26Dec2026 16:47:44.423] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 6b031fa6-01f5-44e5-8d3f-e6c8e961f1ac
~~~
