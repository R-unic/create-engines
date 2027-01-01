"""Cuts a rough edit of a film take (film_take.py): the shots in the order and at the lengths of film/cut.txt, full frame,
a caption where one is written, the title card (film_title.py), the game's sound over the music (score.py, which plays the
free samples that samples.py fetches).

    python tools/trailer/film_cut.py [--no-music] [--music FILE] [--cut FILE] [--out FILE]
    python tools/trailer/film_cut.py --score OUT.wav  (the music alone, as the cut list asks for it; needs no take)
    python tools/trailer/film_cut.py --sheet          (one frame from the start, middle and end of every shot of the take)

The footage is graded (film_look.py), the ways from shot to shot are film_moves.py's, and each chapter's heading has a little
engine over it (film_chapter.py). The cut lands in run/trailer/film/rough.mp4, the sheets in run/trailer/film/sheet_N.png.
"""
import argparse
import itertools
import json
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path
from typing import NamedTuple

import numpy as np

import film_captions
import film_cat
import film_chapter
import film_look
import film_moves
import film_parts
import film_screen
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
OVERLAP = 0.12  # seconds a shot's sound runs on past each of its cuts, under the next one's
# Seconds into the last piece its iris has drawn in, leaves for its last point, is there, starts to shut and is shut: it draws
# in to the music's last chord
IRIS_AT = (6.25, 6.7, 6.9, 7.2, 7.32)
MEOW = 6.88


class Line(NamedTuple):
    """A piece of the cut as cut.txt has it."""
    name: str  # the shot; `title` is the title card, whose caption is its version line, and `black` a black screen
    seconds: float
    act: str  # the part of the music it is in
    caption: object = None  # a film_captions.Caption, or the title's words
    level: str = ""  # one of LEVELS
    at: float = None  # where in the shot it starts, or None for the shot's middle
    zoom: float = 1.0
    lift: float = 1.0  # how far a dark shot is opened up (film_look.py)
    move: str = ""  # how the film gets to it (film_moves.py), a plain cut without
    screen: bool = False
    iris: tuple = None  # x and y in the picture that the camera and an iris close on at its end, and those it shuts on


def read_cut(path=CUT):
    """The pieces of cut.txt. A `chapter` line heads the caption of the piece under it, and a caption of `+` carries the one
    before it on over the cut. A piece's `act=` is the part of the music it opens, which runs until the next one."""
    lines = []
    heading, chapter, act = "", 0, "drive"
    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        def wrong(what):
            sys.exit(f"cut.txt line {number}: {what}")

        line = line.split("#", 1)[0].strip()
        if not line:
            continue
        if line.startswith("chapter "):
            heading, chapter = line[len("chapter "):].strip(), chapter + 1
            if chapter not in film_chapter.ORDERS:
                wrong(f"the chapters' engine has no {chapter} cylinders")
            continue
        line, _, words = line.partition("|")
        name, seconds, *options = line.split()
        words = words.strip()
        found, say = {}, 0.0
        for option in options:
            key, equals, value = option.partition("=")
            if equals and key in ("at", "zoom", "lift"):
                found[key] = float(value)
            elif equals and key == "say":
                say = float(value)
            elif equals and key == "in":
                if value not in film_moves.MOVES:
                    wrong(f"there is no move {value!r}")
                found["move"] = value
            elif equals and key == "iris":
                found["iris"] = tuple(int(v) for v in value.split(","))
            elif equals and key == "act":
                act = value
                if act not in score.Score.ACTS:
                    wrong(f"the music has no act {act!r}")
            elif option == "screen":
                found["screen"] = True
            elif option in LEVELS:
                found["level"] = option
            else:
                wrong(f"unknown option {option!r}")
        beats = float(seconds) / BEAT
        if abs(beats - round(beats)) > 1e-6:
            wrong(f"{seconds} s is not a whole number of beats ({BEAT} s)")
        if name == "title":
            caption, act = words, "title"
        elif words == "+":
            before = lines[-1].caption if lines else None
            if not isinstance(before, film_captions.Caption):
                wrong("there is no caption to carry on")
            if "move" in found:
                wrong("a caption cannot carry on through a move")
            before.fades_out = False
            caption = film_captions.Caption(before.heading, before.line, fades_in=False, chapter=before.chapter,
                                            since=before.since + frame(lines[-1].seconds))
        elif heading or words:
            caption = film_captions.Caption(heading, words, after=say, chapter=chapter if heading else 0)
        else:
            caption = None
        heading = ""
        lines.append(Line(name, float(seconds), act, caption, **found))
    return lines


