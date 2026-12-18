# Create 6.0.11-346: 96.4% (27/28)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/50378988714), with its logs and reports.

## Errors in the log

~~~text
[18Dec2026 20:22:25.480] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[18Dec2026 20:22:25.944] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[18Dec2026 20:22:25.956] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 0b5c3320-8335-4bc0-9d1c-9eb924e2189b
[18Dec2026 20:22:26.202] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Unreported exception thrown!
[18Dec2026 20:22:27.278] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 55f85cff-2ecb-4527-b46e-0f0d4bcda2a8
[18Dec2026 20:22:27.289] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 8ae19dde-fde3-42d2-8132-a8c8b60a2daf
~~~
