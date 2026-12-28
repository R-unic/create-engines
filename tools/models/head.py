"""Cylinder head, injector, plug and valve."""

from models.core import BRASS, COIL_CAN, COPPER_CASING, CUT_COPPER, IRON, IRON_BLOCK, QUARTZ, box, write


# --- head, injector, plug, valve -----------------------------------------------------------------------------------

def side_panels():
    """The iron panels inside the casing's copper frame: one element shows north and south, the other east and west, each
    a tenth of a pixel proud of the casing so the two never fight for depth. The hand-made art is 16 by 12 on a face 12 by
    10, as the author picked it."""
    panels = []
    for a, b, shown in (((2, 2, -0.1), (14, 12, 16.1), ("north", "south")),
                        ((-0.1, 2, 2), (16.1, 12, 14), ("east", "west"))):
        panel = box(a, b, "panel", uv={face: [0, 4, 16, 16] for face in shown})
        panel["faces"] = {face: panel["faces"][face] for face in shown}
        panels.append(panel)
    return panels


def head_body(panels):
    """The shape both heads share, round the given side panels; each head gives it its own metals."""
    return [box((0, 0, 0), (16, 14, 16), "side", up="top")] + panels + [
        # a lip of the casing's metal round an iron deck, and two rocker covers a pixel proud of it
        box((1, 14, 1), (15, 15, 15), "top", up="deck"),
        box((2, 15, 2), (14, 16, 7), "cover"),
        box((2, 15, 9), (14, 16, 14), "cover"),
    ]


HEAD_TEXTURES = {"side": COPPER_CASING, "top": CUT_COPPER, "panel": "create_engines:block/cylinder_head_panel",
                 "deck": IRON, "cover": "create_engines:block/cylinder_head_cover", "injector": BRASS,
                 "ceramic": QUARTZ, "terminal": IRON, "particle": COPPER_CASING}


def injector_elements():
    return [box((11, 16, 2), (14, 17.5, 5), "injector")]


def plug_elements():
    return [
        box((2.5, 16, 10.5), (5.5, 19, 13.5), "ceramic"),
        box((3.5, 19, 11.5), (4.5, 20.5, 12.5), "terminal"),
        box((2, 16, 10), (6, 17, 14), "terminal"),
    ]


# The three-pixel patches of the coil can's texture: its side, with the blue winding across the middle, and its plain ends
CAN_SIDE, CAN_END = [0, 0, 3, 3], [0, 3, 3, 6]
CAN_UV = {"north": CAN_SIDE, "south": CAN_SIDE, "east": CAN_SIDE, "west": CAN_SIDE, "up": CAN_END, "down": CAN_END}


def plasma_elements():
    """A plasma injection system where a spark plug would be: an iron flange, a brass coil body with its blue winding painted
    on, a ceramic insulator and two iron electrodes over the top. Chunkier and taller than the plug it replaces."""
    return [
        box((2, 16, 10), (6, 17, 14), "terminal"),
        plasma_body((2.5, 17, 10.5), (5.5, 20, 13.5)),
        box((3, 20, 11), (5, 21.5, 13), "ceramic"),
        box((2.75, 21.5, 11.75), (3.5, 23, 12.25), "terminal"),
        box((4.5, 21.5, 11.75), (5.25, 23, 12.25), "terminal"),
    ]


# The coil body's three-pixel patches, as the coil can's: its side with the blue winding across the middle, and its plain ends
PLASMA_UV = {"north": CAN_SIDE, "south": CAN_SIDE, "east": CAN_SIDE, "west": CAN_SIDE, "up": CAN_END, "down": CAN_END}
PLASMA_TEXTURES = {"body": "create_engines:block/plasma_coil"}


def plasma_body(a, b):
    """The coil body of a plasma system standing on the head or in an item: one box, its winding painted on."""
    return box(a, b, "body", uv=PLASMA_UV)


def can(a, b):
    """A wound coil can: one box, its winding band painted on."""
    return box(a, b, "assist", uv=CAN_UV)


def assist_elements(y, x0, x1, z0, z1):
    """An electric injector assist: a driver can that sits on the injector's body. Sunk 0.1 into what is under it so no face
    lies in the same plane as one below."""
    return [can((x0, y, z0), (x1, y + 2.1, z1))]


def coil_elements(x0, x1, z0, z1, y):
    """A high-energy ignition coil that sits on a spark plug's ceramic (its top at y): a can and the lead out of its top.
    The can is sunk 0.1 into the ceramic and stands 0.2 proud of it on every side, so no face lies in the same plane as one
    under it."""
    cx, cz = (x0 + x1) / 2, (z0 + z1) / 2
    return [
        can((x0 - 0.2, y - 0.1, z0 - 0.2), (x1 + 0.2, y + 2.9, z1 + 0.2)),
        box((cx - 0.75, y + 2.8, cz - 0.75), (cx + 0.75, y + 3.9, cz + 0.75), "terminal"),
    ]