def frame(seconds):
    return round(seconds * film_look.FPS)


def load_take(take=TAKE):
    meta = json.loads((take / "meta.json").read_text(encoding="utf-8"))
    listed = json.loads((take / "film_shots.json").read_text(encoding="utf-8"))["shots"]
    return meta, {shot["name"]: (shot["start"], shot["end"]) for shot in listed}


def raised(parts):
    """How far each piece's game sound is turned up, in dB. A take is recorded at any volume, so all go up together, by what
    brings the shots with an engine as the point to their level; each of those is then evened out a little on its own."""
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


def crossed(length, comes, goes):
    """The gains of a sound that comes up over its first `comes` samples and goes over its last `goes`, so that two of them
    laid over one another are as loud as one."""
    least = int(0.02 * RATE)
    comes, goes = max(comes, least), max(goes, least)
    n = np.arange(length)
    return np.sin(np.pi / 2 * np.clip(np.minimum(n / comes, (length - 1 - n) / goes), 0, 1))


def soundtrack(pieces, plan, extras, meta, length, args, ffmpeg, work):
    """The game's sound of each piece laid end to end, over the music `plan` asks for, with `extras` as (seconds, samples,
    gain) on top."""
    total = int(length * RATE)
    game = np.zeros((total, 2))
    under = np.zeros(total)
    recorded = None
    if meta.get("audio_offset") is not None and (args.take / "game.wav").is_file():
        recorded = read_wav(args.take / "game.wav")
    at = 0.0
    parts = []
    # Two shots' sounds cross over one another, each running on a little past the cut
    over = int(OVERLAP * RATE)
    kinds = [level for _, _, level in pieces]
    runs = [(kinds[i - 1] if i else "black", kinds[i + 1] if i + 1 < len(kinds) else "black") for i in range(len(kinds))]
    for (start, seconds, level), ends in zip(pieces, runs):
        silent = recorded is None or LEVELS[level][0] is None
        head, tail = (0 if other in ("silent", "black") or level == "silent" else over for other in ends)
        source = int((meta["audio_offset"] + start) * RATE) if recorded is not None else 0
        # A piece at the very start of the recording has nothing before it to run in from
        head = min(head, source)
        part = np.zeros((0, 2)) if silent else recorded[source - head:source + int(round(seconds * RATE)) + tail].copy()
        parts.append((part, level, head, tail))
    for (start, seconds, level), (part, _, head, tail), up in zip(pieces, parts, raised([p[:2] for p in parts])):
        first, count = int(at * RATE), int(round(seconds * RATE))
        turned = LEVELS[level][1]
        under[first:first + count] = 0.0 if turned is None else meter.gain(turned)
        first -= head
        part = part[:total - first]
        if len(part):
            game[first:first + len(part)] += meter.limited(part * crossed(len(part), 2 * head, 2 * tail)[:, None] * meter.gain(up), 0.7)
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


