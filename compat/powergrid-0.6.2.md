# Power Grid 0.6.2: did not finish

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/46814087802), with its logs and reports.

**No score:** did not finish. What the run left behind is below.

## Errors in the log

~~~text
[02Dec2026 05:03:40.200] [modloading-sync-worker/ERROR] [net.neoforged.fml.javafmlmod.FMLModContainer/]: Exception caught during firing event: Found unused register callbacks, see logs
[02Dec2026 05:03:40.201] [modloading-sync-worker/ERROR] [net.neoforged.fml.ModContainer/LOADING]: Caught exception during event net.neoforged.neoforge.registries.RegisterEvent@412effa3 dispatch for modid create
[02Dec2026 05:03:41.424] [modloading-sync-worker/ERROR] [net.neoforged.neoforge.registries.GameData/]: Failed to register some entries, see suppressed exceptions for details
[02Dec2026 05:03:41.429] [modloading-sync-worker/ERROR] [net.neoforged.neoforge.registries.GameData/]: Rolling back to VANILLA state
[02Dec2026 05:03:41.434] [main/FATAL] [net.neoforged.fml.ModLoader/LOADING]: Failed to wait for future Registry initialization, 1 errors found
[02Dec2026 05:03:41.671] [main/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (0/21)
[02Dec2026 05:03:41.679] [main/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID afd88d36-be1d-4261-a029-42a71490662f
[02Dec2026 05:03:41.680] [main/FATAL] [net.neoforged.neoforge.server.loading.ServerModLoader/]: Crash report saved to ./crash-reports/crash-2026-12-02_05.03.41-fml.txt
[02Dec2026 05:03:41.680] [main/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 6322887a-2bbb-48de-a33d-846ca0432c0d
[02Dec2026 05:03:41.681] [main/ERROR] [net.minecraft.server.Main/FATAL]: Failed to start the minecraft server
~~~
