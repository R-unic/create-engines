"""The film's vertical teaser (9:16, for YouTube Shorts and the like), cut from a film take (film_take.py) by the pieces of
film/teaser.txt: each shot graded as the film is and cropped to a tall window, big words over it, the game's sound over the
music (score.py), and an end piece where the film's title machine is put together again, tall (film_title_tall.py), with the
AI notice and an arrow to the full trailer.

    python tools/trailer/film_teaser.py [--take DIR] [--no-music] [--music FILE]

It writes teaser.mp4, teaser.srt, teaser_thumbnail.png and teaser_description.txt into the take's folder, and thumbnail.png,
the full trailer's 16:9 thumbnail (teaser.txt's `thumbnail` lines), beside them
(run/trailer/film unless --take names another).
"""
import argparse
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path
from typing import NamedTuple

import film_cut
import film_look
import film_screen
import film_thumbnail
import film_title_tall
import render
import score
from export import thumbnail, write_srt, write_vertical_description
from media import HERE, ffmpeg_command, find_ffmpeg
from plan import Piece, Shot, Take, read_captions

TEASER = HERE / "film" / "teaser.txt"
CREDITS = HERE / "film" / "credits.txt"
SIZE = (1080, 1920)
WINDOW = 608  # how wide the 9:16 window out of a 1920x1080 frame is
# The engine in the Designer's preview in a 1920x1080 recording (x, y, width, height), and how far down the teaser it is laid
PREVIEW, PREVIEW_Y = (601, 230, 460, 400), 170


class Line(NamedTuple):
    """A piece of the teaser as teaser.txt has it."""
    name: str
    seconds: float
    words: str
    at: float = None  # where in the shot it starts, or None for the shot's middle
    x: tuple = (0.5, 0.5)  # the tall window's place across the shot, as it starts and as it ends
    zoom: float = 1.0
    lift: float = 1.0
    act: str = ""  # the part of the music it opens
    level: str = ""  # one of film_cut.LEVELS
    punch: bool = False
    screen: bool = False
    end: bool = False


def read_teaser(path=TEASER):
    """The pieces of teaser.txt, and its `key: value` lines."""
    lines, said = [], {}
    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        def wrong(what):
            sys.exit(f"teaser.txt line {number}: {what}")

        line = line.strip()
        if not line or line.startswith("#"):
            continue
        keyed = re.match(r"([a-z_]+): (.*)", line)
        if keyed:
            said[keyed[1]] = keyed[2].strip()
            continue
        line, _, words = line.partition("|")
        name, seconds, *options = line.split()
        found = {}
        for option in options:
            key, equals, value = option.partition("=")
            if equals and key in ("at", "zoom", "lift"):
                found[key] = float(value)
            elif equals and key == "x":
                start, _, end = value.partition(">")
                found["x"] = (float(start), float(end or start))
            elif equals and key == "act" and value in score.Score.ACTS:
                found["act"] = value
            elif option in ("punch", "screen", "end"):
                found[option] = True
            elif option in ("engine", "silent"):
                found["level"] = option
            else:
                wrong(f"unknown option {option!r}")
        beats = float(seconds) / film_cut.BEAT
        if abs(beats - round(beats)) > 1e-6:
            wrong(f"{seconds} s is not a whole number of beats ({film_cut.BEAT} s)")
        if not words.strip():
            wrong("every piece has words")
        lines.append(Line(name, float(seconds), words.strip(), **found))
    if not lines or not lines[-1].end or any(line.end for line in lines[:-1]):
        sys.exit("teaser.txt: the last piece, and only the last, must be the `end` piece")
    return lines, said


def starting(line, shot):
    """How far into its shot a piece starts."""
    if line.seconds > shot.length + 1e-6:
        sys.exit(f"teaser.txt: {line.name} needs {line.seconds} s of a {shot.length:.2f} s shot")
    return (shot.length - line.seconds) / 2 if line.at is None else min(line.at, shot.length - line.seconds)


def footage(graph, raw, start, line):
    """The piece's own picture as [v0], in RGB."""
    graph.add_input("-ss", f"{start:.4f}", "-t", f"{line.seconds + 0.1:.4f}", "-i", str(raw))
    window = f"{WINDOW / line.zoom:.0f}:{1080 / line.zoom:.0f}"
    a, b = line.x
    across = f"(iw-ow)*({a}+({b - a})*min(1,t/{line.seconds}))"
    graph.chains += [f"[0:v]{film_look.fitted()},split[f][near]", film_look.grade("f", "graded", line.lift)]
    tall = f"[graded]crop={window}:'{across}':(ih-oh)/2,scale={SIZE[0]}:{SIZE[1]}:flags=lanczos"
    if not line.screen:
        graph.chains += ["[near]nullsink", f"{tall},unsharp=5:5:0.4,format=gbrp[v0]"]
        return
    # The window's own colours are left as they are (film_screen.py)
    x, y, width, height = PREVIEW
    graph.chains += [f"{tall},scale=270:480,gblur=sigma=7,lutrgb=r='val*0.5':g='val*0.5':b='val*0.5',"
                     f"scale={SIZE[0]}:{SIZE[1]}:flags=bicubic,format=gbrp[back]",
                     f"[near]crop={width}:{height}:{x}:{y},scale={SIZE[0]}:-2:flags=lanczos,format=gbrp[preview]",
                     f"[back][preview]overlay=0:{PREVIEW_Y}:format=gbrp[v0]"]