class Cutter:
    """Makes the pieces of a cut, each a file of its own, and what its soundtrack needs to know of them."""

    def __init__(self, ffmpeg, args, work):
        self.ffmpeg, self.args, self.work = ffmpeg, args, work
        self.meta, self.shots = load_take(args.take)
        self.raw = args.take / "raw.mp4"
        self.textures = film_parts.create_textures(work)
        self.files, self.heard, self.plan, self.extras = [], [], [], []
        self.length = 0.0
        self.engines = []  # the pictures of the chapter's engine that is up
        self.screen = None

    def seek(self, start):
        """Where in the recording the frame at `start` is: just before one, so that rounding cannot fall on the next."""
        return max(0.0, frame(self.meta["offset"] + start) / film_look.FPS - 0.002)

    def designer(self):
        if self.screen is None:
            self.screen = film_screen.Screen(self.ffmpeg, self.raw, self.seek(self.shots[film_screen.SHOP][0]),
                                             self.seek(self.shots["designer"][0]), self.work)
        return self.screen

    def starts(self, lines):
        """Where in the take each piece starts, None for one that is not footage. The ones the take lacks are left out."""
        found = []
        for line in lines:
            if line.name in ("title", "black"):
                found.append((line, None))
                continue
            if line.name not in self.shots:
                print(f"{line.name} is not in the take, left out")
                continue
            begins, ends = self.shots[line.name]
            held = ends - begins
            if line.seconds > held + 1e-6:
                sys.exit(f"cut.txt: {line.name} needs {line.seconds} s of a {held:.2f} s shot")
            found.append((line, begins + ((held - line.seconds) / 2 if line.at is None else min(line.at, held - line.seconds))))
        return found

    def shown(self, line, start, count):
        """`count` finished frames of a piece's shot from `start`, for a move: without a caption."""
        return film_look.frames(self.ffmpeg, self.raw, self.seek(start), count, line.lift, line.zoom)

    def moved(self, before, start_before, line, start):
        """The frames of the move into `line`, over the cut from the piece `before` it."""
        move = film_moves.MOVES[line.move]
        count, early = move.before + move.after, move.before / film_look.FPS
        if line.move in ("open", "shut"):
            screen = self.designer()
            shop = self.shots[film_screen.SHOP][0]
            window = start if line.move == "open" else start_before + before.seconds
            return screen.swing(film_screen.plain(self.ffmpeg, self.raw, self.seek(window), count),
                                film_look.frames(self.ffmpeg, self.raw, self.seek(shop), count, film_screen.SHOP_LIFT),
                                line.move == "open")
        new = self.shown(line, start - early, count)
        if line.move == "punch":
            return film_moves.punch(new)
        old = self.shown(before, start_before + before.seconds - early, count)
        if line.move == "wheel":
            return film_moves.wheel(old, new, self.textures)
        return film_moves.whip(old, new, left=line.move == "whip_left")

    def make(self, lines):
        pieces = self.starts(lines)
        for index, (line, start) in enumerate(pieces):
            out = self.work / f"{index:02d}_{line.name}.mp4"
            first, last = frame(self.length), frame(self.length + line.seconds)
            before, start_before = pieces[index - 1] if index else (None, None)
            after = pieces[index + 1][0] if index + 1 < len(pieces) else None
            head = film_moves.MOVES[line.move].after if line.move else 0
            tail = film_moves.MOVES[after.move].before if after and after.move else 0
            if line.move:
                if line.move != "punch" and start_before is None:
                    sys.exit(f"cut.txt: {line.name} moves in from a piece that is not footage")
                swung = out.with_name(out.stem + "_move.mp4")
                film_look.write_frames(self.ffmpeg, self.moved(before, start_before, line, start), swung)
                self.files.append(swung)
            count = last - first - head - tail
            if line.name == "title":
                self.title(line, before, start_before, out)
            elif line.name == "black":
                # What the music was playing rings on over it
                film_captions.render_black(self.ffmpeg, count, out)
            else:
                self.footage(line, start, head, count, out, before, lines)
            self.files.append(out)
            kind = line.name if start is None else line.level
            self.heard.append((start if start is not None else start_before + before.seconds if line.name == "title" else 0.0,
                               line.seconds, kind))
            self.plan.append(score.Piece(self.length, line.seconds, line.act, line.level == "silent"))
            self.length += line.seconds
            print(f"  {self.length:6.2f} s  {line.name}", flush=True)

    def title(self, line, before, start_before, out):
        # The card lies over the footage running on from the piece before it
        if start_before is None or start_before + before.seconds + line.seconds > self.shots[before.name][1] + 1e-6:
            sys.exit("cut.txt: the title needs a piece before it whose shot runs on as long as the card")
        film_title.render(self.ffmpeg, self.raw, self.seek(start_before + before.seconds), line.seconds, line.caption, out, before.lift)
        # The card's crash as "CREATE" lands is left out under the music, which plays its own there
        self.extras += [(self.length + when, sound, gain) for when, sound, gain in film_title.sounds()
                        if self.args.no_music or when != film_title.HIT]

    def footage(self, line, start, head, count, out, before, lines):
        caption, skipped = line.caption, head / film_look.FPS
        if caption and caption.chapter and not caption.since:
            # Its pictures for as long as the heading stays, over however many pieces
            carried = lines[lines.index(line):]
            up = line.seconds + sum(piece.seconds for piece in itertools.takewhile(
                lambda piece: isinstance(piece.caption, film_captions.Caption) and piece.caption.since, carried[1:]))
            self.engines = film_chapter.pictures(caption.chapter, frame(up), self.textures)
            lands = self.length + skipped + caption.after + film_captions.COMES + film_chapter.ARRIVES
            self.extras += film_chapter.sounds(lands, caption.chapter)
        closing = None
        if line.iris:
            x, y, last_x, last_y = line.iris
            closing = self.work / "iris.gray", (x, y), IRIS_AT[0]
            film_look.iris(closing[0], line.seconds, ((last_x - x) * film_look.PUSH, (last_y - y) * film_look.PUSH), *IRIS_AT)
            self.extras += [(self.length + when, sound, gain) for when, sound, gain in film_cat.sounds(self.ffmpeg, MEOW)]
        film_captions.render_piece(self.ffmpeg, self.raw, self.seek(start + skipped), count, caption, out, self.work, line.zoom,
                                   line.lift, self.designer() if line.screen else None,
                                   self.engines if caption and caption.chapter else None,
                                   RISE if before and before.name == "black" else 0.0, closing)


