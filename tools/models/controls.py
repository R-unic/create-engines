"""The blocks that command an engine from outside: the Variable Governor and the brakes."""

from models.core import AXIS, AXIS_TOP, BRASS, BRASS_CASING, CASING, DARK, IRON, IRON_BLOCK, RED, box, shaft, write, write_item


def variable_governor():
    """A Governor's taller brother: the same plate and casing, high enough for two dials, and on its lid a hand throttle,
    a lever standing in a brass gate with a red knob. The lever is drawn by GovernorRenderer, which throws it with the
    redstone signal; the item holds it toward the low end."""
    textures = {"plate": IRON, "body": BRASS_CASING, "lid": BRASS, "lever": IRON_BLOCK, "knob": RED,
                "vent": IRON_BLOCK, "bolt": BRASS, "particle": BRASS_CASING}
    elements = [
        box((1, 0, 1), (15, 2, 15), "plate"),
        box((2, 2, 2), (14, 12, 14), "body"),
        box((3, 12, 3), (13, 13, 13), "lid"),
        # The gate: two rails the lever stands between, joined at the ends
        box((4, 13, 5.8), (12, 14, 7), "lid"),
        box((4, 13, 9), (12, 14, 10.2), "lid"),
        box((4, 13, 7), (5, 14, 9), "lid"),
        box((11, 13, 7), (12, 14, 9), "lid"),
        # A vent plate on each side, between the two dials
        box((4, 6.2, 1.6), (12, 7.8, 2), "vent"),
        box((4, 6.2, 14), (12, 7.8, 14.4), "vent"),
        box((1.6, 6.2, 4), (2, 7.8, 12), "vent"),
        box((14, 6.2, 4), (14.4, 7.8, 12), "vent"),
    ]
    for x in (1.2, 13.8):
        for z in (1.2, 13.8):
            elements.append(box((x, 2, z), (x + 1, 2.6, z + 1), "bolt"))
    write("variable_governor/block", textures, elements)

    # Upright about its pivot down in the casing, which is what the renderer turns it on
    lever = [box((7.4, 11.5, 7.4), (8.6, 14.8, 8.6), "lever"), box((6.8, 14.7, 6.8), (9.2, 15.8, 9.2), "knob")]
    write("variable_governor/lever", textures, lever)
    low = []
    for element in lever:
        turned = dict(element)
        turned["rotation"] = {"angle": 22.5, "axis": "z", "origin": [8, 11.5, 8]}
        low.append(turned)
    write("variable_governor/item", textures, elements + low)


BRAKE_TEXTURES = {"iron": IRON, "dark": DARK, "brass": BRASS, "pin": IRON_BLOCK, "cap": RED, "bearing": CASING,
                  "particle": IRON}


def compression_brake():
    """A camshaft's bearing frames with a rocker housing between them down one side, two rocker fingers reaching in to
    the shaft, and the solenoid that works them standing out of the side with its red cap. Drawn along Y like the cam
    lobe; the shaft itself is the renderer's, and is only part of the item."""
    body = [
        box((4.5, 1.5, 4.5), (11.5, 3.5, 11.5), "bearing"),
        box((4.5, 12.5, 4.5), (11.5, 14.5, 11.5), "bearing"),
        box((10, 3.5, 4.5), (13, 12.5, 11.5), "iron"),
        box((8, 5, 6), (10, 6.5, 10), "pin"),
        box((8, 9.5, 6), (10, 11, 10), "pin"),
        box((13, 4.5, 5.5), (15, 11.5, 10.5), "brass"),
        box((15, 6, 6.5), (15.5, 10, 9.5), "cap"),
    ]
    write("compression_brake/block", BRAKE_TEXTURES, body)
    textures = dict(BRAKE_TEXTURES, axis=AXIS, end=AXIS_TOP)
    write("compression_brake/item", textures, body + [shaft((6.5, 0, 6.5), (9.5, 16, 9.5))])


def pack_controller():
    """A brass box that stands on a packed engine's casing (drawn facing up, the pack above): a plug into it, a dial plate on
    each side, and a red lamp on the far end."""
    textures = {"body": BRASS_CASING, "plug": IRON_BLOCK, "plate": IRON, "lamp": RED, "bolt": BRASS, "particle": BRASS_CASING}
    elements = [
        box((4, 13, 4), (12, 16, 12), "plug"),
        box((2, 5, 2), (14, 13, 14), "body"),
        box((5, 3, 5), (11, 5, 11), "lamp"),
        box((4, 6.5, 1.6), (12, 11.5, 2), "plate"),
        box((4, 6.5, 14), (12, 11.5, 14.4), "plate"),
        box((1.6, 6.5, 4), (2, 11.5, 12), "plate"),
        box((14, 6.5, 4), (14.4, 11.5, 12), "plate"),
    ]
    write("pack_controller/block", textures, elements)
    write_item("pack_controller/item", "pack_controller/block")


def controls():
    pack_controller()
    variable_governor()
    compression_brake()
