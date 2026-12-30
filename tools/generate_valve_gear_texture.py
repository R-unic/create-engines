"""The valve gear's own texture: a patch painted for each face of the pushrod, rocker and valve models
(tools/models/valvegear.py lays them on), as Create paints its linkages, so no part of them shows the outline of a casing
plate. Run from the repo root with the pure-Python build (C:/Python315/python.exe) so the PNG bytes match the rest:

    C:/Python315/python.exe tools/generate_valve_gear_texture.py
"""
import os
import struct
import zlib

from handmade import may_write

PATH = "src/main/resources/assets/create_engines/textures/block/valve_gear.png"


# The greys of Create's cam linkage, dark to light (a to k), of its shafts (m to s), and its brass (v to z)
COLOURS = {
    "a": "303030", "b": "363638", "c": "3b3b3c", "d": "4a4a4b", "e": "525255", "f": "62615a", "g": "746c61",
    "h": "837c73", "i": "9e9390", "j": "aba4a2", "k": "ccc4c1",
    "m": "5a5d5a", "n": "626662", "o": "696e69", "p": "707570", "q": "797e7b", "r": "828784", "s": "9aa49d",
    "v": "703d2e", "w": "895a3b", "x": "aa733f", "y": "d6ae5b", "z": "f1dc78",
}

# Where each patch sits (left, top) and its rows. The rocker is forged dark iron, lit from above; its tappet, the pushrod
# and the valve's stem are the steel of Create's shafts; the pin and the valve's head are brass
PATCHES = (
    # the rocker's arm from the side: a lit upper row over its shadow
    (0, 0, ("ghhgf",
            "eeddd")),
    # the arm from above, running out from the head
    (0, 2, ("hg",
            "ih",
            "hg",
            "hg",
            "gf")),
    # the heel: its side, its top and its end
    (5, 0, ("hg",
            "fe",
            "dc")),
    (8, 0, ("ihg",
            "hgf")),
    (11, 0, ("hhg",
             "gff",
             "edc")),
    # the brass pin through the heel
    (14, 0, ("zy",
             "xw")),
    # the tappet's post
    (3, 3, ("sq",
            "rp",
            "ro",
            "qn")),
    # the pad that meets the valve stem
    (6, 3, ("ssr",
            "rqp")),
    # the pushrod along its length, one side catching the light; the valve's stem wears its upper end
    (10, 3, ("qn",
             "ro",
             "ro",
             "ro",
             "qo",
             "rn",
             "ro",
             "qo",
             "ro",
             "ro",
             "qn",
             "pm")),
    # the ends of both
    (12, 6, ("rq",
             "qp")),
    # the foot under the pushrod's fork, and the boss of the bell crank
    (12, 3, ("hgf",
             "edc")),
    # the valve's head, face on: a brass disc round its retainer
    (6, 6, ("zyx",
            "ywx",
            "xxw")),
    # and its edge
    (6, 10, ("yxw",)),
)


def pixels():
    rows = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    for left, top, art in PATCHES:
        for y, line in enumerate(art):
            for x, letter in enumerate(line):
                code = COLOURS[letter]
                rows[top + y][left + x] = tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
    # Outside the patches: the arm's own grey, so a mipmap never pulls black or nothing into an edge
    return [[p if p[3] else (0x4a, 0x4a, 0x4b, 255) for p in row] for row in rows]


def write_png(path, rows):
    raw = b"".join(b"\x00" + b"".join(bytes(p) for p in row) for row in rows)

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    if not may_write(path):
        return
    with open(path, "wb") as fh:
        fh.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0)) +
                 chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    print("wrote", path)


write_png(PATH, pixels())
