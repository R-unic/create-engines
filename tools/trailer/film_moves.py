"""How the film cut gets from one shot to the next (film_cut.py), for the pieces whose line in film/cut.txt has an `in=`. The rest
are plain cuts.

A move takes a few frames of the piece before it and a few of its own and puts moving ones in their place, so the cut stays on
the beat and the film as long as it was. Both shots go on running under it: nothing is frozen.
"""
from concurrent.futures import ThreadPoolExecutor
from functools import lru_cache
from typing import NamedTuple

import numpy as np
from PIL import Image
from scipy import ndimage

import film_parts
from film_engine import WORKERS
from film_look import SIZE
from film_render import draw, move, turn


class Move(NamedTuple):
    before: int  # frames it takes from the end of the piece before
    after: int  # and from the start of its own


# whip      the camera is flung to the next place, to the right (whip_left: to the left)
# wheel     one of the mod's flywheels rolls through, with the next shot behind it
# punch     a plain cut that lands hard: the shot starts a little close, shakes and settles
# open      the Benchtop Designer's window comes up out of its block (film_screen.py), and shut goes back into it
MOVES = dict(whip=Move(9, 9), whip_left=Move(9, 9), wheel=Move(21, 21), punch=Move(0, 30), open=Move(0, 42), shut=Move(0, 33))
WHEEL_SCALE = 88  # pixels to a unit of the flywheel, 16 units across: its flats still reach past the screen's top and bottom


def smoother(u):
    u = min(1.0, max(0.0, u))
    return u * u * u * (u * (6 * u - 15) + 10)


def whip(old, new, left=False):
    count, width = len(old), SIZE[0]
    for i in range(count):
        at, then = smoother(i / count), smoother((i + 1) / count)
        first, second = (new[i], old[i]) if left else (old[i], new[i])
        # As wide as the camera swings while the shutter is open, so the middle of it is one streak
        streak = max(1, int((then - at) * width * 0.9))
        where = int((1 - at if left else at) * width)
        pad = streak // 2 + 1
        both = np.concatenate([first, second], axis=1)
        columns = np.clip(np.arange(where - pad, where + width + pad), 0, 2 * width - 1)
        some = both[:, columns].astype(np.float32)
        if streak > 1:
            some = ndimage.uniform_filter1d(some, streak, axis=1)
        yield some[:, pad:pad + width].astype(np.uint8)


@lru_cache(maxsize=None)
def _disc(textures):
    """The flywheel seen straight on, so that one picture of it can be turned."""
    side = round(16 * WHEEL_SCALE * 1.16)
    # The model's shaft stands up, as film_engine.py turns it too
    drawn = draw([("cast_flywheel/disc", turn("x", -90) @ move(-8, -8, -8))], np.eye(4), (side, side), WHEEL_SCALE,
                 (side / 2, side / 2), textures)
    return film_parts.sticker(drawn, 9)


def wheel(old, new, textures):
    """The seam between the two shots is always behind the wheel's middle."""
    count, samples = len(old), 7
    radius = 8 * WHEEL_SCALE
    out = SIZE[0] / 2 + radius * 1.16
    disc = _disc(textures)

    def drawn(i):
        summed = np.zeros((SIZE[1], SIZE[0], 3), dtype=np.float32)
        for n in range(samples):
            # It slows a little as it passes the middle, so it is seen for what it is
            u = 2 * (i + 0.5 + 0.5 * n / samples) / count - 1
            x = out * (0.72 * u + 0.28 * u ** 3)
            seam = int(np.clip(SIZE[0] / 2 + x, 0, SIZE[0]))
            picture = Image.fromarray(np.concatenate([new[i][:, :seam], old[i][:, seam:]], axis=1))
            turned = disc.rotate(-np.degrees(x / radius), Image.BILINEAR)
            picture.paste(turned, (round(SIZE[0] / 2 + x - disc.width / 2), round(SIZE[1] / 2 - disc.height / 2)), turned)
            summed += np.asarray(picture, dtype=np.float32)
        return (summed / samples + 0.5).astype(np.uint8)

    with ThreadPoolExecutor(WORKERS) as threads:
        yield from threads.map(drawn, range(count))


def punch(new):
    for i, frame in enumerate(new):
        t = i / 60
        scale = 1.012 * (1 + 0.075 * np.exp(-t * 9))
        dx, dy = (7 * np.exp(-t * 10) * np.sin(t * a + b) for a, b in ((71, 0.4), (59, 1.7)))
        # Handed over to the plain shot by its last frame
        k = 1 - smoother((i + 1) / len(new) * 1.6 - 0.6)
        scale = 1 + (scale - 1) * k
        w, h = SIZE[0] / scale, SIZE[1] / scale
        x = np.clip((SIZE[0] - w) / 2 + dx * k, 0, SIZE[0] - w)
        y = np.clip((SIZE[1] - h) / 2 + dy * k, 0, SIZE[1] - h)
        yield np.asarray(Image.fromarray(frame).resize(SIZE, Image.BICUBIC, box=(x, y, x + w, y + h)))
