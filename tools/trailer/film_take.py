"""Records a take of the film set: the shots of film/take.txt, in motion, with the game's sound (docs/TRAILER-SCENE.md).

    python tools/trailer/film_take.py [--no-copy]

Runs `runShowcaseShaders -PshowcaseSet=film -PfilmTake` in record.py's private copy of the checkout and records the screen and
the speakers as record.py does, so the same care is needed: leave the machine alone, nothing else playing sound, HDR off.
The take lands in run/trailer/film (raw.mp4, game.wav, meta.json, film_shots.json); tools/trailer/film_cut.py cuts it.
"""
import argparse

from media import find_ffmpeg
from record import OUT, PRIVATE, record_take, sync

TAKE = OUT / "film"
RUN = "run/showcase-shaders"


def film_config(run_dir):
    """The set is designed for the mod's own settings: whatever an earlier trailer run left in the private copy is taken away."""
    (PRIVATE / run_dir / "config" / "create_engines-v2-server.toml").unlink(missing_ok=True)


def main():
    parser = argparse.ArgumentParser(description="Records a take of the film set.")
    parser.add_argument("--no-copy", action="store_true", help="run in the private copy as it is")
    args = parser.parse_args()
    if not args.no_copy:
        sync()
    record_take(find_ffmpeg(), TAKE, "runShowcaseShaders", RUN, ["-PfilmTake"], name="film", config=film_config)


if __name__ == "__main__":
    main()
