"""Precision parts, governor, tools and headphones."""

from models.core import (
    BLACK, BLUE, BRASS, BRASS_CASING, COIL_CAN, DARK, GLASS, IRON, IRON_BLOCK, QUARTZ, RED, box, write, write_item)
from models.cylinder import glass_panels
from models.head import PLASMA_TEXTURES, assist_elements, coil_elements, head_body, plasma_body


# --- precision parts and the governor ------------------------------------------------------------------------------

def precision_cylinder():
    """A liner-bored cylinder in brass: the same four posts and rims, with a bright machined sleeve showing between."""
    textures = {"frame": BRASS_CASING, "rim": BRASS, "sleeve": IRON_BLOCK, "glass": GLASS, "particle": BRASS_CASING}
    elements = []
    for x in (0, 13):
        for z in (0, 13):
            elements.append(box((x, 0, z), (x + 3, 16, z + 3), "frame"))
    for y0, y1 in ((0, 2), (14, 16)):
        elements += [box((3, y0, 0), (13, y1, 3), "rim"), box((3, y0, 13), (13, y1, 16), "rim"),
                     box((0, y0, 3), (3, y1, 13), "rim"), box((13, y0, 3), (16, y1, 13), "rim")]
    # Honing rings round the sleeve, just outside the piston's travel
    for y in (5, 8, 11):
        elements.append(box((2.2, y, 2.2), (2.7, y + 0.6, 13.8), "sleeve"))
        elements.append(box((13.3, y, 2.2), (13.8, y + 0.6, 13.8), "sleeve"))
    elements += glass_panels()
    write("precision_cylinder/block", textures, elements, render_type="minecraft:cutout")
    write_item("precision_cylinder/item", "precision_cylinder/block")


PRECISION_HEAD_TEXTURES = {"side": BRASS_CASING, "top": BRASS, "panel": "create_engines:block/cylinder_head_panel",
                           "deck": IRON, "cover": "create_engines:block/precision_cylinder_head_cover", "injector": BRASS,
                           "ceramic": QUARTZ, "terminal": IRON, "bolt": IRON_BLOCK, "particle": BRASS_CASING}


def precision_side_panels():
    """The standard head's iron panels, run up to the lip: above y 12 Create's brass casing is dark wood, which would read
    as a gap. One thin slab to a side, showing only its outer face, so no two boxes share a plane."""
    panels = []
    for face, a, b in (("north", (2, 2, -0.1), (14, 14, 0)), ("south", (2, 2, 16), (14, 14, 16.1)),
                       ("east", (16, 2, 2), (16.1, 14, 14)), ("west", (-0.1, 2, 2), (0, 14, 14))):
        panel = box(a, b, "panel", uv={face: [0, 4, 16, 16]})
        panel["faces"] = {face: panel["faces"][face]}
        panels.append(panel)
    return panels


def precision_head_base():
    """The standard head's body in brass, with each rocker cover held down by three bolts."""
    elements = head_body(precision_side_panels())
    for x in (3.5, 8, 12.5):
        for z in (4.5, 11.5):
            elements.append(box((x - 0.5, 16, z - 0.5), (x + 0.5, 16.6, z + 0.5), "bolt"))
    return elements


def precision_injector_elements():
    """Sunk 0.2 into the rocker cover, clear of its edges and round the bolt it swallows, so no face lies in the same plane
    as a cover or bolt face."""
    return [box((10.75, 15.8, 2.25), (13.25, 17.1, 5.25), "injector"),
            box((11.25, 17.1, 2.75), (12.75, 17.7, 4.75), "terminal")]


def precision_plug_elements():
    """Same rule as the injector: a collar sunk into the cover with the bolt inside it, ceramic standing on that."""
    return [
        box((2.75, 15.8, 10.75), (5.75, 16.8, 13.75), "terminal"),
        box((3.25, 16.5, 11.25), (5.25, 19, 13.25), "ceramic"),
        box((3.75, 19, 11.75), (4.75, 20.5, 12.75), "terminal"),
    ]


