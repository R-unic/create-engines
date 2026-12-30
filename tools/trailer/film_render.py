"""Draws the mod's block models as lit, smooth-edged 3D pictures for the film's title card (film_title.py). A scene is a list of
parts, each a model with the matrix that places it, so parts can stand in one another, turn and be put together, and what is in
front hides what is behind. tools/preview_models.py reads the models and their textures; units are a block's pixels (16 to a
block), y is up, and the camera looks along -z.
"""
import sys
from functools import lru_cache
from typing import NamedTuple

import numpy as np
from PIL import Image

from media import ROOT

sys.path.insert(0, str(ROOT / "tools"))
import preview_models  # noqa: E402

preview_models.ROOT = str(ROOT / "src" / "main" / "resources" / "assets" / "create_engines")
preview_models.BLOCK_MODELS = str(ROOT / "src" / "main" / "resources" / "assets" / "create_engines" / "models" / "block")

NORMALS = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}
KEY = np.array((-0.45, 0.72, 0.62)) / np.linalg.norm((-0.45, 0.72, 0.62))  # where the light stands, from the scene
HALF = (KEY + (0, 0, 1)) / np.linalg.norm(KEY + (0, 0, 1))  # for the shine: half way between the light and the eye
AMBIENT, DIFFUSE, SHINE = 0.44, 0.66, 0.22
WARM = np.array((1, 0.93, 0.8), dtype=np.float32)  # the shine's colour
SMOOTH = 2  # samples across a pixel


def move(x=0.0, y=0.0, z=0.0):
    m = np.eye(4)
    m[:3, 3] = (x, y, z)
    return m


def turn(axis, degrees):
    """A turn about the x, y or z axis through the origin."""
    c, s = np.cos(np.radians(degrees)), np.sin(np.radians(degrees))
    m = np.eye(4)
    a, b = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    m[a, a], m[a, b], m[b, a], m[b, b] = c, -s, s, c
    return m


@lru_cache(maxsize=None)
def _sprite(name, create_root):
    if name == "minecraft:block/glass":
        return _glass()
    return np.array(preview_models.texture(name, create_root), dtype=np.float32)


def _glass():
    """A pane with a pale edge and two streaks: the game's own glass is not in Create's jar."""
    pane = np.zeros((16, 16, 4), dtype=np.float32)
    pane[:, :, :3] = (196, 224, 232)
    pane[[0, -1], :, 3] = pane[:, [0, -1], 3] = 90
    for n in range(3, 9):
        pane[n, 11 - n, 3] = 70
        pane[n + 5, 17 - n, 3] = 46
    return pane


