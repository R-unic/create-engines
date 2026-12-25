# Sodium 0.8.13: 93.3% (14/15)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51833227460), with its logs and reports.

## Errors in the log

~~~text
[25Dec2026 19:16:45.322] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[25Dec2026 19:16:45.763] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[25Dec2026 19:16:45.769] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 0c17b91a-943c-43fe-a5cf-7a016fe5e521
[25Dec2026 19:16:45.945] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[25Dec2026 19:16:46.751] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID f3500463-22fa-4601-9746-e4ee74e74db0
[25Dec2026 19:16:46.758] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID e4dc7d91-f22b-4746-aaa2-b17bc48eea33
~~~
