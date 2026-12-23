# Aeronautics 1.3.3: 89.4% (17/19)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51420389480), with its logs and reports.

## Failed GameTests

~~~text
adesignenginereadstheworldatitsanchor failed at 2400771, -60, -8555208! Air at the design cell should be full: 0.9860938450892236
~~~

## Errors in the log

~~~text
[23Dec2026 19:40:27.508] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[23Dec2026 19:40:27.995] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[23Dec2026 19:40:28.017] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID c4786ee5-49ee-4a7c-8385-e2cc3dfbdc38
~~~
