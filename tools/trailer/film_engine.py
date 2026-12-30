"""The two cylinders at the ends of the title card's plate (film_title.py): the mod's own crank throw, rod, piston, cylinder,
head and flywheel, moved by the same slider-crank sums as in the game (EnginePoses, CrankGeometry), put together part by part
and then running. Each frame's picture of them is made beforehand, over a few processes.
"""
from concurrent.futures import ProcessPoolExecutor
from functools import partial
from typing import NamedTuple

import numpy as np
from PIL import Image

import film_parts
from film_render import Flame, draw, move, turn

SIZE = (400, 690)  # a cylinder's picture
SHAFT = (200, 548)  # where in it the crankshaft's middle is
SCALE = 12  # screen pixels to a unit, 16 units to a block
YAW, PITCH = 28, 16  # how far each is turned towards the title, and looked down on
WHEEL_OUT = 15  # units the flywheel stands in front of the throw
WHEEL_RADIUS = 8 * SCALE
CRANK_RADIUS, ROD_LENGTH = 4, 14
CROWN, DECK = 6, 24  # the piston's top above its pin, and the head's underside above the shaft
FROM = 62  # units above its place a part starts to fall
SAMPLES = 3  # moments a frame's picture is the mean of, so what turns fast is blurred
WORKERS = 6
# The parts that come down, in turn, and what each is made of
FALLING = ("piston", "cylinder", "head")


class Pose(NamedTuple):
    crank: float  # degrees past top dead centre
    lift: tuple  # units each of FALLING is above its place, None before it is seen
    fire: float  # how brightly the charge burns, 0 to 1


def scene(pose, wheel):
    """The parts at `pose` and the burning charge, if there is one: the flywheel alone, or everything but it, since the plate runs between them."""
    centre = move(-8, -8, -8)
    shaft = turn("z", -pose.crank) @ turn("x", -90) @ centre  # the models' shafts stand up, and their throw is towards +z
    if wheel:
        return [("cast_flywheel/disc", move(0, 0, WHEEL_OUT) @ shaft)], None
    across, up = CRANK_RADIUS * np.sin(np.radians(pose.crank)), CRANK_RADIUS * np.cos(np.radians(pose.crank))
    wrist = up + np.sqrt(ROD_LENGTH ** 2 - across ** 2)
    lean = np.degrees(np.arctan2(across, wrist - up))
    parts = [("crank_throw/block", shaft)]
    piston, cylinder, head = pose.lift
    if piston is not None:
        parts.append(("cylinder/rod", move(across, up + piston, 0) @ turn("z", lean) @ move(-8, 0, -8)))
        for model in ("cylinder/piston", "cylinder/rings_2"):
            parts.append((model, move(-8, wrist + piston, -8)))
    if cylinder is not None:
        parts.append(("cylinder/block", move(-8, 8 + cylinder, -8)))
    if head is not None:
        parts.append(("cylinder_head/block_plug", move(-8, 24 + head, -8)))
    crown = wrist + CROWN
    flame = Flame((-5, crown, -5), (5, DECK, 5), pose.fire) if pose.fire and DECK - crown > 0.1 else None
    return parts, flame


def _picture(textures, job):
    """The mean of a job's moments, `(side, wheel, poses)`, as one picture with its outline."""
    side, wheel, poses = job
    view = turn("x", PITCH) @ turn("y", -side * YAW)
    summed = np.zeros((SIZE[1], SIZE[0], 4), dtype=np.float32)
    seen = {}
    for pose in poses:
        if pose not in seen:
            parts, flame = scene(pose, wheel)
            layer = film_parts.sticker(draw(parts, view, SIZE, SCALE, SHAFT, textures, flame), 4, pad=False)
            pixels = np.array(layer, dtype=np.float32)
            pixels[:, :, :3] *= pixels[:, :, 3:] / 255
            seen[pose] = pixels
        summed += seen[pose]
    summed /= len(poses)
    summed[:, :, :3] /= np.maximum(summed[:, :, 3:] / 255, 1e-3)
    return Image.fromarray(np.clip(summed + 0.5, 0, 255).astype(np.uint8), "RGBA")


def pictures(jobs, textures):
    """The picture for each of `jobs`, by job, each made once."""
    wanted = list(dict.fromkeys(jobs))
    with ProcessPoolExecutor(WORKERS) as pool:
        return dict(zip(wanted, pool.map(partial(_picture, textures), wanted, chunksize=4)))
