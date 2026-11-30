# KubeJS 2101.7.2: 95.2% (20/21)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/46524296533), with its logs and reports.

## Failed in the client audit

~~~text
[threads] an engine note comes back after sound paused, resumed and reloaded - no engine note was playing at any time in the 100 ticks after
[threads] the server thread kept ticking through the churn - 491 server ticks in 1000 client ticks
~~~