@lru_cache(maxsize=None)
def _faces(path):
    """The model's faces as (corners 4x4, normal, texture's name, uv rectangle, quarter turns of the uv)."""
    data = preview_models.load_model(path)
    textures = data.get("textures", {})
    faces = []
    for element in data.get("elements", []):
        place = np.eye(4)
        spec = element.get("rotation")
        if spec:
            place = move(*spec["origin"]) @ turn(spec["axis"], spec["angle"]) @ move(*(-v for v in spec["origin"]))
        if element.get("turn"):
            place = move(8, 0, 8) @ turn("y", element["turn"]) @ move(-8, 0, -8) @ place
        for face, look in element["faces"].items():
            corners, uv = preview_models.quad(face, element["from"], element["to"])
            name = look["texture"]
            while name.startswith("#"):
                name = textures.get(name[1:], "missing")
            points = place @ np.array([(*c, 1.0) for c in corners]).T
            faces.append((points, place[:3, :3] @ NORMALS[face], name, look.get("uv") or uv, look.get("rotation", 0) // 90))
    return faces


def _faces_of(model):
    """A model's faces: `model` is a path to one of the mod's, or a list of faces made elsewhere (film_cat.py)."""
    return _faces(model) if isinstance(model, str) else model


class Flame(NamedTuple):
    """A burning charge: a block of fire that is seen itself and lights the faces turned to it."""
    low: tuple  # its corners
    high: tuple
    strength: float  # 0 to 1


FIRE = np.array((255, 128, 30), dtype=np.float32)
FIRE_REACH = 5.0  # units from its middle at which its light has fallen by half


@lru_cache(maxsize=None)
def _fire(strength):
    """The fire's own pixels: orange with darker and yellower patches, never white."""
    patches = np.random.default_rng(3).uniform(0, 1, (16, 16, 1))
    fire = np.zeros((16, 16, 4), dtype=np.float32)
    fire[:, :, :3] = np.array((236, 84, 14)) * (1 - patches) + np.array((255, 176, 58)) * patches
    fire[:, :, 3] = 235 * strength
    return fire


def _covered(parts, view, size, scale, middle):
    """The box of the picture the parts fall in, a little wider: only that much of it need be drawn."""
    points = np.concatenate([(view @ matrix @ face[0])[:2] for model, matrix in parts for face in _faces_of(model)], axis=1)
    x, y = middle[0] + points[0] * scale, middle[1] - points[1] * scale
    return (max(0, int(x.min()) - 2), max(0, int(y.min()) - 2), min(size[0], int(x.max()) + 3), min(size[1], int(y.max()) + 3))


def draw(parts, view, size, scale, middle, create_root, flame=None):
    """Draws `parts`, a list of (model or its faces, matrix), through the matrix `view` as an RGBA picture of `size`. `scale` is screen
    pixels to a unit and `middle` where the scene's origin falls."""
    whole = Image.new("RGBA", size, (0, 0, 0, 0))
    left, top, right, bottom = _covered(parts, view, size, scale, middle)
    if left < right and top < bottom:
        whole.paste(_drawn(parts, view, (right - left, bottom - top), scale, (middle[0] - left, middle[1] - top), create_root,
                           flame), (left, top))
    return whole


def _drawn(parts, view, size, scale, middle, create_root, flame):
    width, height = size[0] * SMOOTH, size[1] * SMOOTH
    k = scale * SMOOTH
    colour = np.zeros((height, width, 3), dtype=np.float32)
    depth = np.full((height, width), -1e6, dtype=np.float32)
    lamp = (view @ (*((np.add(flame.low, flame.high)) / 2), 1.0))[:3] if flame else None
    panes = []

    def shown(points):
        return middle[0] * SMOOTH + points[0] * k, middle[1] * SMOOTH - points[1] * k, points[2]

    for model, matrix in parts:
        whole = view @ matrix
        for points, normal, name, uv, quarter in _faces_of(model):
            n = whole[:3, :3] @ normal
            if n[2] <= 1e-4:
                continue
            n = n / np.linalg.norm(n)
            p = whole @ points
            x, y, z = shown(p)
            light = AMBIENT + DIFFUSE * max(0.0, float(n @ KEY))
            shine = SHINE * max(0.0, float(n @ HALF)) ** 24
            # From the middle of the face: they are all small beside how far the fire's light reaches
            fire = 0.0
            if flame:
                to = lamp - p[:3].mean(axis=1)
                away = np.linalg.norm(to)
                fire = 2.6 * flame.strength * max(0.0, 0.3 + 0.7 * float(n @ to) / away) / (1 + (away / FIRE_REACH) ** 2)
            quad = (x, y, z, _sprite(name, create_root), uv, quarter, light, shine, fire)
            if name.endswith("block/glass"):
                panes.append(quad)
            else:
                _fill(colour, depth, quad)
    _shade_corners(colour, depth, k)
    if flame:
        for face in ("up", "south", "east", "west"):
            corners, uv = preview_models.quad(face, flame.low, flame.high)
            if (view[:3, :3] @ NORMALS[face])[2] > 0:
                x, y, z = shown(view @ np.array([(*c, 1.0) for c in corners]).T)
                _fill(colour, depth, (x, y, z, _fire(flame.strength), uv, 0, 1.0, 0.0, 0.0), glass=True)
    for quad in panes:
        _fill(colour, depth, quad, glass=True)
    alpha = (depth > -1e5).astype(np.float32)
    # Averaged down with the edges' colour weighted by how much of a pixel they cover, so no black creeps in
    cells = (size[1], SMOOTH, size[0], SMOOTH)
    cover = alpha.reshape(cells).mean(axis=(1, 3))
    summed = (colour * alpha[:, :, None]).reshape(*cells, 3).mean(axis=(1, 3))
    out = np.zeros((size[1], size[0], 4), dtype=np.float32)
    out[:, :, :3] = summed / np.maximum(cover, 1e-4)[:, :, None]
    out[:, :, 3] = cover * 255
    return Image.fromarray(np.clip(out + 0.5, 0, 255).astype(np.uint8), "RGBA")


def _fill(colour, depth, quad, glass=False):
    x, y, z, sprite, uv, quarter, light, shine, fire = quad
    height, width = depth.shape
    # Plain floats, so the sums below stay in single precision
    ax, ay, bx, by = (float(v) for v in (x[1] - x[0], y[1] - y[0], x[3] - x[0], y[3] - y[0]))
    det = ax * by - ay * bx
    if abs(det) < 1e-6:
        return
    x0, x1 = max(0, int(x.min())), min(width, int(x.max()) + 2)
    y0, y1 = max(0, int(y.min())), min(height, int(y.max()) + 2)
    if x0 >= x1 or y0 >= y1:
        return
    dx = (np.arange(x0, x1, dtype=np.float32) + 0.5 - float(x[0]))[None, :]
    dy = (np.arange(y0, y1, dtype=np.float32) + 0.5 - float(y[0]))[:, None]
    s, q = (dx * by - dy * bx) / det, (dy * ax - dx * ay) / det
    far = float(z[0]) + float(z[1] - z[0]) * s + float(z[3] - z[0]) * q
    near = depth[y0:y1, x0:x1]
    seen = (s >= 0) & (s <= 1) & (q >= 0) & (q <= 1) & (far > near)
    if not seen.any():
        return
    s, q, far = s[seen], q[seen], far[seen]
    us, vs = ((s, q), (q, 1 - s), (1 - s, 1 - q), (1 - q, s))[quarter]
    sh, sw = sprite.shape[:2]
    tx = np.clip((uv[0] + (uv[2] - uv[0]) * us) * sw / 16, 0, sw - 1).astype(int)
    ty = np.clip((uv[1] + (uv[3] - uv[1]) * vs) * sh / 16, 0, sh - 1).astype(int)
    texel = sprite[ty, tx]
    rows, columns = np.nonzero(seen)
    rows, columns = rows + y0, columns + x0
    if glass:
        # Only over what is behind it: a pane before nothing would darken the footage
        a = np.where(depth[rows, columns] > -1e5, texel[:, 3] / 255, 0)[:, None]
        colour[rows, columns] = colour[rows, columns] * (1 - a) + texel[:, :3] * light * a
        depth[rows, columns] = np.maximum(depth[rows, columns], np.where(a[:, 0] > 0, far, -1e6))
        return
    solid = texel[:, 3] >= 128
    rows, columns = rows[solid], columns[solid]
    colour[rows, columns] = np.minimum(255, texel[solid, :3] * (light + fire * FIRE / 255) + 255 * shine * WARM)
    depth[rows, columns] = far[solid]


def _shade_corners(colour, depth, k):
    """Darkens what lies behind something close beside it, as a corner is darker than an open face."""
    from scipy import ndimage
    there = depth > -1e5
    if not there.any():
        return
    flat = np.where(there, depth, 0).astype(np.float32)
    for reach, strength in ((1.2, 0.30), (3.5, 0.26)):
        wide = int(reach * k) | 1
        weight = ndimage.uniform_filter(there.astype(np.float32), wide)
        around = ndimage.uniform_filter(flat, wide) / np.maximum(weight, 1e-3)
        hidden = np.clip((around - flat) / (reach * 1.6), 0, 1)
        colour *= np.where(there, 1 - strength * hidden, 1)[:, :, None]
