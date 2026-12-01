# Power Grid 0.6.2: did not finish

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/46682886089), with its logs and reports.

**No score:** did not finish. What the run left behind is below.

## Errors in the log

~~~text
[01Dec2026 15:47:17.324] [modloading-sync-worker/ERROR] [net.neoforged.fml.javafmlmod.FMLModContainer/]: Exception caught during firing event: Found unused register callbacks, see logs
[01Dec2026 15:47:17.326] [modloading-sync-worker/ERROR] [net.neoforged.fml.ModContainer/LOADING]: Caught exception during event net.neoforged.neoforge.registries.RegisterEvent@3679fa9c dispatch for modid create
[01Dec2026 15:47:19.658] [modloading-sync-worker/ERROR] [net.neoforged.neoforge.registries.GameData/]: Failed to register some entries, see suppressed exceptions for details
[01Dec2026 15:47:19.664] [modloading-sync-worker/ERROR] [net.neoforged.neoforge.registries.GameData/]: Rolling back to VANILLA state
[01Dec2026 15:47:19.671] [main/FATAL] [net.neoforged.fml.ModLoader/LOADING]: Failed to wait for future Registry initialization, 1 errors found
[01Dec2026 15:47:20.050] [main/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (0/21)
[01Dec2026 15:47:20.064] [main/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID b1cd50de-6551-4de8-9dec-c869bdd3f56d
[01Dec2026 15:47:20.065] [main/FATAL] [net.neoforged.neoforge.server.loading.ServerModLoader/]: Crash report saved to ./crash-reports/crash-2026-12-01_15.47.20-fml.txt
[01Dec2026 15:47:20.067] [main/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 2aceaa14-4430-454e-862e-c464bd31d331
[01Dec2026 15:47:20.067] [main/ERROR] [net.minecraft.server.Main/FATAL]: Failed to start the minecraft server
~~~
