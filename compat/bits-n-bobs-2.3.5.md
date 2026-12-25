# Bits 'n' Bobs 2.3.5: 77.7% (7/9), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/51721724475), with its logs and reports.

## Failed GameTests

~~~text
awatchedonecylinderenginesendsnomorethanmeasured failed at 7887092, -60, -10258461! 1 problems, first: 1 cylinder, other block entities: 9 packets and 1466 bytes, at most 9 and 1378
~~~

## Errors in the log

~~~text
[25Dec2026 04:18:11.349] [main/ERROR] [net.neoforged.fml.common.asm.RuntimeDistCleaner/DISTXFORM]: Attempted to load class com/mojang/blaze3d/systems/RenderSystem for invalid dist DEDICATED_SERVER
[25Dec2026 04:20:00.509] [Server thread/ERROR] [com.createengines.CreateEngines/]: Stress test found 1 problems:
~~~
