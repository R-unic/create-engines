# Iris 1.8.14-beta.1: 93.3% (14/15), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/47579469121), with its logs and reports.

## Failed in the client audit

~~~text
[threads] the server thread kept ticking through the churn - 425 server ticks in 1000 client ticks
[threads] the client hitched under a playing note - the heard engine had no note on any running tick from 820 to 900
~~~
