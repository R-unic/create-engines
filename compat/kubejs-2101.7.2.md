# KubeJS 2101.7.2: 85.7% (18/21)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51124078073), with its logs and reports.

## Failed in the client audit

~~~text
[threads] the server thread kept ticking through the churn - 456 server ticks in 1000 client ticks
~~~

## Errors in the log

~~~text
[22Dec2026 17:37:37.676] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[22Dec2026 17:37:38.647] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[22Dec2026 17:37:38.653] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 4477a993-af6a-46a0-9cc6-eb8d3c492224
[22Dec2026 17:37:38.923] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[22Dec2026 17:37:40.077] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID add8fe9a-df4d-4139-9ce1-b4194e280acc
[22Dec2026 17:37:40.090] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 6b16be4f-3e46-4ba2-b64a-de6a8306e3db
[22Dec2026 17:39:52.955] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[22Dec2026 17:39:53.212] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
~~~
