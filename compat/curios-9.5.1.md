# Curios 9.5.1: 90.0% (18/20)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/46646612714), with its logs and reports.

## Failed in the client audit

~~~text
[models] an intake manifold breaks in block/engine_casing - state Block{create_engines:intake_manifold}[casing_style=plain,down=false,east=false,encased=true,north=false,south=false,up=false,west=false] breaks in block/copper
[compat] Curios: the headphones in a Curios head slot count as worn - the client sees them not worn (the head slot holds 0 minecraft:air)
[compat] Curios: world sounds are muffled (0 of 12) - 0 of 12 world sounds are muffled
~~~
