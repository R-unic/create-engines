"""The benchtop designer and the casing of a packed engine.

The designer faces north: the drawer is on that side and the screen stands at the back. Its maquette, the little engine on
the mat, is smaller at each smaller pack size, so the bench shows the size it is set to. A casing that holds no design (a
pack with one is drawn as the engine in miniature) is a brass frame round dark plates with the shaft's bore on top, which is
the face a packed engine points its shaft at. Both outlines are in Java and move with these boxes.
"""
from models.core import BRASS, IRON, box, write, write_item

CASING = "create:block/brass_casing"
COPPER = "create_engines:block/copper"

# The maquette at each size, 1/2, 1/4 and 1/8: (length, height, depth) of its block and the height of its heads
MAQUETTES = ((6, 3, 4, 2), (4, 2, 3, 1.5), (3, 1.5, 2, 1))
# Where it stands: on the mat, clear of the drawing down its east edge
CENTRE_X, CENTRE_Z = 6, 6
TOP = 10


def maquette(size):
    length, height, depth, head = MAQUETTES[size]
    x0, x1 = CENTRE_X - length / 2, CENTRE_X + length / 2
    z0, z1 = CENTRE_Z - depth / 2, CENTRE_Z + depth / 2
    boxes = [box((x0, TOP, z0), (x1, TOP + height, z1), "iron")]
    # Two heads on the block, and the output shaft out of one end
    for at in (x0 + length / 4, x0 + length * 3 / 4):
        boxes.append(box((at - length / 6, TOP + height, z0 + depth / 4),
                         (at + length / 6, TOP + height + head, z1 - depth / 4), "copper"))
    boxes.append(box((x1, TOP + height / 2 - 0.5, CENTRE_Z - 0.5), (x1 + 1.5, TOP + height / 2 + 0.5, CENTRE_Z + 0.5),
                     "brass"))
    return boxes


def designer_boxes(size):
    return [
        box((1, 0, 1), (15, 8, 15), "casing"),
        box((3, 2, 0.5), (13, 6, 1), "brass", north="drawer"),
        box((0, 8, 0), (16, TOP, 16), "brass", up="top"),
        box((1, TOP, 12), (15, 16, 15), "brass", north="screen"),
    ] + maquette(size)


def designer():
    textures = {"casing": CASING, "brass": BRASS, "iron": IRON, "copper": COPPER, "particle": CASING,
                "top": "create_engines:block/designer_top", "screen": "create_engines:block/designer_screen",
                "drawer": "create_engines:block/designer_drawer"}
    for size, name in enumerate(("block", "block_quarter", "block_eighth")):
        write("benchtop_designer/" + name, textures, designer_boxes(size))
    write_item("benchtop_designer/item", "benchtop_designer/block")


def casing_boxes():
    boxes = []
    # Four posts the height of the block, and the rails between them top and bottom
    for x in (0, 14):
        for z in (0, 14):
            boxes.append(box((x, 0, z), (x + 2, 16, z + 2), "brass"))
    for y in (0, 14):
        for z in (0, 14):
            boxes.append(box((2, y, z), (14, y + 2, z + 2), "brass"))
        for x in (0, 14):
            boxes.append(box((x, y, 2), (x + 2, y + 2, 14), "brass"))
    # The plates, set a pixel back inside the frame, and the end of the shaft standing in the top one's bore
    boxes.append(box((1, 1, 1), (15, 15, 15), "panel", up="port"))
    boxes.append(box((6, 15, 6), (10, 16, 10), "axis", up="end"))
    return boxes


def packed_casing():
    textures = {"brass": BRASS, "panel": "create_engines:block/pack_panel", "port": "create_engines:block/pack_port",
                "axis": "create:block/axis", "end": "create:block/axis_top", "particle": BRASS}
    write("packed_engine/block", textures, casing_boxes())
    write_item("packed_engine/item", "packed_engine/block")


def designer_models():
    designer()
    packed_casing()