def precision_head():
    base = precision_head_base()
    textures = PRECISION_HEAD_TEXTURES
    injector, plug = precision_injector_elements(), precision_plug_elements()
    write("precision_cylinder_head/block", textures, base)
    write("precision_cylinder_head/block_injector", textures, base + injector)
    write("precision_cylinder_head/block_plug", textures, base + plug)
    write("precision_cylinder_head/block_injector_plug", textures, base + injector + plug)
    # The assist stands above the injector's terminal, which it swallows, so that box is left out under it
    assist = assist_elements(16.9, 10.4, 13.65, 1.9, 5.55)
    assisted = dict(textures, assist=COIL_CAN)
    write("precision_cylinder_head/block_injector_assist", assisted, base + injector[:1] + assist)
    write("precision_cylinder_head/block_injector_assist_plug", assisted, base + injector[:1] + assist + plug)
    # The coil stands on the plug's ceramic and swallows its terminal and the one that tops the collar, so those are left out under it
    coil = coil_elements(3.25, 5.25, 11.25, 13.25, 19)
    coiled = dict(textures, assist=COIL_CAN)
    write("precision_cylinder_head/block_plug_coil", coiled, base + plug[:2] + coil)
    write("precision_cylinder_head/block_injector_plug_coil", coiled, base + injector + plug[:2] + coil)
    write("precision_cylinder_head/block_injector_assist_plug_coil", coiled,
          base + injector[:1] + assist + plug[:2] + coil)
    # A plasma system, on the plug's sunk collar: taller than the plug, with its two electrodes over the top
    plasma = [
        box((2.75, 15.8, 10.75), (5.75, 16.8, 13.75), "terminal"),
        plasma_body((3, 16.8, 11), (5.5, 19.3, 13.5)),
        box((3.25, 19.3, 11.25), (5.25, 20.5, 13.25), "ceramic"),
        box((3, 20.5, 12), (3.7, 21.75, 12.5), "terminal"),
        box((4.8, 20.5, 12), (5.5, 21.75, 12.5), "terminal"),
    ]
    charged = dict(textures, **PLASMA_TEXTURES)
    write("precision_cylinder_head/block_plasma", charged, base + plasma)
    write("precision_cylinder_head/block_injector_plasma", charged, base + injector + plasma)
    write("precision_cylinder_head/block_injector_assist_plasma", dict(charged, assist=COIL_CAN),
          base + injector[:1] + assist + plasma)
    write_item("precision_cylinder_head/item", "precision_cylinder_head/block")


def precision_injector_item():
    write("cylinder_head/precision_injector_item",
          {"body": BRASS, "cap": DARK, "nozzle": IRON_BLOCK, "rail": QUARTZ, "particle": BRASS},
          [box((6, 0, 6), (10, 9, 10), "body"), box((5, 9, 5), (11, 12, 11), "cap"),
           box((7, -3, 7), (9, 0, 9), "nozzle"), box((4, 10, 7), (6, 11.5, 9), "rail")])


# Where a weight's arm hangs from and how long it is, and how far out from straight down it swings at rest.
# GovernorMotion turns the arm about the same point; its test holds the two together.
GOVERNOR_PIVOT = (8.8, 14.5, 8)
GOVERNOR_ARM = 4
GOVERNOR_REST_ANGLE = 45


