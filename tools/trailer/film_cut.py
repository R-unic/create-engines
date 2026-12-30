"""Cuts a rough edit of a film take (film_take.py): the shots in the order and at the lengths of film/cut.txt, full frame,
a caption where one is written, the title card (film_title.py), the game's sound over the music (score.py, which plays the
free samples that samples.py fetches).

    python tools/trailer/film_cut.py [--no-music] [--music FILE] [--cut FILE]
    python tools/trailer/film_cut.py --score OUT.wav  (the music alone, as the cut list asks for it; needs no take)
    python tools/trailer/film_cut.py --sheet          (one frame from the start, middle and end of every shot of the take)

It is for judging the shots and the timing, not for posting: there is no grade.
The cut lands in run/trailer/film/rough.mp4, the sheets in run/trailer/film/sheet_N.png.
"""
import argparse
import json
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

import film_captions
import film_title
import meter
import score
from media import HERE, RATE, ffmpeg_command, find_ffmpeg, read_wav, write_wav
from record import OUT

TAKE = OUT / "film"
CUT = HERE / "film" / "cut.txt"
BEAT = score.BEAT  # 96 a minute: the governor holds the hero at 96 rpm
LIMIT = 150.0  # the longest the trailer may run (docs/TRAILER.md)
FONT = "C\\:/Windows/Fonts/segoeuib.ttf"  # the sheets' labels
# How loud the game is under a piece in LUFS, and how far the music is turned down in dB: as it comes, with the engine as the
# point, with the music stopped
LEVELS = {"": (-25.0, 0.0), "engine": (-17.0, -4.5), "silent": (-18.0, None), "title": (-28.0, 0.0), "black": (None, 0.0)}
EVENED = 6.0  # dB: the most one shot's engine is moved to sound as loud as the next one's
LOUDNESS, PEAK = -14.0, 0.8  # the whole cut's, in LUFS and of full scale: YouTube's level, with room for the AAC encoder
RISE = 0.5  # seconds a piece takes to come up out of a black one


def read_cut(path=CUT):
    """The lines of cut.txt as (shot, seconds, at or None, zoom, level, screen, caption, act). `title` is the title card, whose
    caption is its version line, and `black` a black screen. A `chapter` line heads the caption of the piece under it, and a caption of `+` carries the
    one before it on over the cut. A piece's `act=` is the part of the music it opens, which runs until the next one."""
    lines = []
    heading = ""
    act = "drive"
    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        line = line.split("#", 1)[0].strip()
        if not line:
            continue
        if line.startswith("chapter "):
            heading = line[len("chapter "):].strip()
            continue
        line, _, words = line.partition("|")
        name, seconds, *options = line.split()
        at, zoom, level, say, screen = None, 1.0, "", 0.0, False
        for option in options:
            if option.startswith("at="):
                at = float(option[3:])
            elif option.startswith("zoom="):
                zoom = float(option[5:])
            elif option.startswith("say="):
                say = float(option[4:])
            elif option == "screen":
                screen = True
            elif option.startswith("act="):
                act = option[4:]
                if act not in score.Score.ACTS:
                    sys.exit(f"cut.txt line {number}: the music has no act {act!r}")
            elif option in LEVELS:
                level = option
            else:
                sys.exit(f"cut.txt line {number}: unknown option {option!r}")
        beats = float(seconds) / BEAT
        if abs(beats - round(beats)) > 1e-6:
            sys.exit(f"cut.txt line {number}: {seconds} s is not a whole number of beats ({BEAT} s)")
        words = words.strip()
        if name == "title":
            caption, act = words, "title"
        elif words == "+":
            if not lines or not isinstance(lines[-1][6], film_captions.Caption):
                sys.exit(f"cut.txt line {number}: there is no caption to carry on")
            before = lines[-1][6]
            before.fades_out = False
            caption = film_captions.Caption(before.heading, before.line, fades_in=False)
        else:
            caption = film_captions.Caption(heading, words, after=say) if heading or words else None
        heading = ""
        lines.append((name, float(seconds), at, zoom, level, screen, caption, act))
    return lines


def load_take():
    meta = json.loads((TAKE / "meta.json").read_text(encoding="utf-8"))
    listed = json.loads((TAKE / "film_shots.json").read_text(encoding="utf-8"))["shots"]
    return meta, {shot["name"]: (shot["start"], shot["end"]) for shot in listed}