def piece_file(ffmpeg, work, index, line, raw, start, said):
    """Renders one piece with its words, or for the end piece the title card over its footage."""
    out = work / f"teaser_{index:02d}.mp4"
    graph = render.FilterGraph(overlaid=":format=gbrp", finish=film_look.TO_YUV)
    footage(graph, raw, start, line)
    if line.end:
        graph.chains.append("[v0]format=rgb24[card]")
        picture = (*graph.inputs, "-filter_complex", ";".join(graph.chains), "-map", "[card]")
        film_title_tall.render(ffmpeg, picture, line.seconds, line.words, said["vertical_pointer"], out)
        return out
    # The words are on the first frame of the teaser, which a feed shows before it plays, and pop in on each cut after
    piece = Piece(kind="shot", name=line.name, dur=line.seconds, mix="", big=line.words, hook=index == 0, punch=line.punch)
    render.dress(graph, "tall", piece, index, work, {})
    script = work / f"graph_{index:02d}.txt"
    script.write_text(";\n".join(graph.chains), encoding="utf-8")
    subprocess.run(ffmpeg_command(ffmpeg, *graph.inputs, "-/filter_complex", str(script), "-map", "[v]", "-frames:v",
                                  str(film_cut.frame(line.seconds)), *film_look.ENCODE, "-an", str(out)), check=True)
    return out


def thumbnails(ffmpeg, said, shots, work, take):
    """The teaser's tall thumbnail and the full trailer's wide one."""
    film_thumbnail.thumbnail(ffmpeg, said, shots, work, take / "teaser_thumbnail.png")
    thumbnail(ffmpeg, said, shots, work, take / "thumbnail.png")


def cut(ffmpeg, args, work):
    lines, said = read_teaser()
    said = {**read_captions(), **said}
    meta, listed = film_cut.load_take(args.take)
    raw = args.take / "raw.mp4"
    take = Take(raw=str(raw), offset=meta["offset"], audio=None, audio_offset=0.0)
    shots = {name: Shot(name, begins, ends, take) for name, (begins, ends) in listed.items()}
    if args.thumbnail:
        thumbnails(ffmpeg, said, shots, work, args.take)
        return
    missing = sorted({line.name for line in lines} - shots.keys())
    if missing:
        sys.exit(f"teaser.txt: the take lacks {', '.join(missing)}")
    files, heard, plan, captions, extras = [], [], [], [], []
    length, act = 0.0, "drive"
    for index, line in enumerate(lines):
        begins = shots[line.name].start + starting(line, shots[line.name])
        # Just before a frame, so that rounding cannot fall on the next
        seek = max(0.0, film_cut.frame(meta["offset"] + begins) / film_look.FPS - 0.002)
        files.append(piece_file(ffmpeg, work, index, line, raw, seek, said))
        act = line.act or act
        heard.append((begins, line.seconds, "title" if line.end else line.level))
        if line.end:
            extras = [(length + when, sound, gain) for when, sound, gain in film_title_tall.sounds(not args.no_music)]
        plan.append(score.Piece(length, line.seconds, act, line.level == "silent"))
        captions.append((length, length + line.seconds, line.words.replace(" / ", " ")))
        length += line.seconds
        print(f"  {length:6.2f} s  {line.name}", flush=True)
    sound = film_cut.soundtrack(heard, plan, extras, meta, length, args, ffmpeg, work)
    listing = work / "pieces.txt"
    listing.write_text("".join(f"file '{f.as_posix()}'\n" for f in files), encoding="utf-8")
    out = args.take / "teaser.mp4"
    subprocess.run(ffmpeg_command(ffmpeg, "-f", "concat", "-safe", "0", "-i", str(listing), "-i", str(sound), "-map", "0:v", "-map",
                                  "1:a", "-c:v", "copy", "-c:a", "aac", "-b:a", "320k", "-ar", str(film_cut.RATE), "-t",
                                  f"{length:.3f}", "-movflags", "+faststart", str(out)), check=True)
    write_srt(out.with_suffix(".srt"), captions)
    thumbnails(ffmpeg, said, shots, work, args.take)
    description = args.take / "teaser_description.txt"
    write_vertical_description(description, said)
    # The music's makers, as credits.txt asks: everything under its rule
    credits = CREDITS.read_text(encoding="utf-8").split("----", 1)[1].strip()
    description.write_text(description.read_text(encoding="utf-8").rstrip() + "\n\n" + credits + "\n", encoding="utf-8")
    print(f"teaser: {out} ({length:.1f} s)")


def main():
    parser = argparse.ArgumentParser(description="Cuts the film's vertical teaser from a take.")
    parser.add_argument("--take", type=Path, default=film_cut.TAKE, help="the take's folder; the teaser goes there too")
    parser.add_argument("--no-music", action="store_true", help="the game's sound only")
    parser.add_argument("--music", help="a music file to use instead of the film's own")
    parser.add_argument("--thumbnail", action="store_true", help="the two thumbnails only")
    args = parser.parse_args()
    work = Path(tempfile.mkdtemp(prefix="film_teaser_"))
    try:
        cut(find_ffmpeg(), args, work)
    finally:
        shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    main()
