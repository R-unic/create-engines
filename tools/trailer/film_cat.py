"""The film's cat (film_title.py): the game's own cat model, sitting, in the coat it wears on the set. It is drawn by
film_render.py like the mod's parts are. Sizes and poses are the game's (OcelotModel, sitting), in units of a sixteenth of a block.
"""
import glob
import json
import os
import subprocess
import sys
from functools import lru_cache
from typing import NamedTuple

import numpy as np

from film_parts import sticker
from film_render import draw, move, turn
from media import RATE, ffmpeg_command

COAT = "minecraft:entity/cat/red"
SHEET = (64, 32)  # the texture the boxes' corners are given in
SIZE, FEET = (290, 230), (165, 195)  # the picture, and where in it the ground under the cat's middle is
SCALE = 8.5  # pixels to a unit
# The game's models have y down and look along -z: this stands them on y = 0, looking at the camera
STAND = move(0, 24, 0) @ np.diag((1.0, -1.0, -1.0, 1.0))


class Look(NamedTuple):
    yaw: float  # degrees the head is turned to the right of the picture
    pitch: float  # and up
    tail: float  # and the tail's tip swung aside


@lru_cache(maxsize=None)
def box(u, v, x, y, z, w, h, d):
    """A box of the game's models, w by h by d from (x, y, z), its texture unfolded from (u, v): faces as film_render.py's."""
    x2, y2, z2 = x + w, y + h, z + d
    sides = (
        ((x, y, z), (x2, y, z), (x2, y2, z), (x, y2, z), (0, 0, -1), (u + d, v + d, w, h)),
        ((x2, y, z2), (x, y, z2), (x, y2, z2), (x2, y2, z2), (0, 0, 1), (u + 2 * d + w, v + d, w, h)),
        ((x, y, z2), (x, y, z), (x, y2, z), (x, y2, z2), (-1, 0, 0), (u, v + d, d, h)),
        ((x2, y, z), (x2, y, z2), (x2, y2, z2), (x2, y2, z), (1, 0, 0), (u + d + w, v + d, d, h)),
        ((x, y, z2), (x2, y, z2), (x2, y, z), (x, y, z), (0, -1, 0), (u + d, v, w, d)),
        ((x, y2, z), (x2, y2, z), (x2, y2, z2), (x, y2, z2), (0, 1, 0), (u + d + w, v, w, d)))
    faces = []
    for *corners, normal, (left, top, wide, high) in sides:
        k, m = 16 / SHEET[0], 16 / SHEET[1]
        faces.append((np.array([(*c, 1.0) for c in corners]).T, np.array(normal, dtype=float), COAT,
                      (left * k, top * m, (left + wide) * k, (top + high) * m), 0))
    return faces


def parts(look):
    def at(x, y, z, turned=0.0):
        return STAND @ move(x, y, z) @ turn("x", np.degrees(turned))

    head = STAND @ move(0, 11.7, -8) @ turn("y", -look.yaw) @ turn("x", -look.pitch)
    tail = at(0, 23, 6, 1.7278761) @ turn("z", 0.4 * look.tail)
    tip = at(0, 22, 13.2, 2.670354) @ turn("z", look.tail)
    found = [(box(0, 0, -2.5, -2, -3, 5, 4, 5), head), (box(0, 24, -1.5, -0.001, -4, 3, 2, 2), head),
             (box(0, 10, -2, -3, 0, 1, 1, 2), head), (box(6, 10, 1, -3, 0, 1, 1, 2), head),
             (box(20, 0, -2, 3, -8, 4, 16, 6), at(0, 8, -5, np.pi / 4)),
             (box(0, 15, -0.5, 0, 0, 1, 8, 1), tail), (box(4, 15, -0.5, 0, 0, 1, 8, 1), tip)]
    for side in (-1, 1):
        found.append((box(40, 0, -1, 0, 0, 2, 10, 2), at(1.2 * side, 16.1, -7, -0.15707964)))
        found.append((box(8, 13, -1, 0, 1, 2, 6, 2), at(1.1 * side, 21, 1, -np.pi / 2)))
    return found


def picture(look, textures, yaw=38):
    """The cat, turned `yaw` degrees to the right of the picture, with the title card's dark line round it."""
    view = turn("x", 12) @ turn("y", yaw) @ move(0, 0, -3)
    return sticker(draw(parts(look), view, SIZE, SCALE, FEET, textures), 4, pad=False)


def sounds(ffmpeg, at):
    """The cat's one word, `at` seconds in: the game's own recording, from the assets the Gradle build downloaded."""
    root = os.path.join(os.path.expanduser("~"), ".gradle", "caches", "neoformruntime", "assets")
    for index in sorted(glob.glob(os.path.join(root, "indexes", "*.json")), key=os.path.getmtime, reverse=True):
        with open(index, encoding="utf-8") as handle:
            entry = json.load(handle)["objects"].get("minecraft/sounds/mob/cat/meow1.ogg")
        path = entry and os.path.join(root, "objects", entry["hash"][:2], entry["hash"])
        if path and os.path.isfile(path):
            heard = subprocess.run(ffmpeg_command(ffmpeg, "-i", path, "-ar", str(RATE), "-ac", "2", "-f", "f32le", "-"),
                                   stdout=subprocess.PIPE, check=True).stdout
            sound = np.frombuffer(heard, dtype="<f4").reshape(-1, 2).astype(np.float64)
            return [(at, sound / max(1e-9, float(np.abs(sound).max())), 0.4)]
    sys.exit("the game's sounds are not in the Gradle cache: run the game from Gradle once, then cut again")
