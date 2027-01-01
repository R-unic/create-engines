"""The two-stroke's Ported Cylinders: a Cylinder, and a Precision Cylinder, with intake ports sawn low in the barrel."""

from models.core import BRASS, BRASS_CASING, CASING, GLASS, IRON, IRON_BLOCK, box, write, write_item
from models.cylinder import glass_panels

PORTS = "create_engines:block/port_collar"
BRASS_PORTS = "create_engines:block/port_collar_brass"


# The port collar sits on the lower rim, where the piston comes down to at the bottom of its stroke: a sill, the plate
# the ports are cut in, and a lip over them
SILL = (2, 3)
PLATE = (3, 7)
LIP = (7, 8)
FACES = ("north", "south", "west", "east")


def on_face(face, along, up, depth, tex):
    """A piece of the collar on one face: along the face, up the block and in from that face."""
    (u0, u1), (y0, y1), (near, far) = along, up, depth
    if face == "north":
        return box((u0, y0, near), (u1, y1, far), tex)
    if face == "south":
        return box((u0, y0, 16 - far), (u1, y1, 16 - near), tex)
    if face == "west":
        return box((near, y0, u0), (far, y1, u1), tex)
    return box((16 - far, y0, u0), (16 - near, y1, u1), tex)


def port_collar():
    """On each of the four faces, a collar between the posts: the ports' plate, set back behind a sill and a lip."""
    elements = []
    for face in FACES:
        elements.append(on_face(face, (3, 13), SILL, (0.25, 1.75), "rim"))
        elements.append(on_face(face, (3, 13), PLATE, (0.75, 1.5), "ports"))
        elements.append(on_face(face, (3, 13), LIP, (0.25, 1.75), "rim"))
    return elements


def frame():
    """The Cylinder's four corner posts and a rim at each end."""
    elements = []
    for x in (0, 13):
        for z in (0, 13):
            elements.append(box((x, 0, z), (x + 3, 16, z + 3), "frame"))
    for y0, y1 in ((0, 2), (14, 16)):
        elements += [box((3, y0, 0), (13, y1, 3), "rim"), box((3, y0, 13), (13, y1, 16), "rim"),
                     box((0, y0, 3), (3, y1, 13), "rim"), box((13, y0, 3), (16, y1, 13), "rim")]
    return elements


def ported_cylinder():
    textures = {"frame": CASING, "rim": IRON, "ports": PORTS, "glass": GLASS, "particle": CASING}
    elements = frame() + port_collar() + glass_panels(LIP[1])
    write("ported_cylinder/block", textures, elements, render_type="minecraft:cutout")
    write_item("ported_cylinder/item", "ported_cylinder/block")


def precision_ported_cylinder():
    """The brass one keeps a honing ring of its sleeve, above the ports."""
    textures = {"frame": BRASS_CASING, "rim": BRASS, "ports": BRASS_PORTS, "sleeve": IRON_BLOCK, "glass": GLASS,
                "particle": BRASS_CASING}
    elements = frame() + port_collar()
    low, high = 10.75, 11.5
    # Four lengths that meet at the corners without overlapping
    elements += [box((2.2, low, 2.2), (2.7, high, 13.8), "sleeve"), box((13.3, low, 2.2), (13.8, high, 13.8), "sleeve"),
                 box((2.7, low, 2.2), (13.3, high, 2.7), "sleeve"), box((2.7, low, 13.3), (13.3, high, 13.8), "sleeve")]
    elements += glass_panels(LIP[1])
    write("precision_ported_cylinder/block", textures, elements, render_type="minecraft:cutout")
    write_item("precision_ported_cylinder/item", "precision_ported_cylinder/block")
