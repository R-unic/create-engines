# KubeJS 2101.7.2: 90.4% (19/21)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51833227460), with its logs and reports.

## Errors in the log

~~~text
[25Dec2026 19:06:41.551] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[25Dec2026 19:06:42.141] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[25Dec2026 19:06:42.153] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID f301fc24-a5fc-49d8-9c8c-b6ef25752735
[25Dec2026 19:06:42.355] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Unreported exception thrown!
[25Dec2026 19:06:43.427] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 304f04b1-50bd-40b9-89a5-b5d4919ef5d5
[25Dec2026 19:06:43.435] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID ee440c68-396e-402b-91d2-853a1837db55
[25Dec2026 19:07:13.020] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:13.022] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:13.152] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:13.551] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:13.553] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:14.859] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:19.007] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:19.099] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:19.495] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:19.519] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:21.981] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:21.982] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null (x2)
[25Dec2026 19:07:21.983] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null (x3)
[25Dec2026 19:07:38.482] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:38.527] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:39.328] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:39.340] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:43.459] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:43.625] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:07:48.485] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null (x2)
[25Dec2026 19:07:48.486] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null (x2)
[25Dec2026 19:08:04.979] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:08:05.172] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
[25Dec2026 19:08:06.163] [Server thread/ERROR] [KubeJS Server/]: ce_compat.js#3: Error in 'CreateEnginesEvents.stateChanged': dev.latvian.mods.rhino.EcmaError: TypeError: Cannot call method "runCommandSilent" of null
~~~

And 15 more.
