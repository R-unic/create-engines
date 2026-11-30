# TFMG 1.3.3a: 60.0% (6/10)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/46354792632), with its logs and reports.

## Failed checks

~~~text
Its lubrication oil oils an engine: tfmg:lubrication_oil is not in this mod's lubricant tag
Its cooling fluid cools an engine: only water and this mod's coolant cool an engine
~~~

## Failed GameTests

~~~text
adieselenginesurvivesitschunkunloadingandloadingagain failed at 9052588, -60, 9451549! 1 smoke failures:
~~~

## Errors in the log

~~~text
[30Nov2026 04:42:58.380] [Server thread/ERROR] [com.createengines.CreateEngines/]: SMOKE chunks-diesel FAIL [chunks] the engine was rebuilt after the reload - no engine summary 200 ticks after loading
~~~