def raised(parts):
    """How far each piece's game sound is turned up, in dB. A take is recorded at any volume, so all go up together, by what
    brings the shots with an engine as the point to their level; each of those is then evened out a little on its own."""
    import numpy as np
    wanted = [LEVELS[level][0] - meter.loudness(part) if len(part) else None for part, level in parts]
    led = [want for want, (_, level) in zip(wanted, parts) if want is not None and level == "engine"]
    together = min(30.0, float(np.median(led))) if led else 0.0
    gains = []
    for want, (_, level) in zip(wanted, parts):
        if want is None:
            gains.append(0.0)
        elif level in ("engine", "silent"):
            gains.append(float(np.clip(want, together - EVENED, together + EVENED)))
        else:
            # What is quiet in the game stays quiet: only a loud one is held down to its place under the music
            gains.append(min(want, together + LEVELS[level][0] - LEVELS["engine"][0]))
    return gains


def soundtrack(pieces, plan, extras, meta, length, args, ffmpeg, work):
    """The game's sound of each piece laid end to end, over the music `plan` asks for, with `extras` as (seconds, samples,
    gain) on top."""
    import numpy as np
    total = int(length * RATE)
    game = np.zeros((total, 2))
    under = np.zeros(total)
    recorded = None
    if meta.get("audio_offset") is not None and (TAKE / "game.wav").is_file():
        recorded = read_wav(TAKE / "game.wav")
    fade = int(0.02 * RATE)
    at = 0.0
    parts = []
    for start, seconds, level in pieces:
        source = int((meta["audio_offset"] + start) * RATE) if recorded is not None else 0
        silent = recorded is None or LEVELS[level][0] is None
        parts.append((np.zeros((0, 2)) if silent else recorded[source:source + int(round(seconds * RATE))].copy(), level))
    for (start, seconds, level), (part, _), up in zip(pieces, parts, raised(parts)):
        first, count = int(at * RATE), int(round(seconds * RATE))
        count = min(count, total - first)
        turned = LEVELS[level][1]
        under[first:first + count] = 0.0 if turned is None else meter.gain(turned)
        part = part[:count]
        if len(part):
            ramp = np.minimum(1, np.minimum(np.arange(len(part)), len(part) - np.arange(len(part))) / fade)
            game[first:first + len(part)] = meter.limited(part * ramp[:, None] * meter.gain(up), 0.7)
        at += seconds
    mix = game
    if not args.no_music:
        if args.music:
            wav = work / "music.wav"
            subprocess.run(ffmpeg_command(ffmpeg, "-i", args.music, "-ar", str(RATE), "-ac", "2", "-c:a", "pcm_s16le", str(wav)),
                           check=True)
            track = read_wav(wav)[:total]
        else:
            track = score.render(plan)[:total]
        # A change of level takes a fifth of a second, so the music does not jump
        width = int(0.2 * RATE)
        eased = np.convolve(under, np.ones(width) / width, mode="same")
        mix = game + np.pad(track, ((0, total - len(track)), (0, 0))) * eased[:, None]
    for when, sound, gain in extras:
        first = int(when * RATE)
        count = max(0, min(len(sound), total - first))
        mix[first:first + count] += sound[:count] * gain
    # One gain for the whole cut and a limiter for its peaks: a loudness filter would ride the quiet parts up and the loud down
    for _ in range(2):
        mix = meter.limited(mix * meter.gain(LOUDNESS - meter.loudness(mix)), PEAK)
    out = work / "mix.wav"
    write_wav(out, mix, RATE)
    return out


