# CC: Tweaked 1.120.2: 90.4% (19/21)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/49380101513), with its logs and reports.

## Failed checks

~~~text
A computer reads a transmission's gear: a transmission offers a computer no method
~~~

## Errors in the log

~~~text
[14Dec2026 20:16:55.415] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[14Dec2026 20:16:56.266] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[14Dec2026 20:16:56.273] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 58123189-7c10-4924-bfe3-d98f2b89faf8
[14Dec2026 20:16:56.494] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[14Dec2026 20:16:57.949] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID f9f0c274-aaff-4565-a065-f235a03fea2e
[14Dec2026 20:16:57.999] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 352d4f12-a86d-4866-aa06-71d84c2166be
~~~
