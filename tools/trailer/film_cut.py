"""Cuts a rough edit of a film take (film_take.py): the shots in the order and at the lengths of film/cut.txt, full frame,
a caption where one is written, the game's sound over a temporary track at the story's tempo.

    python tools/trailer/film_cut.py [--no-music] [--music FILE]
    python tools/trailer/film_cut.py --sheet      (one frame from the start, middle and end of every shot of the take)

It is for judging the story, the shots and the timing, not for posting: there is no title, no grade and no end card.
The cut lands in run/trailer/film/rough.mp4, the sheets in run/trailer/film/sheet_N.png.
"""
import argparse
import json
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

import music
from media import HERE, RATE, ffmpeg_command, find_ffmpeg, read_wav, write_wav
from record import OUT

TAKE = OUT / "film"
CUT = HERE / "film" / "cut.txt"
BPM = 96  # the governor holds the hero at 96 rpm: its crank turns once a beat
BEAT = 60.0 / BPM
LIMIT = 150.0  # the longest the trailer may run (docs/TRAILER.md)
FONT = "C\\:/Windows/Fonts/segoeuib.ttf"
# How loud the game and the music are under a piece: as it comes, with the engine as the point, with the music stopped
LEVELS = {"": (0.6, 0.55), "engine": (1.0, 0.2), "silent": (1.0, 0.0)}


def read_cut():
    """The lines of cut.txt as (shot, seconds, at or None, zoom, level, caption)."""
    lines = []
    for number, line in enumerate(CUT.read_text(encoding="utf-8").splitlines(), 1):
        line = line.split("#", 1)[0].strip()
        if not line:
            continue
        line, _, caption = line.partition("|")
        name, seconds, *options = line.split()
        at, zoom, level = None, 1.0, ""
        for option in options:
            if option.startswith("at="):
                at = float(option[3:])
            elif option.startswith("zoom="):
                zoom = float(option[5:])
            elif option in LEVELS:
                level = option
            else:
                sys.exit(f"cut.txt line {number}: unknown option {option!r}")
        beats = float(seconds) / BEAT
        if abs(beats - round(beats)) > 1e-6:
            sys.exit(f"cut.txt line {number}: {seconds} s is not a whole number of beats ({BEAT} s)")
        lines.append((name, float(seconds), at, zoom, level, caption.strip()))
    return lines


def load_take():
    meta = json.loads((TAKE / "meta.json").read_text(encoding="utf-8"))
    listed = json.loads((TAKE / "film_shots.json").read_text(encoding="utf-8"))["shots"]
    return meta, {shot["name"]: (shot["start"], shot["end"]) for shot in listed}


def render_piece(ffmpeg, start, seconds, zoom, caption, out, work):
    filters = f"fps=60,crop=iw/{zoom}:ih/{zoom},scale=1920:1080"
    if caption:
        text = work / f"{out.stem}.txt"
        text.write_text(caption, encoding="utf-8")
        path = text.as_posix().replace(":", "\\:")
        filters += (f",drawtext=fontfile='{FONT}':textfile='{path}':fontsize=54:fontcolor=white:borderw=4:"
                    "bordercolor=black@0.7:x=(w-text_w)/2:y=h-150")
    subprocess.run(ffmpeg_command(ffmpeg, "-ss", f"{start:.3f}", "-i", str(TAKE / "raw.mp4"), "-t", f"{seconds:.3f}", "-vf",
                                  filters, "-an", "-c:v", "libx264", "-preset", "veryfast", "-crf", "18", "-pix_fmt",
                                  "yuv420p", str(out)), check=True)


