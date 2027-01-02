# The next trailer's scene

The set and the cut for the 3.0 trailer, by the rules in [TRAILER.md](TRAILER.md). The author asked for it on 2026-12-28 and
chose the hero: a **diesel inline six**, with a factory hooked up to it. The set is built and runs, and eleven takes of it have
been recorded (below). The cut ends on a title card and a small scene after it, and has its own music
("The music"); what is missing is in [TRAILER.md](TRAILER.md), "What the harness needs first".

**No story** (the author, 2026-12-29: "the story is stupid, focus on the mod"). Each piece of the cut shows one thing the
mod does, and its caption names it. The mill is the place those things are seen working in.

## The place

The land is real generated terrain, not a flat platform: a pine valley with snowy peaks behind it. The stage levels only the
ground under the machines, eases it into the hillside and fells the trees in the way.

| Where (from the engine's corner: x east, z south) | What stands there |
| --- | --- |
| x 0 to 16, in the open | The hero on a dark plinth with a copper line let into it: a red precision diesel inline six with a variable turbo, an intercooler, a governor, two radiators, a tall stack and a great flywheel behind brass rails. Its throws stay open and its cylinders bare, so crank and pistons are always in sight, and its intake runs over the top of the heads, so the pushrods and rockers are too. A sump under each throw makes its oil pan. No engine in the set has a muffler: behind one, only the turbo's whistle was heard (the author, 2026-12-29). Beside it is the fuel tank with its pump |
| x -23 to 1, along the crank's line | The press hall: timber frames with plaster between them, under a slate roof with a lantern turret on its ridge. Closed and windowed at its west end, open towards the engine and the dock |
| x -21 to -11, z -17 to 4 | The ore wing, at a right angle to the hall: an ore bunker, crushing wheels, a fan behind a Blaze Burner, a brick kiln with a tall chimney, and a mechanical arm that takes ore off a depot under a barrel of raw iron and drops it between the wheels. A tower roof stands over the crusher |
| x -26, along the west wall | The mill race: a pond, a sluice, a water wheel two blocks wide, and the stream that runs on under the railway to a pool |
| x -18 to 6, z 11 to 12 | The loading dock, where the output belt's funnel feeds a Portable Storage Interface. The donkey engine that starts locomotives stands at its west end |
| x 1 to 16, z -19 to -9 | The fitter's shop, across the yard from the hero: a Benchtop Designer on its bench with an engine drawn up on it, and that same engine at a fifth of its size on a stand, turning a saw that cuts plain Cylinders into Ported ones |
| x 22 to 35, z 2 to 12 | The sleeper mill beside the line, east of the yard: one big crude two-stroke on plant oil, sawing logs for the railway |
| x 2 to 46, z -7 to -3 | The rutted track past the shop, where the works' truck stands, with a loading bank as high as its bed beside its tail |
| z 15 | The railway: past the dock, over the stream on an iron bridge, west over the meadow on ballast and out across the low land on a stone viaduct. It runs on 460 blocks west and 230 east of the engine's corner, past anything a camera draws, so neither end is ever seen |
| x -20 to 0, z 21 to 31 | A paddock on the meadow across the line, with two cows, two sheep and a horse |
| beside the railway | Telegraph posts and wires, a signal, lamps on the viaduct, a platelayers' hut with a stove and a kitchen garden, a diesel stand, stacks of sleepers and rail, an old fence |
| x -48 to -11, z 19 to 21 | A trodden path from the paddock's gate to the hut, over the stream by a plank footbridge |
| x -25 to -20, z 30 | A jetty on the pool the stream ends in, with a rowing boat |
| over the yard, x 1 to 18, z -3 to 11 | Lanterns on chains between tall posts |
| round all of it | Cherry trees in flower between the spruces, with their petals on the grass under them: a few placed for the shots that see them, the rest strewn over the hillside |

**The ground** goes from one thing to the next once: setts round the machines, cobbles, gravel, then grass, with only the truck's ruts in bare
earth. Flowers stand in drifts of one kind, and along the lane east of the truck. Every step in the ground has ferns or a bush over its foot, and rock where it is steep, so no bare
side of a dirt block faces a camera.

**The light.** The shader pack's options for this run only are `tools/trailer/film_shaders.txt`: lamps light in their own colour, clouds are
round and soft, and nothing in it is so dear that a take falls short of its frames. **The lens** is the pack's depth of field, which has one
focus for a whole run; the film's copy of the pack (`gradle/film.gradle` changes it, in the run's own folder) reads the focus and the strength
from the game's brightness setting instead, and `ShowcaseRunFilmLens` turns that in every frame. So each shot says what is sharp and how much
the rest softens, and can pull the focus from one thing to another.

