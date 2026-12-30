"""The little engine that stands over a chapter's heading in the film cut (film_captions.py): the mod's own crank throws, pistons,
cylinders and heads in a row, turning once to the beat. Each chapter brings it one cylinder more, set down on it as the heading
comes, so the first chapter's single ends up an inline eight.
"""
from concurrent.futures import ProcessPoolExecutor
from functools import partial

import numpy as np

import band
import film_engine
import film_parts
from film_render import Flame, draw, move, turn
from score import BEAT

FPS = 60
SCALE = 2.9  # pixels to a unit, 16 units to a cylinder
YAW, PITCH = 70, 13  # how far the row is turned from end on, and looked down on
ORDERS = {1: (1,), 2: (1, 2), 3: (1, 3, 2), 4: (1, 3, 4, 2), 5: (1, 2, 4, 5, 3), 6: (1, 5, 3, 6, 2, 4), 7: (1, 3, 5, 7, 2, 4, 6),
          8: (1, 6, 2, 5, 8, 3, 7, 4)}
ARRIVES = 0.55  # seconds after the heading the new cylinder is down
STAGGER = 0.09  # between one of its parts and the next
FALL = 0.2
LOOP = round(2 * BEAT * FPS)  # frames in the two turns it repeats after
PAD = 14
LOWER = round(8 * 16 * np.cos(np.radians(YAW)) * np.sin(np.radians(PITCH)) * SCALE)  # how much lower the row's near end is
ROOM = 62  # above the heads, for the new one to come down through
HEIGHT = round(53 * SCALE) + LOWER + ROOM + 2 * PAD


def size(cylinders):
    return round((cylinders * 16 * np.sin(np.radians(YAW)) + 22) * SCALE) + 2 * PAD, HEIGHT


def lifts(t):
    """How far above its place each part of the new cylinder is, `t` seconds after the heading: None before it is seen."""
    found = []
    for n in range(len(film_engine.FALLING)):
        ahead = (ARRIVES - (len(film_engine.FALLING) - 1 - n) * STAGGER - t) / FALL
        found.append(None if ahead > 1 else 20 * max(0.0, ahead) ** 1.4)
    return tuple(found)


def _picture(textures, job):
    cylinders, turned, lift = job
    order = ORDERS[cylinders]
    row, flame = [], None
    for n in range(cylinders):
        # Each fires in its turn, evenly over the two turns of a four-stroke
        at = (turned - 720 * order.index(n + 1) / cylinders) % 720
        burns = float(np.exp(-at / 80))
        new = n == cylinders - 1
        stands = film_engine.Pose(at, lift if new else (0.0, 0.0, 0.0), burns if burns > 0.05 and not (new and lift[2] != 0) else 0.0)
        parts, fire = film_engine.scene(stands, False)
        along = move(0, 0, 16 * n)
        row += [(model, along @ matrix) for model, matrix in parts]
        if fire and (flame is None or fire.strength > flame.strength):
            flame = Flame((fire.low[0], fire.low[1], fire.low[2] + 16 * n), (fire.high[0], fire.high[1], fire.high[2] + 16 * n),
                          fire.strength)
    wide = size(cylinders)
    middle = (PAD + 12 * SCALE, HEIGHT - PAD - LOWER - 11 * SCALE)
    return film_parts.sticker(draw(row, turn("x", PITCH) @ turn("y", YAW), wide, SCALE, middle, textures, flame), 3, pad=False)


def pictures(cylinders, count, textures):
    """The first `count` frames of a chapter's engine, from its heading on."""
    settled = round((ARRIVES + 0.05) * FPS)
    jobs = []
    for number in range(count):
        t = number / FPS
        if number >= settled + LOOP:
            jobs.append(jobs[number - LOOP])
        else:
            jobs.append((cylinders, round(360 * t / BEAT, 2) % 720, lifts(t)))
    wanted = list(dict.fromkeys(jobs))
    with ProcessPoolExecutor(film_engine.WORKERS) as pool:
        made = dict(zip(wanted, pool.map(partial(_picture, textures), wanted, chunksize=4)))
    return [made[job] for job in jobs]


def sounds(lands, chapter):
    """The new cylinder being set down, `lands` seconds into the cut: two light taps on the score's recorded anvil."""
    anvil = band.Shots("percussion", r"Anvil_Hit[123]_(?P<layer>v[23])_rr\d_Mid\.wav")
    found = []
    for n, gain in enumerate((0.05, 0.08)):
        # Another of the recordings each time
        for _ in range(chapter):
            tap = anvil.hit(0.25 + 0.2 * n)
        found.append((lands - (1 - n) * 2 * STAGGER, tap / max(1e-9, float(np.abs(tap).max())), gain))
    return found
