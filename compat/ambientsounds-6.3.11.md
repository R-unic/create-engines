# AmbientSounds 6.3.11: 93.3% (14/15), 1 untested

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/49052563641), with its logs and reports.

## Failed in the client audit

~~~text
[headphones] the client notices the headphones coming off - the headphones are off but the client still sees them worn
[headphones] no playing sound is muffled once they are off (15 of 15) - 15 world sounds and 0 exempt sounds are still muffled
~~~
