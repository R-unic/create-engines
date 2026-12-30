"""How the film cut looks (film_cut.py): the grade every piece of footage gets, how its pieces are encoded, and the iris that
closes on the last one.

The grade is light, on the author's word (2026-11-26: a strong one was "a little excessive"): a little more colour, lamps and
fire that glow, shadows a touch cool beside warm lights. A shot filmed dark is opened up first, by its piece's `lift=`.
"""
import subprocess

import numpy as np

from media import ffmpeg_command

SIZE = (1920, 1080)
FPS = 60
# Every piece says what its colours mean, and is made in the matrix it says: without that, footage that had passed through RGB
# came out with its reds and greens moved
TO_YUV = "scale=out_color_matrix=bt709:out_range=tv,format=yuv420p,setparams=color_primaries=bt709:color_trc=bt709:colorspace=bt709"
ENCODE = ("-c:v", "libx264", "-preset", "fast", "-crf", "16", "-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc",
          "bt709", "-color_range", "tv")
VIBRANCE = 0.16
GLOW_FROM, GLOW, GLOW_REACH = 0.74, 0.30, 9  # how bright a thing is before it glows, how strongly, and pixels at quarter size
TOE = 0.2  # how bright a thing is before `lift=` acts on it in full
DRAWS, PUSH = 0.95, 1.8  # seconds the last shot's iris takes to draw in, and how close the camera goes with it
IRIS = (120, 68)  # the iris is drawn this small, so that its edge is made of blocks


def grade(source, out, lift=1.0, name="g"):
    """The filters that take the footage labelled `source` to the graded picture labelled `out`. `name` keeps the labels of two
    grades in one graph apart. `lift` over 1 opens the shadows and middle tones and leaves black and white where they are."""
    # The deepest shadows are left as they are, or a night shot turns grey
    v, bright = "(val/maxval)", f"max(0,val/maxval-{GLOW_FROM})/{1 - GLOW_FROM:.3f}"
    opened = f"maxval*({v}+(pow({v},{1 / lift:.4f})-{v})*min(1,{v}/{TOE}))"
    return (f"[{source}]format=gbrp10le,lutrgb=r='{opened}':g='{opened}':b='{opened}',"
            f"colorbalance=rs=-0.015:bs=0.025:rh=0.02:bh=-0.02,vibrance=intensity={VIBRANCE},split[{name}a][{name}b];"
            f"[{name}b]scale=480:270,lutrgb=r='maxval*{bright}':g='maxval*{bright}':b='maxval*{bright}',"
            f"gblur=sigma={GLOW_REACH},scale={SIZE[0]}:{SIZE[1]}:flags=bicubic[{name}c];"
            f"[{name}a][{name}c]blend=all_mode=screen:all_opacity={GLOW}[{out}]")


def fitted(zoom=1.0):
    """The filters that bring footage to the cut's size and rate, cropped to its middle by `zoom`."""
    crop = f"crop=iw/{zoom}:ih/{zoom}," if zoom != 1 else ""
    return f"fps={FPS},{crop}scale={SIZE[0]}:{SIZE[1]}:flags=lanczos"


def frames(ffmpeg, raw, start, count, lift=1.0, zoom=1.0):
    """`count` graded frames of `raw` from `start` on, as an array of (frame, row, column, RGB)."""
    graph = f"[0:v]{fitted(zoom)}[f];{grade('f', 'v', lift)};[v]format=rgb24[o]"
    got = subprocess.run(ffmpeg_command(ffmpeg, "-ss", f"{max(0.0, start):.4f}", "-i", str(raw), "-filter_complex", graph, "-map", "[o]",
                                        "-frames:v", str(count), "-f", "rawvideo", "-"), stdout=subprocess.PIPE, check=True).stdout
    found = np.frombuffer(got, dtype=np.uint8).reshape(-1, SIZE[1], SIZE[0], 3)
    if len(found) < count:
        found = np.concatenate([found, np.repeat(found[-1:], count - len(found), axis=0)])
    return found


def write_frames(ffmpeg, pictures, out):
    """Writes RGB pictures, one a frame, as a piece of the cut."""
    sink = subprocess.Popen(ffmpeg_command(ffmpeg, "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{SIZE[0]}x{SIZE[1]}", "-r", str(FPS),
                                           "-i", "-", "-vf", TO_YUV, *ENCODE, str(out)), stdin=subprocess.PIPE)
    for picture in pictures:
        sink.stdin.write(np.asarray(picture, dtype=np.uint8).tobytes())
    sink.stdin.close()
    if sink.wait() != 0:
        raise SystemExit(f"ffmpeg could not write {out}")


def pushed(at, closes):
    """The filter that takes the camera in on the point `at` (pixels) and brings it to the middle, by `closes` seconds."""
    u = f"clip((on/{FPS}-{closes - DRAWS})/{DRAWS},0,1)"
    k = f"({u}*{u}*(3-2*{u}))"
    wide, high = (f"({side / 2}/(1+{PUSH - 1}*{k}))" for side in SIZE)
    x, y = (f"({side / 2}+{to - side / 2}*{k})" for side, to in zip(SIZE, at))
    return (f"perspective=x0='{x}-{wide}':y0='{y}-{high}':x1='{x}+{wide}':y1='{y}-{high}':x2='{x}-{wide}':y2='{y}+{high}'"
            f":x3='{x}+{wide}':y3='{y}+{high}':interpolation=cubic:eval=frame")


def iris(path, seconds, last, closes, holds, narrows, waits, shuts):
    """Writes the iris of a piece `seconds` long as grey frames of IRIS: white where the picture is covered. It draws in on the
    middle by `closes` seconds and stays a round window until `holds`; by `narrows` it has gone to a small one round `last`
    (pixels from the middle), and between `waits` and `shuts` it closes on that."""
    width, height = IRIS
    y, x = np.mgrid[0:height, 0:width]
    x, y = (x + 0.5) * SIZE[0] / width - SIZE[0] / 2, (y + 0.5) * SIZE[1] / height - SIZE[1] / 2
    wide, both, one = float(np.hypot(x, y).max()) + 20, 385.0, 150.0

    def bounce(since):
        # It lands with a little spring, as something heavy would
        return 26 * np.exp(-since * 11) * np.sin(since * 30) if since > 0 else 0.0

    with open(path, "wb") as sink:
        for number in range(round(seconds * FPS)):
            t = number / FPS
            drawn = 1 - (1 - np.clip(1 - (closes - t) / DRAWS, 0, 1)) ** 2.2
            gone = np.clip((t - holds) / (narrows - holds), 0, 1)
            gone = gone * gone * (3 - 2 * gone)
            shut = np.clip((t - waits) / (shuts - waits), 0, 1)
            radius = (wide + (both - wide) * drawn + (one - both) * gone + bounce(t - closes) * (1 - gone)) * (1 - shut)
            away = np.hypot(x - last[0] * gone, y - last[1] * gone)
            sink.write(((away >= radius) * np.uint8(255)).astype(np.uint8).tobytes())
