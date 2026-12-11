# KubeJS 2101.7.2: 85.7% (18/21)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/48757427921), with its logs and reports.

## Failed GameTests

~~~text
anenginepublishesnomoreoftenthanmeasured failed at -1892501, -60, -6803917! 1 problems, first: an engine governed at 80 RPM, starting: 13 capacities published, at most 10
~~~

## Errors in the log

~~~text
[11Dec2026 09:59:47.499] [Yggdrasil Key Fetcher/ERROR] [com.mojang.authlib.yggdrasil.YggdrasilServicesKeyInfo/]: Failed to request yggdrasil public key
[11Dec2026 10:03:35.163] [Server thread/ERROR] [com.createengines.CreateEngines/]: Stress test found 1 problems:
~~~