def cut(ffmpeg, args):
    work = Path(tempfile.mkdtemp(prefix="film_cut_"))
    try:
        cutter = Cutter(ffmpeg, args, work)
        cutter.make(read_cut(args.cut))
        length = cutter.length
        sound = soundtrack(cutter.heard, cutter.plan, cutter.extras, cutter.meta, length, args, ffmpeg, work)
        listing = work / "pieces.txt"
        listing.write_text("".join(f"file '{f.as_posix()}'\n" for f in cutter.files), encoding="utf-8")
        out = args.out or args.take / "rough.mp4"
        subprocess.run(ffmpeg_command(ffmpeg, "-f", "concat", "-safe", "0", "-i", str(listing), "-i", str(sound), "-map", "0:v",
                                      "-map", "1:a", "-c:v", "copy", "-c:a", "aac", "-b:a", "320k", "-ar", str(RATE), "-t",
                                      f"{length:.3f}", "-movflags", "+faststart", str(out)), check=True)
        print(f"rough cut: {out} ({length:.1f} s of the {LIMIT:.0f} allowed, {len(cutter.plan)} pieces)")
    finally:
        shutil.rmtree(work, ignore_errors=True)


def sheet(ffmpeg, take):
    """One row for each shot of the take: its start, middle and end; six shots to a sheet."""
    meta, shots = load_take(take)
    work = Path(tempfile.mkdtemp(prefix="film_sheet_"))
    try:
        rows = []
        for name, (begins, ends) in shots.items():
            frames = []
            for i, t in enumerate((begins + 0.1, (begins + ends) / 2, ends - 0.1)):
                frame = work / f"{name}_{i}.png"
                label = f",drawtext=fontfile='{FONT}':text='{name}':fontsize=28:fontcolor=yellow:x=8:y=8" if i == 0 else ""
                subprocess.run(ffmpeg_command(ffmpeg, "-ss", f"{meta['offset'] + t:.3f}", "-i", str(take / "raw.mp4"), "-frames:v",
                                              "1", "-vf", "scale=640:360" + label, str(frame)), check=True)
                frames.append(frame)
            row = work / f"row_{len(rows):02d}.png"
            subprocess.run(ffmpeg_command(ffmpeg, *[a for f in frames for a in ("-i", str(f))], "-filter_complex",
                                          "hstack=inputs=3", str(row)), check=True)
            rows.append(row)
        for number, first in enumerate(range(0, len(rows), 6), 1):
            some = rows[first:first + 6]
            out = take / f"sheet_{number}.png"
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
    for line in read_cut(path):
        plan.append(score.Piece(length, line.seconds, line.act, line.level == "silent"))
        length += line.seconds
    write_wav(out, score.render(plan), RATE)
    print(f"music: {out} ({length:.1f} s)")


def main():
    parser = argparse.ArgumentParser(description="Cuts a rough edit of a film take.")
    parser.add_argument("--sheet", action="store_true", help="stills of every shot instead of the cut")
    parser.add_argument("--take", type=Path, default=TAKE, help="the folder of another take; the cut and sheets go there too")
    parser.add_argument("--no-music", action="store_true", help="the game's sound only")
    parser.add_argument("--music", help="a music file to use instead of the film's own")
    parser.add_argument("--cut", type=Path, default=CUT, help="another cut list")
    parser.add_argument("--out", type=Path, help="where the cut goes instead")
    parser.add_argument("--score", metavar="OUT", help="write the music alone to this WAV, and cut nothing")
    args = parser.parse_args()
    if args.score:
        music_alone(args.cut, args.score)
        return
    ffmpeg = find_ffmpeg()
    if args.sheet:
        sheet(ffmpeg, args.take)
    else:
        cut(ffmpeg, args)


if __name__ == "__main__":
    main()