def governor():
    """A flyball governor in a brass casing: the weights on their arms stand out above the lid, spindle between. The
    casing is the block's model; the spindle, its sleeve and one weight are drawn turning by GovernorRenderer, and the
    item holds them all at rest."""
    textures = {"plate": IRON, "body": BRASS_CASING, "lid": BRASS, "spindle": IRON_BLOCK, "ball": RED, "arm": IRON,
                "vent": IRON_BLOCK, "bolt": BRASS, "particle": BRASS_CASING}
    elements = [
        box((1, 0, 1), (15, 2.5, 15), "plate"),
        box((2, 2.5, 2), (14, 9, 14), "body"),
        box((3, 9, 3), (13, 10, 13), "lid"),
        # A vent plate on each side
        box((4, 4, 1.6), (12, 7.5, 2), "vent"),
        box((4, 4, 14), (12, 7.5, 14.4), "vent"),
        box((1.6, 4, 4), (2, 7.5, 12), "vent"),
        box((14, 4, 4), (14.4, 7.5, 12), "vent"),
    ]
    for x in (1.6, 13.4):
        for z in (1.6, 13.4):
            elements.append(box((x, 2.5, z), (x + 1, 3.1, z + 1), "bolt"))
    write("governor/block", textures, elements)

    spindle = [box((7.2, 10, 7.2), (8.8, 15, 8.8), "spindle"), box((6.4, 14.2, 6.4), (9.6, 15.6, 9.6), "lid")]
    sleeve = [box((6.6, 10, 6.6), (9.4, 11.2, 9.4), "lid")]
    x, y, z = GOVERNOR_PIVOT
    foot = y - GOVERNOR_ARM
    # One weight hanging straight down from its pivot on the spindle's east side; the other is this turned half round
    weight = [box((x - 0.3, foot + 1, z - 0.6), (x + 0.3, y, z + 0.6), "arm"),
              box((x - 1.1, foot - 1.1, z - 1.1), (x + 1.1, foot + 1.1, z + 1.1), "ball")]
    write("governor/spindle", textures, spindle)
    write("governor/sleeve", textures, sleeve)
    write("governor/weight", textures, weight)

    def swung(element, west):
        low, high = element["from"], element["to"]
        if west:
            low, high = [16 - high[0], low[1], low[2]], [16 - low[0], high[1], high[2]]
        origin = [round(16 - x, 4) if west else x, y, z]
        turned = box(low, high, element["faces"]["north"]["texture"][1:])
        turned["rotation"] = {"angle": -GOVERNOR_REST_ANGLE if west else GOVERNOR_REST_ANGLE, "axis": "z",
                              "origin": origin}
        return turned

    weights = [swung(element, west) for west in (False, True) for element in weight]
    write("governor/item", textures, elements + spindle + sleeve + weights)


# Held like Create's Wrench, whose numbers these are: the tool's handle runs up the y axis like the wrench's
WRENCH_DISPLAY = {
    "thirdperson_righthand": {"rotation": [-21.5, 90, 0], "translation": [0, 3.25, -2.25]},
    "thirdperson_lefthand": {"rotation": [-22.5, -90, 1], "translation": [0, 3.25, -2.25]},
    "firstperson_righthand": {"rotation": [-4.5, 100.25, 10], "translation": [1, 4, 1]},
    "firstperson_lefthand": {"rotation": [17.25, 267, 10], "translation": [1, 4, 1]},
    "ground": {"rotation": [-90, 0, 0], "translation": [0, -2.3, 0], "scale": [0.77, 0.77, 0.77]},
    "gui": {"rotation": [28, -163, 43], "translation": [0.5, 0, 0], "scale": [1.09, 1.09, 1.09]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0.5, 0.5, -0.75]},
}

# A flat board shown face on: the blueprint is on its south face, the one the camera sees in the inventory
BOARD_DISPLAY = {
    "thirdperson_righthand": {"rotation": [-20, 0, 0], "translation": [0, 2, -1], "scale": [0.55, 0.55, 0.55]},
    "thirdperson_lefthand": {"rotation": [-20, 0, 0], "translation": [0, 2, -1], "scale": [0.55, 0.55, 0.55]},
    "firstperson_righthand": {"rotation": [0, -20, 5], "translation": [1, 2, 0], "scale": [0.6, 0.6, 0.6]},
    "firstperson_lefthand": {"rotation": [0, 20, -5], "translation": [1, 2, 0], "scale": [0.6, 0.6, 0.6]},
    "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "gui": {"rotation": [15, -25, 0], "scale": [0.95, 0.95, 0.95]},
    "fixed": {"rotation": [0, 180, 0]},
}