def head():
    base = head_body(side_panels())
    write("cylinder_head/block", HEAD_TEXTURES, base)
    write("cylinder_head/block_injector", HEAD_TEXTURES, base + injector_elements())
    write("cylinder_head/block_plug", HEAD_TEXTURES, base + plug_elements())
    write("cylinder_head/block_injector_plug", HEAD_TEXTURES, base + injector_elements() + plug_elements())
    assist = assist_elements(17.4, 10.6, 14.4, 1.6, 5.4)
    textures = dict(HEAD_TEXTURES, assist=COIL_CAN)
    write("cylinder_head/block_injector_assist", textures, base + injector_elements() + assist)
    write("cylinder_head/block_injector_assist_plug", textures,
          base + injector_elements() + assist + plug_elements())
    # A coil stands on the plug's ceramic and swallows its terminal, so that box is left out under it
    plug = plug_elements()
    coil = coil_elements(2.5, 5.5, 10.5, 13.5, 19)
    coiled = dict(HEAD_TEXTURES, assist=COIL_CAN)
    write("cylinder_head/block_plug_coil", coiled, base + [plug[0], plug[2]] + coil)
    write("cylinder_head/block_injector_plug_coil", coiled, base + injector_elements() + [plug[0], plug[2]] + coil)
    write("cylinder_head/block_injector_assist_plug_coil", coiled,
          base + injector_elements() + assist + [plug[0], plug[2]] + coil)
    plasma = dict(HEAD_TEXTURES, **PLASMA_TEXTURES)
    write("cylinder_head/block_plasma", plasma, base + plasma_elements())
    write("cylinder_head/block_injector_plasma", plasma, base + injector_elements() + plasma_elements())
    write("cylinder_head/block_injector_assist_plasma", dict(plasma, assist=COIL_CAN),
          base + injector_elements() + assist + plasma_elements())
    write("cylinder_head/plasma_item",
          dict(PLASMA_TEXTURES, ceramic=QUARTZ, terminal=IRON, particle=BRASS),
          [box((5, 0, 5), (11, 2, 11), "terminal"), plasma_body((5.5, 2, 5.5), (10.5, 7, 10.5)),
           box((6.5, 7, 6.5), (9.5, 10, 9.5), "ceramic"),
           box((6, 10, 7.5), (7.25, 12.5, 8.5), "terminal"), box((8.75, 10, 7.5), (10, 12.5, 8.5), "terminal"),
           box((7.5, -3, 7.5), (8.5, 0, 8.5), "terminal")])
    write("cylinder_head/coil_item",
          {"assist": COIL_CAN, "terminal": IRON, "ceramic": QUARTZ, "particle": COIL_CAN},
          [box((5.5, 0, 5.5), (10.5, 3, 10.5), "ceramic"), can((5.4, 2.9, 5.4), (10.6, 8.9, 10.6)),
           box((7, 8.8, 7), (9, 10.8, 9), "terminal")])
    write("cylinder_head/assist_item",
          {"assist": COIL_CAN, "nozzle": IRON_BLOCK, "particle": COIL_CAN},
          [can((5.5, 0, 5.5), (10.5, 5, 10.5)), box((7, -3, 7), (9, 0, 9), "nozzle")])

    write("cylinder_head/injector_item",
          {"body": BRASS, "cap": CUT_COPPER, "nozzle": IRON_BLOCK, "particle": BRASS},
          [box((6, 0, 6), (10, 9, 10), "body"), box((5, 9, 5), (11, 12, 11), "cap"),
           box((7, -3, 7), (9, 0, 9), "nozzle")])
    write("cylinder_head/plug_item",
          {"ceramic": QUARTZ, "terminal": IRON, "particle": QUARTZ},
          [box((6, 0, 6), (10, 7, 10), "ceramic"), box((7, 7, 7), (9, 10, 9), "terminal"),
           box((5, 0, 5), (11, 2, 11), "terminal"), box((7.5, -3, 7.5), (8.5, 0, 8.5), "terminal")])


def valve():
    write("cylinder_head/valve", {"stem": IRON_BLOCK, "cap": BRASS, "particle": IRON_BLOCK},
          [box((7.25, -2, 7.25), (8.75, 1.5, 8.75), "stem"), box((6.5, 1.5, 6.5), (9.5, 2.25, 9.5), "cap")])