def cut(ffmpeg, args):
    meta, shots = load_take()
    pieces, plan, files, extras = [], [], [], []
    before = None  # where in the take the last piece ended, and where its shot does
    work = Path(tempfile.mkdtemp(prefix="film_cut_"))
    try:
        length = 0.0
        for index, (name, seconds, at, zoom, level, screen, caption, act) in enumerate(read_cut(args.cut)):
            out = work / f"{index:02d}_{name}.mp4"
            if name == "title":
                # The card lies over the footage running on from the piece before it
                if before is None or before[0] + seconds > before[1] + 1e-6:
                    sys.exit("cut.txt: the title needs a piece before it whose shot runs on as long as the card")
                film_title.render(ffmpeg, TAKE / "raw.mp4", meta["offset"] + before[0], seconds, caption, out)
                # The card's synthesised chord as "CREATE" lands is left out under the music, which plays its own there
                extras += [(length + when, sound, gain) for when, sound, gain in film_title.sounds()
                           if args.no_music or when != film_title.HIT]
                files.append(out)
                pieces.append((before[0], seconds, "title"))
                plan.append(score.Piece(length, seconds, act, False))
                length += seconds
                before = None
                continue
            if name == "black":
                # What the music was playing rings on over it
                film_captions.render_black(ffmpeg, seconds, out)
                files.append(out)
                pieces.append((0.0, seconds, "black"))
                plan.append(score.Piece(length, seconds, act, False))
                length += seconds
                before = None
                continue
            if name not in shots:
                print(f"{name} is not in the take, left out")
                continue
            begins, ends = shots[name]
            held = ends - begins
            if seconds > held + 1e-6:
                sys.exit(f"cut.txt: {name} needs {seconds} s of a {held:.2f} s shot")
            start = begins + ((held - seconds) / 2 if at is None else min(at, held - seconds))
            film_captions.render_piece(ffmpeg, TAKE / "raw.mp4", meta["offset"] + start, seconds, zoom, screen, caption, out,
                                       work, rise=RISE if pieces and pieces[-1][2] == "black" else 0.0)
            files.append(out)
            pieces.append((start, seconds, level))
            plan.append(score.Piece(length, seconds, act, level == "silent"))
            length += seconds
            before = (start + seconds, ends)
        sound = soundtrack(pieces, plan, extras, meta, length, args, ffmpeg, work)
        listing = work / "pieces.txt"
        listing.write_text("".join(f"file '{f.as_posix()}'\n" for f in files), encoding="utf-8")
        out = TAKE / "rough.mp4"
        subprocess.run(ffmpeg_command(ffmpeg, "-f", "concat", "-safe", "0", "-i", str(listing), "-i", str(sound), "-map", "0:v",
                                      "-map", "1:a", "-c:v", "copy", "-c:a", "aac", "-b:a",
                                      "192k", "-ar", str(RATE), "-t", f"{length:.3f}", "-movflags", "+faststart", str(out)),
                       check=True)
        print(f"rough cut: {out} ({length:.1f} s of the {LIMIT:.0f} allowed, {len(files)} pieces)")
    finally:
        shutil.rmtree(work, ignore_errors=True)


def sheet(ffmpeg):
    """One row for each shot of the take: its start, middle and end; six shots to a sheet."""
    meta, shots = load_take()
    work = Path(tempfile.mkdtemp(prefix="film_sheet_"))
    try:
        rows = []
        for name, (begins, ends) in shots.items():
            frames = []
            for i, t in enumerate((begins + 0.1, (begins + ends) / 2, ends - 0.1)):
                frame = work / f"{name}_{i}.png"
                label = f",drawtext=fontfile='{FONT}':text='{name}':fontsize=28:fontcolor=yellow:x=8:y=8" if i == 0 else ""
                subprocess.run(ffmpeg_command(ffmpeg, "-ss", f"{meta['offset'] + t:.3f}", "-i", str(TAKE / "raw.mp4"), "-frames:v",
                                              "1", "-vf", "scale=640:360" + label, str(frame)), check=True)
                frames.append(frame)
            row = work / f"row_{len(rows):02d}.png"
            subprocess.run(ffmpeg_command(ffmpeg, *[a for f in frames for a in ("-i", str(f))], "-filter_complex",
                                          "hstack=inputs=3", str(row)), check=True)
            rows.append(row)
        for number, first in enumerate(range(0, len(rows), 6), 1):
            some = rows[first:first + 6]
            out = TAKE / f"sheet_{number}.png"
            if len(some) == 1:
                shutil.copy(some[0], out)
            else:
                subprocess.run(ffmpeg_command(ffmpeg, *[a for f in some for a in ("-i", str(f))], "-filter_complex",
                                              f"vstack=inputs={len(some)}", str(out)), check=True)
            print(out)
    finally:
        shutil.rmtree(work, ignore_errors=True)


def music_alone(path, out):
    """Writes the music the cut list `path` asks for, every piece at its full length."""
    plan, length = [], 0.0
    for _, seconds, _, _, level, _, _, act in read_cut(path):
        plan.append(score.Piece(length, seconds, act, level == "silent"))
        length += seconds
    write_wav(out, score.render(plan), RATE)
    print(f"music: {out} ({length:.1f} s)")


def main():
    parser = argparse.ArgumentParser(description="Cuts a rough edit of a film take.")
    parser.add_argument("--sheet", action="store_true", help="stills of every shot instead of the cut")
    parser.add_argument("--no-music", action="store_true", help="the game's sound only")
    parser.add_argument("--music", help="a music file to use instead of the film's own")
    parser.add_argument("--cut", type=Path, default=CUT, help="another cut list")
    parser.add_argument("--score", metavar="OUT", help="write the music alone to this WAV, and cut nothing")
    args = parser.parse_args()
    if args.score:
        music_alone(args.cut, args.score)
        return
    ffmpeg = find_ffmpeg()
    if args.sheet:
        sheet(ffmpeg)
    else:
        cut(ffmpeg, args)


if __name__ == "__main__":
    main()