def timing_tool():
    """A ratchet: a dark handle, a brass head with a steel socket out of its side and a red cap, slender like Create's
    Wrench and held like it."""
    textures = {"body": DARK, "brass": BRASS, "steel": IRON_BLOCK, "red": RED, "particle": BRASS}
    elements = [
        box((7, 0, 7.5), (9, 10, 8.5), "body"),
        box((6, 10, 6.5), (10, 14, 9.5), "brass"),
        box((7, 11, 9.5), (9, 13, 12), "steel"),
        box((7.5, 14, 7.5), (8.5, 15, 8.5), "red"),
    ]
    write("timing_tool/item", textures, elements, display=WRENCH_DISPLAY)


def bank_builder():
    """A clipboard: a dark board with the bank's blueprint on it and a brass clip at the top."""
    textures = {"board": DARK, "paper": "create_engines:block/blueprint_paper", "clip": BRASS, "particle": DARK}
    elements = [
        box((3, 1, 7.5), (13, 15, 8.5), "board"),
        box((4, 2, 8.5), (12, 13, 9), "paper"),
        box((6, 13, 8.5), (10, 14.5, 9.25), "clip"),
    ]
    write("bank_builder/item", textures, elements, display=BOARD_DISPLAY)


def headphones():
    """Noise-cancelling headphones: a steel band over the crown and a padded cup over each ear, drawn to be worn. The head
    slot draws an item at ten pixels of head to sixteen of model, so the head is the 1.6..14.4 box in x and z and tops out at
    14.4 in y, and the ears are at the middle. A brass plate and a red lamp on the left cup are what mark them as the
    noise-cancelling ones."""
    textures = {"band": IRON_BLOCK, "cup": DARK, "pad": "minecraft:block/gray_wool", "plate": BRASS, "lamp": RED,
                "particle": DARK}
    elements = [
        # The band: over the crown, with a riser down each side to the cups and a pad where it rests on the head
        box((0.2, 14.5, 7), (15.8, 15.9, 9), "band"),
        box((0.2, 10.9, 7), (1.7, 14.5, 9), "band"),
        box((14.3, 10.9, 7), (15.8, 14.5, 9), "band"),
        box((4, 14.2, 6.6), (12, 14.5, 9.4), "pad"),
    ]
    for side in (0, 1):
        def x(lo, hi):
            return (lo, hi) if side == 0 else (16 - hi, 16 - lo)

        # The cup, a padded ring against the ear and a plate on the outside; the cup is a little taller than the ear
        c0, c1 = x(-0.6, 1.6)
        elements.append(box((c0, 4.8, 4.6), (c1, 11.2, 11.4), "cup"))
        p0, p1 = x(1.6, 2.6)
        elements.append(box((p0, 5.4, 5.2), (p1, 10.6, 10.8), "pad"))
        q0, q1 = x(-0.9, -0.6)
        elements.append(box((q0, 6, 6), (q1, 10, 10), "plate"))
    # The lamp that says the noise is being cancelled, low on the outside of the left cup
    elements.append(box((-0.8, 5.2, 9.2), (-0.6, 6, 10.4), "lamp"))
    write("headphones/item", textures, elements,
          display={"gui": {"rotation": [20, 205, 0], "translation": [0, -1.5, 0], "scale": [0.8, 0.8, 0.8]},
                   "head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
                   "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
                   "fixed": {"rotation": [0, 180, 0], "translation": [0, -2, 0], "scale": [0.9, 0.9, 0.9]},
                   "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
                   "firstperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 4, 0], "scale": [0.6, 0.6, 0.6]}})
