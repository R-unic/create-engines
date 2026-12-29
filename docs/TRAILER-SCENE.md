# The next trailer's scene

The set and the story for the 3.0 trailer, by the rules in [TRAILER.md](TRAILER.md). The author asked for it on 2026-12-28 and
chose the hero: a **diesel inline six**, with a factory hooked up to it. The set is built and runs. The film itself (people,
camera moves, music, captions) is not started; what is missing is in [TRAILER.md](TRAILER.md), "What the harness needs first".

**The story in one sentence:** a dead mill in the woods comes back to life, one machine at a time, because somebody finishes its
engine.

## The place

The land is real generated terrain, not a flat platform: a pine valley with snowy peaks behind it. The stage levels only the
ground under the machines, eases it into the hillside and fells the trees in the way.

| Where (x from the engine's corner) | What stands there |
| --- | --- |
| 0 to 16, in the open | The hero on a dark plinth with a copper line let into it: a red precision diesel inline six with a variable turbo, an intercooler, a governor, two radiators, a tall stack and a great flywheel behind brass rails. Its throws stay open, so the crank is always in sight |
| -1 to 0 | The clutch with a lever on it, the chain case that turns the output belt at its foot and the fuel pump at its top, and the fuel tank |
| -2 to -24 | The mill hall: timber portals, a low copper roof gone green with a raised vent, a window that fills most of the west end, open towards the engine and the dock |
| inside it, west to east | The iron line: raw iron is crushed, blasted by a fan through a Blaze Burner, passed through a brick kiln and pressed. One conveyor carries it towards the engine |
| -13 to 6, south side | The loading dock, where the output belt's funnel feeds a Portable Storage Interface |
| south of the dock | The railway: a siding past the dock, west over the meadow and out across the low land on a stone viaduct |

**The drive is one straight shaft** at the crank's own height, through the clutch and the presses to the crusher. It changes height
or side only in Encased Chain Drives, and the belts carry goods and nothing else.

**The output leaves by train.** The locomotive is built with [Create: Loconautics](https://modrinth.com/mod/loconautics) and driven
by an engine of ours, a three-cylinder precision diesel in its frame: chain drive, Loconautics' Transmission and Bearing Axle, front
bogey. Two flat wagons carry shipping containers from [Create: Vibrant Vaults](https://modrinth.com/mod/create-vibrant-vaults). It
stands at the dock, takes the plate through the interface, and leaves over the viaduct. Nothing on it is wider than three blocks.
Both mods are other people's work, and the video credits them.

One crank turns all of it. The only Creative Motor is the starter, and it is gone before anything is filmed. The works stand still
until the lever is thrown, which is the shot the film is built round.

**If a building should stand here,** it comes from someone who builds: the author's own world, or a schematic whose maker allows
it. The stage opens a copy of a saved world or places `.nbt` schematics round the machines (`tools/trailer/film/stage.txt` says
how), and without its `hall` line the roof, the railway and the train are left out.

## The beat

The governor holds the engine at 96 rpm, so the music runs at **96 beats a minute**: the crank turns once a beat and a cylinder
fires on each third of it. A bar is 2.5 s and the whole 150 s is 60 bars.

| Bars | From | What happens |
| --- | --- | --- |
| 2 | 0:00 | Night, close on the engine at full load, flames at the stack. Cut dead |
| 4 | 0:05 | Dawn. The same place, silent and dark. A builder comes up the track and looks at an empty bed plate |
| 8 | 0:15 | The engine goes together in held shots: crank, six cylinders, heads, camshaft, turbo. A part lands on each beat |
| 4 | 0:35 | Oil, coolant, diesel along the rail. The music climbs |
| 1 | 0:45 | The music stops. Only the starter |
| 3 | 0:47 | It catches on the downbeat. Smoke clears, the crank fills the frame, it settles at 96 |
| 8 | 0:55 | The lever. The chain case, the line shaft, then presses, crusher, fan and kiln wake in turn, one a bar, the camera going west with them |
| 8 | 1:15 | What 3.0 adds, done in this mill. The headline is the benchtop designer ([ROADMAP-3.0.md](ROADMAP-3.0.md)): the builder draws a small motor at the fitter's bench, makes it, and it starts a machine of its own. The rest is chosen when 3.0's list is settled |
| 8 | 1:35 | Trouble: too much ore. The speed sags, the governor opens, the vanes close, the turbo spools, the exhaust glows, it holds |
| 6 | 1:55 | Dusk. The last plate goes into the container, and the train leaves with it over the viaduct into the sun, its own small diesel working |
| 5 | 2:10 | The title, built from the mod's parts and started |
| 3 | 2:22 | The joke: a loose cog rolls down the track and the builder runs after it |

The short vertical cut takes the lever and the wake-up (0:45 to 1:15), and has its own opening.

## Running the set

`runShowcaseShaders -PshowcaseSet=film`, in a private copy of the checkout ([SMOKE.md](SMOKE.md), "The trailer", has the shader
pack it needs). It downloads Loconautics, Aeronautics, Sable and Vibrant Vaults the first time and loads them in this run only
(`gradle/film.gradle`; `-PwithoutTrain` leaves them out, and the works fill a crate). It builds the set, starts both engines, throws
the lever, puts the train together at its station, takes the stills that `stage.txt` lists as `film_<name>.png`, sends the train off
where the list says `leave`, and quits. The log's `Film works:` lines give each machine's speed and what has reached the last barrel, so a
line that has stopped working shows without looking at a picture. The `Film train:` lines do the same for the train: where it is, how its
engine runs and what is aboard.

- `ShowcaseRunFilm` reads the stage and runs it; `ShowcaseRunFilmScout` finds building sites in a generated world (`scout` in the
  stage).
- `ShowcaseRunFilmHero` is the engine, `ShowcaseRunFilmWorks` the machines, `ShowcaseRunFilmHall` the roof and the walls,
  `ShowcaseRunFilmYard` the ground, the timber and the clutter.
- `ShowcaseRunFilmRails` is the track, the viaduct and the dock, `ShowcaseRunFilmTrain` the train's blocks, and
  `ShowcaseRunFilmTrainDriver` what assembles and drives it. The harness keeps the locomotive's heads in fuel, as it does for every
  engine of the showcase: the tank under its frame is not piped to them.
