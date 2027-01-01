"""Records a take of the film set: the shots of film/take.txt, in motion, with the game's sound (docs/TRAILER-SCENE.md).

    python tools/trailer/film_take.py [--no-copy] [--proof]

Runs `runShowcaseShaders -PshowcaseSet=film -PfilmTake` in record.py's private copy of the checkout and records the screen and
the speakers as record.py does, so the same care is needed: leave the machine alone, nothing else playing sound, HDR off.
The take lands in run/trailer/film (raw.mp4, game.wav, meta.json, film_shots.json); tools/trailer/film_cut.py cuts it.

--proof records nothing: the take is played in a window, silent, with a picture every second and a half of each shot, so the
set and the framing are checked while the machine stays usable. The pictures and their contact sheets land in
run/trailer/film/proof.
"""
import argparse
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

from media import ffmpeg_command, find_ffmpeg
from record import OUT, PRIVATE, TRAILER_POWER, record_take, sync, write_config

TAKE = OUT / "film"
RUN = "run/showcase-shaders"


def film_config(run_dir):
    """The mod's own settings but for the trailers' speed scale, which turns every shaft faster so the engines sound as engines
    do: whatever else an earlier trailer run left in the private copy is taken away. The set's governors and belt allow for it."""
    (PRIVATE / run_dir / "config" / "create_engines-v2-server.toml").unlink(missing_ok=True)
    write_config(run_dir, (("power", TRAILER_POWER),))


def proof(ffmpeg):
    """Plays the take for pictures only and lays them out: a row for each shot."""
    pictures = PRIVATE / RUN / "screenshots"
    for old in pictures.glob("film_proof_*.png"):
        old.unlink()
    film_config(RUN)
    game = subprocess.Popen([str(PRIVATE / "gradlew.bat"), "runShowcaseShaders", "-PshowcaseSet=film", "-PfilmTake=proof",
                             "--offline", "--no-daemon", "--console=plain"], cwd=PRIVATE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                            text=True, encoding="utf-8", errors="replace")
    ended = False
    for line in game.stdout:
        ended = ended or "after the film" in line
        if "Showcase film" in line or "Film:" in line or "/ERROR]" in line and "Film" in line:
            print(line.rstrip(), flush=True)
    game.wait()
    taken = sorted(pictures.glob("film_proof_*.png"))
    out = TAKE / "proof"
    shutil.rmtree(out, ignore_errors=True)
    out.mkdir(parents=True)
    for picture in taken:
        shutil.copy(picture, out / picture.name)
    sheets(ffmpeg, out)
    if not ended:
        sys.exit("the game closed before the take ended: its log is in " + str(PRIVATE / RUN / "logs"))
    print(f"{len(taken)} pictures and their sheets are in {out}")


def sheets(ffmpeg, folder):
    """sheet_N.png: one row for each shot, its pictures side by side, five shots to a sheet."""
    rows = {}
    for picture in sorted(folder.glob("film_proof_*.png")):
        number, name = re.match(r"film_proof_(\d+)_(.+)_\d+", picture.stem).groups()
        rows.setdefault((int(number), name), []).append(picture)
    if not rows:
        return
    widest = max(len(frames) for frames in rows.values())
    work = Path(tempfile.mkdtemp(prefix="film_proof_"))
    try:
        made = []
        for (number, name), frames in sorted(rows.items()):
            row = work / f"row_{number:02d}.png"
            filters = "".join(f"[{i}]scale=384:216[s{i}];" for i in range(len(frames)))
            filters += "".join(f"[s{i}]" for i in range(len(frames)))
            if len(frames) > 1:
                filters += f"hstack=inputs={len(frames)},"
            filters += (f"pad={384 * widest}:216,drawtext=fontfile='C\\:/Windows/Fonts/arial.ttf':text='{number} {name}'"
                        ":fontsize=20:fontcolor=yellow:x=6:y=6")
            inputs = [a for frame in frames for a in ("-i", str(frame))]
            subprocess.run(ffmpeg_command(ffmpeg, *inputs, "-filter_complex", filters, "-frames:v", "1", str(row)), check=True)
            made.append(row)
        for index, first in enumerate(range(0, len(made), 5), 1):
            some = made[first:first + 5]
            inputs = [a for row in some for a in ("-i", str(row))]
            stack = ["-filter_complex", f"vstack=inputs={len(some)}"] if len(some) > 1 else []
            subprocess.run(ffmpeg_command(ffmpeg, *inputs, *stack, str(folder / f"sheet_{index}.png")), check=True)
    finally:
        shutil.rmtree(work, ignore_errors=True)


def main():
    parser = argparse.ArgumentParser(description="Records a take of the film set.")
    parser.add_argument("--no-copy", action="store_true", help="run in the private copy as it is")
    parser.add_argument("--proof", action="store_true", help="play the take for pictures only, without recording")
    args = parser.parse_args()
    if not args.no_copy:
        sync()
    if args.proof:
        proof(find_ffmpeg())
        return
    record_take(find_ffmpeg(), TAKE, "runShowcaseShaders", RUN, ["-PfilmTake"], name="film", config=film_config)


if __name__ == "__main__":
    main()
