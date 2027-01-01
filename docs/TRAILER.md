# Trailer direction

What the next trailers should feel like. How they are recorded and cut, and the rules on openings, outros and length, are in
[SMOKE.md](SMOKE.md), "The trailer".

**The author, 2026-12-28:** trailers from here on need to be way cooler, with the trailer below as the reference. The 3.0
trailer is not started until 3.0 is nearly ready; read this page first when it is. Its scene is already being designed, on the
author's word of the same day: [TRAILER-SCENE.md](TRAILER-SCENE.md).

## The reference

[Bits 'n' Tracks Community Edition 3.2.0](https://www.youtube.com/watch?v=bm2HjgtSxgA), by The_Atmerek (2:12). It is a reference
for craft. Our trailer takes its methods, not its shots, its logo animation or its pink.

Measured from the video on 2026-12-28 (frames every half second, the cuts and the loudness; nobody has judged the music by ear
for this page):

| | The reference | Our 2.7 cut (`tools/trailer/edit.txt`) |
| --- | --- | --- |
| Mean shot | 3.3 s up to the title (34 shots) | 2 s (45 pieces, 36 of them 1.5 s) |
| Place | One valley built for the film: workshop, village, bridge, river, snow, quarry | Separate walled courtyards, one engine in each |
| People | Two builders and a cat, from start to finish | None |
| Story | Parts, build a tank, drive it, test it, bring it home at dusk | A list of features by version |
| Words | One idea a shot, 2 to 8 words, a heading only when a chapter starts | A chapter name over every caption |
| Title | At 1:54, built up piece by piece as a machine from the mod | First frame |
| Picture | Full 16:9, no shaders | 2.2:1 bars, shaders |

## Why it works

1. **One machine is the hero.** The pink tank is in the first frame, is built on screen, drives out of the door, is put through
   everything, and is parked at the end. Every feature is something that happens to it, so nothing reads as a list.
2. **It is a place, not a test bench.** The background is always worth looking at: windows, lamps, mountains, a mill wheel,
   another vehicle passing. Later shots go back to places seen earlier.
3. **People do things.** The builders lay the hull, fit the wheels, pull the lever and drive. They give scale and make each
   caption an action ("Pull the lever, and it is a vehicle").
4. **Something changes in every shot.** The wheels run through every dye in one held shot (0:10); the belt wraps wheel by wheel,
   then becomes a tread, then changes colour (0:18); the hull grows from bare frame to finished tank (0:27 to 0:41). It is shown
   before and after without a cut.
5. **The camera is close, low and always moving.** Wheels fill the frame, things pass near the lens, the tank drives at the
   viewer. Each move is one slow, simple path. A close-up is followed by a wide shot, so the scale keeps changing.
6. **Every cut is on the music.** The cuts sit on a 104 beats a minute grid, nearly all of them a bar or a bar and a half apart
   (2.3 s and 3.5 s), and the longest shot is two or three bars, kept for a transformation.
7. **The music has a shape.** It starts near silence and climbs for 45 seconds, drops away for exactly the bar before the doors
   open (0:46), and lands at full level on "Drive it" (0:48). It breathes once more when the subject changes (1:35).
8. **The light tells the time.** Day all the way through, then dusk for the last act: headlights come on one vehicle at a
   time (1:46), then the whole valley at night.
9. **The title is a payoff.** The last shot blurs, a track rolls in, and the letters drop onto it one by one with the beat. The
   version and the two download sites follow in one line each.
10. **It ends on a joke.** After the title a loose wheel rolls past the cat, and a builder runs after it with a wrench (2:06).

## What ours does next

Ours has things the reference does not: engines that sound like themselves, flames, glowing exhausts and shaders. Keep those
and put them in a film.

- **Focus on the mod, with no story** (the author, 2026-12-29). Every shot shows something the mod does and its caption names
  it; a shot that shows only scenery or another mod is cut. One engine, chosen for the version's headline, is the hero.
- **Build a set.** One connected place with a background in every direction, instead of a courtyard a pad. The engine does a
  real job there (drives a mill, a crane, a vehicle), and the work is in frame.
- **Put people in it.** Player figures who place, crank, tune, flinch and drive.
- **Show each feature as a change.** Off to on, cold to glowing, stock to boosted, broken to mended, held in one shot. A part
  sitting on a slab with the camera going round it is not a shot.
- **Fewer, longer shots.** Two bars or less for most, and none under one bar outside a single deliberate burst. Montages of
  1.5 s pieces go. Older parts are seen working in the set, where one honest shot can cover many of them in
  `src/smoke/trailer-parts.txt`; the cut does not stop to name them.
- **Fill the frame.** The engine takes half the picture or more in most shots, with something near the lens. Drop the letterbox.
- **Let the engine play the drop.** The music climbs, cuts out for a bar, the starter turns in the silence, and the engine
  catches on the downbeat. The reference has nothing like it.
- **Fake nothing that runs.** Engines burn fuel their own pumps bring from their own tanks, and no Creative Motor or refill by the
  harness stands in for a machine (the author, 2026-12-28).
- **Go from day to dusk to night once,** so the flames and glowing metal are the last act.
- **Make the title a machine.** Built from the mod's own parts and started up, over the blurred last shot, at the end. The
  opening is the hero already running.
- **Short captions.** A heading and one line when a chapter starts, then one line a shot: an action or a result, under nine words.
- **End short**: the title, the AI notice and the links.

## Length

The full trailer may run up to **150 seconds**, title and end piece included (author, 2026-12-28; it was 90 for 2.7).
`TrailerCoverageTest` fails a longer `edit.txt`. Viewers of our earlier long trailers left at about a minute, so the engine
catches and the factory wakes before 1:00, and the time after that is spent on longer shots, not on more features.

## What the harness needs first

Work for when the next trailer starts, in this order. The first two are built.

1. **A set in place of pads.** Built: the film stage puts the machines on real terrain, in a copy of a saved world, or among
   schematics ([TRAILER-SCENE.md](TRAILER-SCENE.md)). It takes stills, records takes with the game's sound, and plays a take for pictures only to check it.
2. **Actors.** Built: two people who move as players do and do the jobs written in `tools/trailer/film/jobs.txt`, and a cat
   ([TRAILER-SCENE.md](TRAILER-SCENE.md)). They change places only as the camera cuts. A take leaves 1.5 s after each cut
   unused; its jobs are not yet timed to the beat.
3. **Changes on camera.** Cues that place blocks and swap parts one at a time in a held shot, on the beat.
4. **Camera paths through a place.** Built in part: a take's camera is placed by hand, moves along a straight line, and can
   go with the locomotive or the truck. The film's can go round what it looks at, with the
   focus on it (`orbit=`, `focus=` in `tools/trailer/film/take.txt`). Any other path that curves is not built.
5. **Music with acts.** Built for the film cut: `tools/trailer/score.py` plays the acts the cut list names
   ([TRAILER-SCENE.md](TRAILER-SCENE.md), "The music"). The edit's tools still use `tools/trailer/music.py`, which builds
   steadily at 80 beats a minute; their bar length is also in `tools/trailer/plan.py` and `TrailerCoverageTest`. A finished
   track from a musician also works: the tools already take a file.
6. **An animated end title,** the 16:9 frame and the two-line caption, in `tools/trailer/cards.py` and `tools/trailer/render.py`.
   Built in part: the film cut has one (`tools/trailer/film_title.py`), a title put together as a machine and followed by a
   small scene, chapter captions (`tools/trailer/film_captions.py`), a grade (`film_look.py`) and moves from shot to shot
   (`film_moves.py`); the edit's tools above still draw their own.

## Before it is posted

Watch the cut once with the sound off and once with the picture off, then ask:

- Can someone who has never seen the mod say what it does?
- Pause anywhere: is it a picture worth a thumbnail?
- Does something change in every shot?
- Is there one moment that makes you want to play it again?

A "no" goes back to the edit, or to the set. More effects will not fix it.