def soundtrack(pieces, meta, length, args, ffmpeg, work):
    """The game's sound of each piece laid end to end, over the music."""
    import numpy as np
    total = int(length * RATE)
    game = np.zeros((total, 2))
    under = np.zeros(total)
    recorded = None
    if meta.get("audio_offset") is not None and (TAKE / "game.wav").is_file():
        recorded = read_wav(TAKE / "game.wav")
        # A take made with Windows' volume low is brought up: the loudest moment of the whole recording to half of full scale
        recorded = recorded * min(8.0, 0.5 / max(1e-4, float(np.abs(recorded).max())))
    fade = int(0.02 * RATE)
    at = 0.0
    for start, seconds, level in pieces:
        first, count = int(at * RATE), int(round(seconds * RATE))
        count = min(count, total - first)
        heard, played = LEVELS[level]
        under[first:first + count] = played
        if recorded is not None:
            source = int((meta["audio_offset"] + start) * RATE)
            part = recorded[source:source + count].copy()
            ramp = np.minimum(1, np.minimum(np.arange(len(part)), len(part) - np.arange(len(part))) / fade)
            game[first:first + len(part)] = part * ramp[:, None] * heard
        at += seconds
    mix = game
    if not args.no_music:
        if args.music:
            wav = work / "music.wav"
            subprocess.run(ffmpeg_command(ffmpeg, "-i", args.music, "-ar", str(RATE), "-ac", "2", "-c:a", "pcm_s16le", str(wav)),
                           check=True)
        else:
            # The trailer's own synth at this story's tempo (it reads these at each call)
            music.BEAT, music.STEP, music.BAR = BEAT, BEAT / 4, BEAT * 4
            raw = work / "synth.wav"
            write_wav(raw, music.render(length + 1), music.SR)
            wav = work / "music.wav"
            subprocess.run(ffmpeg_command(ffmpeg, "-i", str(raw), "-ar", str(RATE), "-c:a", "pcm_s16le", str(wav)), check=True)
        track = read_wav(wav)[:total]
        # A change of level takes a tenth of a second, so the music does not click in and out
        width = int(0.1 * RATE)
        eased = np.convolve(under, np.ones(width) / width, mode="same")
        mix = game + np.pad(track, ((0, total - len(track)), (0, 0))) * eased[:, None]
    out = work / "mix.wav"
    write_wav(out, mix, RATE)
    return out


def cut(ffmpeg, args):
    meta, shots = load_take()
    pieces, files = [], []
    work = Path(tempfile.mkdtemp(prefix="film_cut_"))
    try:
        length = 0.0
        for index, (name, seconds, at, zoom, level, caption) in enumerate(read_cut()):
            if name not in shots:
                print(f"{name} is not in the take, left out")
                continue
            begins, ends = shots[name]
            held = ends - begins
            if seconds > held + 1e-6:
                sys.exit(f"cut.txt: {name} needs {seconds} s of a {held:.2f} s shot")
            start = begins + ((held - seconds) / 2 if at is None else min(at, held - seconds))
            out = work / f"{index:02d}_{name}.mp4"
            render_piece(ffmpeg, meta["offset"] + start, seconds, zoom, caption, out, work)
            files.append(out)
            pieces.append((start, seconds, level))
            length += seconds
        sound = soundtrack(pieces, meta, length, args, ffmpeg, work)
        listing = work / "pieces.txt"
        listing.write_text("".join(f"file '{f.as_posix()}'\n" for f in files), encoding="utf-8")
        out = TAKE / "rough.mp4"
        subprocess.run(ffmpeg_command(ffmpeg, "-f", "concat", "-safe", "0", "-i", str(listing), "-i", str(sound), "-map", "0:v",
                                      "-map", "1:a", "-c:v", "copy", "-af", "loudnorm=I=-14:TP=-2", "-c:a", "aac", "-b:a",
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


def main():
    parser = argparse.ArgumentParser(description="Cuts a rough edit of a film take.")
    parser.add_argument("--sheet", action="store_true", help="stills of every shot instead of the cut")
    parser.add_argument("--no-music", action="store_true", help="the game's sound only")
    parser.add_argument("--music", help="a music file to use instead of the temporary track")
    args = parser.parse_args()
    ffmpeg = find_ffmpeg()
    if args.sheet:
        sheet(ffmpeg)
    else:
        cut(ffmpeg, args)


if __name__ == "__main__":
    main()
