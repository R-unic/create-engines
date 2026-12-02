# Power Grid 0.6.2: did not finish

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/46869151363), with its logs and reports.

**No score:** did not finish. What the run left behind is below.

## Errors in the log

~~~text
[02Dec2026 11:15:48.791] [modloading-sync-worker/ERROR] [net.neoforged.fml.javafmlmod.FMLModContainer/]: Exception caught during firing event: Found unused register callbacks, see logs
[02Dec2026 11:15:48.794] [modloading-sync-worker/ERROR] [net.neoforged.fml.ModContainer/LOADING]: Caught exception during event net.neoforged.neoforge.registries.RegisterEvent@421e6c04 dispatch for modid create
[02Dec2026 11:15:50.383] [modloading-sync-worker/ERROR] [net.neoforged.neoforge.registries.GameData/]: Failed to register some entries, see suppressed exceptions for details
[02Dec2026 11:15:50.389] [modloading-sync-worker/ERROR] [net.neoforged.neoforge.registries.GameData/]: Rolling back to VANILLA state
[02Dec2026 11:15:50.398] [main/FATAL] [net.neoforged.fml.ModLoader/LOADING]: Failed to wait for future Registry initialization, 1 errors found
[02Dec2026 11:15:50.730] [main/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (0/21)
[02Dec2026 11:15:50.739] [main/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 92668af9-8d73-48d8-a1be-9fb2048bc36b
[02Dec2026 11:15:50.740] [main/FATAL] [net.neoforged.neoforge.server.loading.ServerModLoader/]: Crash report saved to ./crash-reports/crash-2026-12-02_11.15.50-fml.txt
[02Dec2026 11:15:50.741] [main/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 73ee4576-6113-40be-8b05-c9ac9d774c0b
[02Dec2026 11:15:50.741] [main/ERROR] [net.minecraft.server.Main/FATAL]: Failed to start the minecraft server
~~~