**The roofs** are all one slate, shallow over the eaves and steep to the ridge, with timber boards along the gables, and the walls are pale
plaster between dark oak timbers (spruce until 2026-12-31: too orange under lamps). Until 2026-12-30 the roofs were copper in three stages of weathering over spruce boards, which the author
found ugly: no weathered copper on the set.

**The buildings** have what wears and what is used on them: a small slate roof with lanterns under it over the west and north windows,
shutters, flower pots on the sills, ivy, a hoist over the wheel, lightning rods, cowls that hide the chimneys' fires, a works bell, and
in the shop its tools on the wall, a job sheet and a sign.

**The drive** is one shaft at the crank's own height, through the clutch and the presses to a gearbox, where it turns the corner into
the ore wing. It changes height or side only in Encased Chain Drives, and the belts carry goods and nothing else.

**The output leaves by train.** The locomotive is built with [Create: Loconautics](https://modrinth.com/mod/loconautics) and driven
by an engine of ours: chain drive, Loconautics' Transmission and Bearing Axle, front bogey. It is one closed red body with a white band
right round it, a low nose, windows and louvres, and a rounded roof; the sheets over its engine room come off to show the engine. It pulls two flat
wagons with shipping containers from [Create: Vibrant Vaults](https://modrinth.com/mod/create-vibrant-vaults) and a brake van. It stands at the dock, takes the
plate through the interface, and leaves over the viaduct. Its frame is three blocks wide, and only
the body's thin sheets go outside that.

**The truck** is a green lorry on wheels from [Create Aeronautics](https://modrinth.com/mod/create-aeronautics)' Offroad, with the
shop's Ported Cylinders on its bed. Its whole engine is one third-size packed engine under a long bonnet with louvred sides, with the hand crank out
in front. The bonnet comes off, and the film shows it being fitted: the engine is bare as the job begins and shut in at its end. That takes longer
than a shot, so the take looks into the open bay first, and its next shot begins with the sides on and the lid still off, and ends on the last
casing and the builder coming down. The truck is loaded from the loading bank, over the boards of that side, which lie folded
down until the last barrel is on. The bank is brick and dressed stone under a timber deck.

**The sheet metal** of both is Create's Copycat Panels and Steps copying painted Engine Casings. They are three sixteenths of a block thick, so
they close an engine in without making the vehicle wider.

**Two people and a cat** are in it from start to finish, as in the reference: the *builder*, in denim overalls and Engineer's Goggles, and the *fitter*, in
an orange work vest and a teal cap. They look like players, in skins of their own (`python tools/trailer/film_skins.py` paints them), and move like
players: keys, the game's own physics and a mouse. Each has jobs to do, which take the place further as it is looked at: laying paving, sending
plate down the output belt to the train, loading the truck that then drives off, making good the ballast, putting up a lamp post, throwing logs on to the mill's belt, putting the hero's crankshaft in, filling the arm's barrel with ore, carrying oil in a Jerry Can, fitting the bonnet over the
truck's engine, feeding the cows. A job has a point that shows, and nobody undoes their own work. What they do goes by a player's rules: a block takes as long to
dig as the tool does, and drops. A click counts only on a side of a block that is seen from where they stand, within arm's length, so for a
post taller than they are they get up on dirt first, and dig that away after. A Copycat Panel is empty when it is put on; then a casing goes in it, then the dye,
and the next ones in the row take the paint from it. They lay two blocks a second or so, and no two moves are alike: flicks of the mouse differ in speed, bow and
overshoot, the eyes wander on the way, there are steps to the side, runs, halts and hops, and the fitter is the more restless of the two. Neither sets foot on the railway or in the truck's lane. The cat is an orange one that turns up wherever they are, on dry ground.

**Nobody is seen to teleport.** People, cat and camera are put in place in one go, as the camera cuts to a shot, and never in the middle of one; from
the cut on they go on foot. What a job needs set out is set out in that same tick, so a recording should leave out the first few frames after a cut,
while the chunks are drawn again.

**The animals** are few: the paddock's five, which cannot get over its fence, and three salmon in the pond. What the world brought of its own is taken
away round the set.

All of these mods are other people's work, and the video credits them.

**The two-strokes**, new in 3.0, each do a job of their own, from the crudest to the biggest:

| Where | What it is |
| --- | --- |
| Sleeper mill | One crude Ported Cylinder that breathes through its crankcase and burns the plant oil that also oils it, by one pipe |
| Truck, and the dock's donkey engine | Three of those, packed at a third of their size. The two are the same design |
| Locomotive | Three Precision Ported Cylinders with exhaust valves on a camshaft at the crank's own speed, blown by a Supercharger: the kind the big American locomotives had |

## Nothing is faked

The author's rule of 2026-12-28. Everything that moves in the set is moved by something in it, and could be built and run the same way
in survival:

- **Starting.** The water wheel turns at 4 rpm. A Rotation Speed Controller gears that up to 64, and a shaft under the floor takes it to
  the hero's Heavy Starter. There is no Creative Motor in the set.
- **The hero's fuel** comes from its own tank by a Mechanical Pump and pipes. The pump is on the wheel's shaft and not on the crank: an
  engine that is being started has no power to spare for a pump, so it could never draw its first fuel.
- **The locomotive's fuel** comes from the tank between its bogeys, by a pump on its own crank. The donkey engine on the dock starts it: a
  clutch joins the two until the big one fires, and the shaft between them is taken out before it leaves. A starter on its own crank
  cannot start it, because a starter lends that shaft no strength to turn the blower with, and without the blower it has no air.
- **The packed engines and the sleeper mill's engine** are started by a hand crank on a Starter. Each is filled once from a Jerry Can to get
  it going, and then pumps its own fuel from its own tank. The packs are real designs: each engine is laid out full size and packed as
  the Benchtop Designer does it.
- **Ore** is let down from a barrel through a brass funnel on to a depot, a lump at a time, on a Pulse Timer, and the arm drops each
  between the crushing wheels. The fire is given one block of coal by hand as the ore starts, which outlasts the film.
- **Driving.** The Analog Lever in the cab sets the transmission by a Redstone Link. The wagons are coupled because their couplers were
  built touching.

What the harness still does is what a player's hands would: it places the blocks, fills the tanks, sumps, radiators and barrels once,
uses the Timing Tool, shows the arm its two places, feeds the burner, turns the governor's dial, pulls the hand cranks, tunes the link, throws the levers, takes out the dock's shaft and assembles the train at its station. At the Benchtop Designer it works the screen with a
pointer of its own (the take records none of the machine's): it picks each part from a draft's list and drags out the rows, and the
blocks then set down are those of the engine that was packed. The only thing
no player could place is light: unseen light blocks under the roofs and round the engine, so that the machines read on camera.

## A building by somebody else

If one should stand here, it comes from someone who builds: the author's own world, or a schematic whose maker allows
it. The stage opens a copy of a saved world or places `.nbt` schematics round the machines (`tools/trailer/film/stage.txt` says
how), and without its `hall` line the roof, the railway and the train are left out. The race and the wheel stay: the engine is started
by them.

## The cut

The order, lengths and captions are `tools/trailer/film/cut.txt`, in chapters:

1. The engine running, with no words over it; then what this is, for whoever has never heard of the mod: an addon for Create,
   and working engines built to power a factory (the author, 2026-12-30: going straight into building confused).
2. Build it: the crank goes in, the Timing Tool sets the firing order, the Starter turns it, it runs.
3. Tune it: governor, turbo, exhaust.
4. Put it to work: the presses, the arm that feeds the crusher, and the plate going down the belt to the train.
5. Two-strokes, new in 3.0: the sawmill's.
6. The Benchtop Designer: the shop's engine drawn up on an empty one (crank, flywheel, cylinders, heads, camshaft, turbo,
   exhaust and intake), then its dyno and its test run.
7. Packed engines: on a bench, worked by a Pack Controller, and in the truck: its engine in the open bay, the bonnet
   going on over it, and the truck driving off.
8. Rail power: the donkey engine, the blown two-stroke with the sheets of its engine room off, and the train it hauls.
9. The title card (`tools/trailer/film_title.py`), over the last shot as it runs on. It is put together as a machine: a bed
   of engine casings rolls in on two flywheels, the letters drop on to it hot and cool to gold, "ENGINE" in an inline six's
   firing order and "ENGINEER" in a V8's, and "CREATE" slams down on top. Then a cylinder is built on each flywheel's crank,
   its rod and piston, its block and its head, and the two catch and run, one turn to the beat (`film_engine.py`, by the
   game's own slider-crank sums; `film_render.py` draws the mod's models). The version, the download sites and the notice
   that it was made with AI come under it, the last two in the words of `tools/trailer/captions.txt`, the version between two
   gold rules like the captions'. **No white flashes** (the author, 2026-12-29): what is hot glows orange. Its sounds are
   recordings (a fill on the toms for the letters, an anvil for the cylinders' parts, the band's chord for "CREATE"):
   synthesised thumps sounded made up (the author, 2026-12-30). The works' cat (`film_cat.py`, the game's own model) then looks
   over the end of "ENGINEER", hops up beside it, follows a piston up and down with its nose, and turns to the viewer.
10. Black for a second, with the music's last chord ringing over it.
11. One turn too many: the hero's governor is turned up, and with the wear mode on three gaskets blow in turn, close
    by, and a fourth as the whole engine is seen. Only then: "Good thing wear mode is optional." The builder looks into the camera, and so does the cat. The camera goes in on the two as an iris
    with an edge of blocks closes round them; then it goes to the cat alone, who meows, and shuts.

The captions follow the reference trailer's way of setting them (`tools/trailer/film_captions.py`): bottom left in the
game's own font, a chapter's heading over a short gold bar with one line under it, then a line a shot, and a line that
carries over a cut stays put. Over each heading stands a little engine of the mod's own parts, turning once to the beat
(`film_chapter.py`): every chapter sets one more cylinder down on it, so the single of the first is an inline eight by the last.

**From shot to shot** (`film_moves.py`, the `in=` of a line in `cut.txt`). Most cuts are plain. A chapter may start with a move,
which lies half on either side of the beat and changes no length: a flywheel of the mod rolls through with the next shot behind
it, or the camera is flung there. The shot in which the engine catches lands with a jolt. The Designer's window
(`film_screen.py`) comes up out of its own block on the bench, over the shop gone soft, and goes back into it, where the engine
just drawn stands packed. The tooltip that lay over the window's corner in the take is covered with what the same shot shows
there when it is gone. The game's sound of two shots crosses over each cut.

**The grade** (`film_look.py`) is light, as the author wants it: a little more colour, and lamps, fire and the low sun glow. A
shot filmed dark is opened up by its own `lift=`, with its blacks left black.

The governor holds the engine at 96 rpm of its own, which the takes' speed scale of 3 (`power.rpmScale`, as in earlier
trailers) makes 288 at the shaft, so its note is an engine's and not a slow thud; every governor's dial is turned up to
match. The output belt is geared down so the plate is still seen, and the truck's wheels too, which its engine could not turn
that fast. The music runs at **96 beats a minute**: the crank turns three times a beat and nine cylinders fire in it. A bar is
2.5 s.

## The vertical teaser

For YouTube Shorts and the like, `tools/trailer/film_teaser.py` cuts a 9:16 teaser from the same take by
`tools/trailer/film/teaser.txt`, whose header has the rules of a cut for a feed and what each option does. It is composed on
its own, not trimmed from the film: it opens on the hero running under "In Create, build real engines", then the sawmill's
two-stroke, an engine drawn up on the Benchtop Designer, the packed engine, the truck, the locomotive's engine and the train,
and ends on the title card over the hero at dusk, with an arrow to the full trailer. It runs 35 s and loops.

The end card (`tools/trailer/film_title_tall.py`) is the film's title machine laid out tall: the same letters, cylinders and
cat, with the two cylinders standing clear under the title, their flywheels rolling in from either side, and the version, the
download sites, the AI notice and the arrow between and under them. Until the cylinders catch it runs at twice the film's
pace, which keeps each blow on a beat, with its own quicker hit in the music (`sting`, `score.py`). It moves from its first
frame, since a still card loses a Short viewers.

Each shot is cropped from the take's 1920x1080 picture (`x=` places the tall window), so nothing is filmed for it, at the
price of a picture enlarged about 1.8 times; the Designer's preview is cut out of its window and enlarged more. It takes the
film's grade and music, and the big words and description of the vertical cuts before it ([SMOKE.md](SMOKE.md), "The
trailer"). The AI notice is `captions.txt`'s, and the description ends with the music credits. The thumbnail
(`tools/trailer/film_thumbnail.py`) is one frame of the locomotive coming at the camera with its lamps glowing, the title
tilted across it, "for" with the mod's CREATE lettering under that and the version on a plate at the top.
It also draws the full trailer's 16:9 thumbnail, `thumbnail.png`: the locomotive head-on on the ice, with the same words down
the right over the mod's name. `--thumbnail` draws the two thumbnails alone.
It writes `teaser.mp4`, `teaser.srt`, `teaser_thumbnail.png`, `thumbnail.png` and `teaser_description.txt` into the take's
folder.
`TrailerTeaserTest` holds the cut list to the take's shots and the rules.

## The music

Bright and driving (the author, 2026-12-29): an original tune in D for a rock band with
saxophones and brass, written and arranged by
Claude and played by `tools/trailer/score.py` on free recordings of real instruments. `python tools/trailer/samples.py`
fetches them once into `run/trailer/samples/`; all are CC0, and `tools/trailer/film/credits.txt` credits their makers for the
video's description.

It follows the cut. A piece of `film/cut.txt` marked `act=` opens a part of the music, which runs as long as its pieces do:

| Act | What is played |
| --- | --- |
| `intro` | A clean guitar and its echo over the running engine, then two bars of the riff |
| `build` | The tune on guitar and glockenspiel over claps, the band coming in, and a dead stop |
| `catch` | One hit as the engine catches, then single blows with room for it between them |
| `drive` | The riff on guitars, bass and baritone saxophone, with the anvil and no tune, so an engine can be heard over it |
| `work` | The tune in full on two lead guitars in harmony, the horns answering in its gaps |
| `bench` | The quiet part: guitar and echo, a slow beat and an alto saxophone, gathering into a roll |
| `packed` | The tune on the alto over a stomp, the guitars joining it, then the riff |
| `train` | Everything a tone higher: drums at double time, a second tune and sawing strings, then the first tune home |
| `title` | A drummer's roll and two stabs as the mark drops, the big chord as "CREATE" lands, a few guitar notes and a last chord |
| `tag` | The riff on tiptoe, and one button to end on |

`silent` pieces stop it. Under `engine` pieces the cut turns it down and brings the engine to a set level above it.

It is mixed in `tools/trailer/desk.py`. Every recording is first brought to the same loudness (`band.py`), so a note is as loud
as it is played; then each instrument has its own channel, with the tune in front, drums and bass behind it and the guitars at
the sides, and each act is ridden to its own loudness: the train is about 7 LU over the bench. The cut takes one gain for its whole length, so nothing pumps.

`python tools/trailer/film_cut.py --score OUT.wav` writes the music alone, with no take. Whether it sounds right is for the
author's ear.

## Recording a take

```
python tools/trailer/film_take.py --proof   # plays the take in a window for pictures only: run/trailer/film/proof
python tools/trailer/film_take.py           # plays the set and records screen and sound: unlock it, leave the machine alone
python tools/trailer/film_cut.py --sheet    # stills of every shot, to check the framing
python tools/trailer/film_cut.py            # the rough cut, run/trailer/film/rough.mp4
python tools/trailer/film_teaser.py         # the vertical teaser, run/trailer/film/teaser.mp4
```

`film_cut.py` and `film_teaser.py` take `--take DIR` for a take kept in another folder.

`tools/trailer/film/take.txt` lists the shots: a camera in the middle of each, how far it moves, or how far round the thing in focus it goes
(`orbit=`), what is sharp (`focus=`, `blur=`), the jobs the people have, and
what is done on camera (the starter, the clutch, the ore gate, the truck, the donkey engine, the governor, the train leaving,
the engine drawn up on the designer and its tabs and sliders, the Pack Controller's lever, the gasket). Its order is the order the set can be brought to
life in, with the gasket last because the wear mode stays on from it; `film/cut.txt` puts the pieces in the trailer's order,
at 96 beats a minute, with their captions, the title card and the music. The take runs about five minutes, plus the game's start. A proof run first costs the same
time and not the screen, and shows a shot that is badly framed or a job that does not finish in it (the log says when each job is
done).

## The second take

Recorded 2026-12-29, after the author's notes on the first: the line runs out of sight both ways, a job finishes inside its
shot, a machine in frame visibly does something, and a loading job shows where the things go. It is the first take at the
speed scale of 3, asked for by the author so the engines sound right; whether they do is for the author's ear
(`film_cut.py --no-music` leaves the game's sound alone). Its cut runs about 70 s.

Still missing:

- The author's ear on the music.
- Nothing in the set comes near the hero's full load: the governor is turned up, and more would need another works.
- That take's game sound was recorded quiet (peaks near -12 dB); `film_cut.py` brings it up.

## The third take

Recorded 2026-12-30, with what the second take lacked: chapter captions, the title card and closing scene, the hero's
cylinders, pushrods, rockers and oil pan opened to view, the Designer drawing an engine up, a Pack Controller, the gaskets,
and no mufflers. Its cut runs 105 s. The game's sound peaks near -2 dB, and has seven short gaps the recorder reported
(half a second in all). The second take is kept in `run/trailer/film/take2`. The author has not judged this one yet.

## After the third take

The author, 2026-12-30: no casing on the cylinders of any of the works' engines (the sleeper mill's and the locomotive's were
still clad), a more polished title card, and card sounds that do not sound machine-made.
All three were done and a fourth take recorded the same day; its cut runs 114 s. The game's sound was recorded quieter than
the third's (peaks near -11 dB; `film_cut.py` brings it up), with short gaps in the catch and the Designer's test run, under
a fifth of a second in all. The third take is kept in `run/trailer/film/take3`. The author has not judged the fourth yet.

## The polish

The author, 2026-12-30: a last pass, prettier, flowing better, charming and creative. It is all in the cut, on the fourth take,
with nothing filmed again: the grade, the moves, the chapters' engine, the cat on the title card and the iris at the end. The
golden wide shot replaces the dim one at dawn, the train gets the shot from over the ice, and a few captions hand over to the
next ("Turn it over with a Starter..." "...and hear every cylinder fire"). The cut runs 120 s. The author has not judged it yet.

## After the polish

The author, 2026-12-30: the scene should look nicer, the roofs above all. The set has new roofs and walls (above), the hall's roof
hangs over its west end again, where the mill race used to cut it away, the sleeper mill stands on its own front posts, which the
tree felling used to take for dead trunks, and the truck's ruts run unbroken with grass along them.

A fifth take was recorded the same day, with the new pack sizes in it, and the Pack Controller seen from the side its engine is on.
It was filmed twice: the cut (`run/trailer/film/take5/take5_cut.mp4`) is all from the second, but for its last piece, `redline`, which is
from the first (`run/trailer/film/take5_first`). The builder's look into the camera came too late in both: in the first they are just
turning round as the iris leaves them for the cat, in the second they walk out of it. So the `redline` job is shorter now. The fourth take is kept in `run/trailer/film/take4`. The cut runs 120 s and was posted to the QA
team the same day to judge.

## What the QA team said

2026-12-30, on the fifth take: "way better than I thought". Nobody has said anything of the sound yet. What was wrong, and what was done:

- The mill's two-stroke was hard to pick out behind the saw's belt: it is filmed from over the belt, with the cylinder in the middle.
- "Under a hood", with no look under it: `truck_bay` looks into the open bay at the running engine, then the bonnet goes on.
- The truck drove through the camera: the camera stands clear of it.
- The breakdown was small and far off, and the joke came before the worst of it: `breakdown` has three gaskets blow close by, and
  the line waits for the fourth, in the wide shot.
- "Fed plant oil" sounded odd, and it was not clear whose two-stroke hauls the train: both captions are reworded.

A sixth take was recorded with all of it on 2026-12-31, after one try that gave no picture: the monitor was asleep, and Windows draws
nothing on one that sleeps. `record.py` now says so at once, and keeps the display on while it runs. The cut runs 125 s; the
builder and the cat both look into the camera at its end. The fifth take and its cut are kept in `run/trailer/film/take5`. The author
has not judged the sixth yet, and nobody has checked its sound by ear.

## The seventh take

The author, 2026-12-31: polish the trailer even more, and make the scene prettier. The set got its cherry trees, the lanterns over the yard, dark oak
timbers, a brick loading bank and the light described above; the camera got its lens and goes round what it looks at. The cut gained
the arm, the plate on the belt and the locomotive's own engine, and runs 131 s. The crusher's old piece is out of it.

It was recorded the same evening, twice: in the first the builder stood before the packed engine in the shop. What was found on the way:

- A branch of a cherry tree held the truck fast and pushed its driver about, so the trees are pruned out of its lane and from before the cameras.
- The sheets of the locomotive's engine room come off only once the train is put together, so its shot comes after that.
- A take on a display that had gone to sleep gave no file at all: `record.py` now wakes the display and keeps it on.
- The game draws some 32 to 52 frames a second while it is recorded, as in the sixth take, and lighter shader settings hardly changed that.

## The eighth take

The author, 2026-12-31, on the seventh: the change from day to dusk is choppy and the sun teleports, the notice should say "my" and not
"the author's", and the music can be better.

- **The sun.** The game tells a client the time once a second, so a day run fast moves in jumps. The take now sets the time for every frame
  drawn, and the train's shots run on from afternoon into dusk instead of each having its own hour. Measured on the sky of `wide_dusk`,
  the largest step from one frame to the next fell from 15 levels of brightness (of 255) to 1.3.
- **The train from the air** starts once the iceberg in front of the locomotive has gone by.
- **The music.** Written again: a riff the whole band plays, lead guitars and a saxophone for the tune where a sampled trumpet had it, the
  players moving together instead of each being off at random, and quiet parts that are quiet. Measured for tuning, balance and
  loudness; nobody has judged it by ear yet.

Its cut runs 131 s. The seventh take's cut is kept in `run/trailer/film/take7`. 
The author, on the eighth: the take is laggy, and the train stops for a second in the first wide shot on the ice.

- **The train** hit the arms of the telegraph's posts, which were level with the top of the locomotive's sheets: they caught on one as it
  swayed. The wires are three blocks higher now, and the log has an error when anything reaches into the train's way or stops it.
- **The lag** is open. The game drew 28 to 48 frames a second while the screen was recorded, and a fifth of the frames in the shot on the ice
  were the one before again.

A ninth take was recorded the same night. The train ran through without a stop, but the take is not used: the game drew 18 to 46 frames a
second, and its sound has some 1600 gaps, two minutes in all.

## The tenth and eleventh takes

Recorded 2027-01-01, when the author asked for the final take. What was changed first:

- **The train** was held at 175 blocks west, which it reaches as the shot from the air begins, so it coasted to a crawl through that
  shot. It is held at 270.
- **The picture** goes from the screen to NVIDIA's encoder without leaving the graphics card ([SMOKE.md](SMOKE.md), "The trailer").
- **The sound's recorder** buffers half a second in place of 10 ms, and looks again before it fills a hole, as the sound bench's did.
- **The game** runs without a shared Gradle daemon: one trial run died when another session closed.

The tenth take drew 30 to 54 frames a second and its sound had short dropouts, of 40 to 170 ms, so it is not used. The eleventh is
the cut: 38 to 60 frames a second, no dropout in a shot that the cut or the teaser uses, and 2% of the frames in the shot from the
air a repeat of the one before, against 20% in the eighth. Shots inside the buildings still repeat up to 37% (the Designer's, where
little moves, 60%). The train was stopped once, in `ahead`, which neither cut uses; why it is sometimes stopped is not known.

Its cut runs 131 s and the teaser 35 s, both cut the same day. The eighth take's cuts are kept in `run/trailer/film/take8`. The
author has not judged either yet, and nobody has checked the sound by ear.

## Running the set

`runShowcaseShaders -PshowcaseSet=film`, in a private copy of the checkout ([SMOKE.md](SMOKE.md), "The trailer", has the shader
pack it needs). It downloads Loconautics, Aeronautics, Sable and Vibrant Vaults the first time and loads them in this run only
(`gradle/film.gradle`; `-PwithoutTrain` leaves them out, and the works fill a crate). It builds the set, starts the hero,
throws the clutch's lever, opens the ore gate, sets down the packed engines and cranks them, starts the locomotive from the donkey engine,
puts the train together at its station, takes the stills that `stage.txt` lists as `film_<name>.png`, sends the truck off where the list
says `drive` and the train where it says `leave`, and quits. The log's `Film works:` lines give each
machine's speed and what is on the belts, so a line that has stopped working shows without looking at a picture. `Film power:` gives the
wheel, the hero, the fuel in its tank and heads, the fire and the ore that is left, and `Film train:` where the train is, how its engine
runs, its fuel and what is aboard. `Film locomotive:`, `Film donkey:`, `Film shop:`, `Film sawmill:` and `Film truck:` say the same of
the other engines and what each has cut. `python tools/trailer/film_sheet.py OUT.png NAME...` puts stills side by side on one sheet.

- `ShowcaseRunFilm` reads the stage and runs it; `ShowcaseRunFilmScout` finds building sites in a generated world (`scout` in the
  stage). `ShowcaseRunFilmTake` (`-PfilmTake`) plays `take.txt` in place of the stage's stills, and
  `ShowcaseRunFilmLens` is its camera's focus. The log's `Showcase film frames` lines say how many frames a second each shot was drawn at, and its longest.
- `ShowcaseRunFilmHero` is the engine and its tank, `ShowcaseRunFilmWater` the ponds, the race, the wheel and the shaft to the starter.
- `ShowcaseRunFilmWorks` is the line shaft, the presses and the output, `ShowcaseRunFilmWing` the ore wing's machines,
  `ShowcaseRunFilmHall` the frames and walls round both, `ShowcaseRunFilmRoofs` the roofs of all the buildings.
- `ShowcaseRunFilmCast` puts the people to the jobs, and the cat in the places, that `stage.txt` gives them. The jobs are in
  `tools/trailer/film/jobs.txt`, read by `ShowcaseRunFilmJobs`. `ShowcaseRunFilmHand` does them, `ShowcaseRunFilmDeeds` is what they change in the
  world, `ShowcaseRunFilmReach` what they can click on from where they stand, `ShowcaseRunFilmPillar` how they get up to what is over their head, and
  `ShowcaseRunFilmPath` the way there on foot. `ShowcaseRunFilmManner` is how somebody carries themselves meanwhile (where they look as they
  walk, their steps aside, what they do when idle) and `ShowcaseRunFilmMouse` their hand on the mouse. `ShowcaseRunFilmActor` is a person's body, an entity type that exists in this run only, and
  `ShowcaseRunFilmActorLook` draws it. The log's `Film cast:` lines say where everybody is and how far with a job; a thing that could not be
  done is an error there, and so is somebody who stands in a block or is seen to jump from place to place, or a cat in water; one who got stuck on
  the way is a warning.
- `ShowcaseRunFilmAnimals` is the paddock and its animals. `Film animals:` counts any that got out.
- `ShowcaseRunFilmYard` is the ground, `ShowcaseRunFilmGarden` what grows on it and what people have made of it, `ShowcaseRunFilmClutter` what lies
  about, `ShowcaseRunFilmFittings` the small things on the buildings, and `ShowcaseRunFilmGrove` the cherry trees and the lanterns over the yard.
- `ShowcaseRunFilmRails` is the track, the viaduct and the dock, `ShowcaseRunFilmLineside` what stands beside the line,
  `ShowcaseRunFilmTrain` the locomotive's frame, `ShowcaseRunFilmTrainBody` its body, `ShowcaseRunFilmTrainEngine` its engine, `ShowcaseRunFilmTrainWagons` what it
  pulls, `ShowcaseRunFilmDonkey` the engine that starts it, and `ShowcaseRunFilmTrainDriver` what assembles and drives it.
- `ShowcaseRunFilmPacks` lays out and packs the packed engines. `ShowcaseRunFilmShop` is the fitter's shop, `ShowcaseRunFilmSawmill` the
  sleeper mill, `ShowcaseRunFilmSawLine` the saw and belts of both, `ShowcaseRunFilmTruck` the truck's running gear, `ShowcaseRunFilmTruckBody` its bodywork,
  `ShowcaseRunFilmPanels` the sheets both vehicles are clad in, `ShowcaseRunFilmBank` the loading bank, and `ShowcaseRunFilmTruckDriver` what
  lifts it onto its wheels and drives it.
