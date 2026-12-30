"""A packed engine's fittings (PackFittings, PackFittingRenderer): for a pipe, a shaft and a mounted block each, the
flange on the casing's face, the run in to the engine, the joint where the run turns and the collar where it goes in.

Every model points up: the renderer turns and stretches it. A flange and a run stand on y = 0, a joint is about the
block's middle, and a collar lies just under the middle, which is where the run ends. PackFittings.Kind holds the same
widths for the outline."""

from models.core import FACES, box, write

SIDES = ("north", "south", "east", "west")

# Patches of Create's pipe sheets: the straight barrel (striped along its length, so stretching it does not show), a
# plain face of the connected sheet for elbows, a plated face, the open end of a rim and the edge of one
BARREL = [0.5, 0, 3.5, 8]
SMOOTH = [0, 0, 4, 4]
PLATE = [1, 11, 6, 16]
MOUTH = [11, 11, 16, 16]
EDGE = [9, 11, 10.5, 16]


def patched(a, b, tex, side, end=None):
    """A box showing one patch on its sides and another (or the same) on its caps."""
    return box(a, b, tex, uv={face: (side if face in SIDES else end or side) for face in FACES})


def slab(width, low, high, tex, side, end=None):
    """A square box, width wide about the middle, from low to high."""
    a = (8 - width / 2, low, 8 - width / 2)
    b = (8 + width / 2, high, 8 + width / 2)
    return patched(a, b, tex, side, end)


def rim(width, low, high):
    """A slab of a pipe's rim: its edge round it, its open end on the caps, a quarter turn so the edge lies along."""
    element = slab(width, low, high, "pipe", EDGE, MOUTH)
    for face in SIDES:
        element["faces"][face]["rotation"] = 90
    return element


def put(name, textures, elements):
    write("pack_fitting/" + name, dict(textures, particle=textures.get("particle", next(iter(textures.values())))),
          elements)


def pack_fittings():
    pipe = {"pipe": "create:block/pipes"}
    put("pipe_flange", pipe, [rim(9, 0, 1), slab(7.5, 1, 2, "pipe", PLATE)])
    put("pipe", pipe, [slab(6, 0, 16, "pipe", BARREL, PLATE)])
    elbow = {"pipe": "create:block/pipes_connected"}
    put("pipe_joint", elbow, [slab(7, 4.5, 11.5, "pipe", SMOOTH)])
    put("pipe_end", elbow, [slab(7, 6, 8, "pipe", SMOOTH)])

    shaft = {"casing": "create:block/andesite_casing", "steel": "create_engines:block/steel"}
    whole = [0, 0, 16, 16]
    put("shaft_flange", shaft, [slab(8, 0, 1.5, "casing", [0, 0, 16, 3], whole),
                                slab(6, 1.5, 2, "steel", [5, 5, 11, 5.5], [5, 5, 11, 11])])
    put("shaft", {"axis": "create:block/axis", "end": "create:block/axis_top"},
        [box((6, 0, 6), (10, 16, 10), "axis", uv={f: [6, 0, 10, 16] if f in SIDES else [6, 6, 10, 10] for f in FACES},
             up="end", down="end")])
    put("shaft_joint", shaft, [slab(6, 5, 11, "casing", whole)])
    put("shaft_end", shaft, [slab(6, 6, 8, "steel", [5, 5, 11, 7], [5, 5, 11, 11])])

    link = {"iron": "create_engines:block/cast_iron", "brass": "create_engines:block/brass"}
    put("link_flange", link, [slab(7, 0, 1, "iron", [4, 0, 11, 1], [4, 4, 11, 11]),
                              slab(5, 1, 2, "brass", [5, 5, 10, 6], [5, 5, 10, 10])])
    put("link", link, [slab(3, 0, 16, "iron", [6, 0, 9, 16], [6, 6, 9, 9])])
    put("link_joint", link, [slab(4, 6, 10, "iron", [6, 6, 10, 10])])
    put("link_end", link, [slab(4.5, 6, 8, "brass", [5, 5, 10, 7], [5, 5, 10, 10])])
