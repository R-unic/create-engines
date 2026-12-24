"""The textures of the benchtop designer and the packed engine's casing, run by tools/generate_textures.py.

The bench's drawing mat, its screen and its drawer, and the casing's dark panel and shaft port. The frames around them are
the mod's brass, so only what sits inside is painted here, in the same ramps and with the same rims as the other metals.
"""
from generate_textures import (
    BLUE, BRASS, IRON, OXIDE, SCREEN, SIZE, pick, rimmed, strokes, write_png)


def designer_top():
    """The top of the bench: a drafting mat in a brass edge, ruled every four pixels, with a cylinder drawn on it in the
    strip the model stands clear of (the maquette covers the rest)."""
    # A side view down the mat's east edge: the bore's walls, the piston crown, the rod and the crank pin
    ink = {(11, 2), (12, 2), (13, 2), (11, 3), (13, 3), (11, 4), (12, 4), (13, 4), (12, 5), (12, 6), (12, 7),
           (11, 8), (13, 8), (12, 9)}

    def inside(x, y):
        if (x, y) in ink:
            return 6.0
        return 3.4 if x % 4 == 2 or y % 4 == 0 else 2.4

    rows = []
    for y in range(SIZE):
        row = []
        for x in range(SIZE):
            if x in (0, 15) or y in (0, 15):
                row.append(pick(BRASS, 2 if x == 0 or y == 0 else 1))
            elif x == 1 or y == 1:
                row.append(pick(BRASS, 10))
            elif x == 14 or y == 14:
                row.append(pick(BRASS, 8))
            else:
                row.append(pick(BLUE, inside(x, y)))
        rows.append(row)
    return rows


def designer_screen():
    """The face of the console: a dark glass in a brass edge, showing an engine's power curve as the dyno draws one. The
    model lays rows 0 to 5 and columns 1 to 14 of it on the console's front."""
    # The curve's row at each column: it climbs with the revs and tips over past its peak
    curve = {2: 4, 3: 4, 4: 3, 5: 3, 6: 3, 7: 2, 8: 2, 9: 1, 10: 1, 11: 1, 12: 2, 13: 2}

    def pixel(x, y):
        if y in (0, 5) or x not in curve:
            return pick(BRASS, 10 if y == 0 or x == 1 else 5)
        if curve[x] == y:
            return pick(BLUE, 6)
        if curve[x] < y:
            return pick(BLUE, 0)
        return pick(SCREEN, 1)

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def designer_drawer():
    """The drawer front, laid by the model over columns 3 to 12 and rows 10 to 13: brass with a dark pull."""

    def pixel(x, y):
        if y == 10 or x == 3:
            return pick(BRASS, 10)
        if y >= 13 or x >= 12:
            return pick(BRASS, 2)
        if y == 11 and 6 <= x <= 9:
            return pick(IRON, 1)
        if y == 12 and 6 <= x <= 9:
            return pick(IRON, 8)
        return pick(BRASS, 6 + 0.8 * ((x + y) % 5 == 0))

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def pack_panel():
    """A side of the casing behind its brass posts: dark plate, pressed with two ribs, a rivet in each corner. The posts
    cover the outer two pixels."""
    rivets = {(3, 3), (12, 3), (3, 12), (12, 12)}
    base = strokes(4.2, 1.6, 29)

    def inside(x, y):
        if (x, y) in rivets:
            return 7.5
        if (x, y - 1) in rivets:
            return 0.5
        if 4 <= x <= 11 and y in (6, 9):
            return 6.0
        if 4 <= x <= 11 and y in (7, 10):
            return 1.0
        return base(x, y)

    return rimmed(OXIDE, inside, outer=(1, 0, 0), inner=(-6, -7, -9, -10))


def pack_port():
    """The shaft side of the casing: the same plate with a round brass-ringed bore for the output shaft."""
    rows = pack_panel()
    for y in range(2, 14):
        for x in range(2, 14):
            reach = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            lit = (7.5 - x) + (7.5 - y) > 0
            if reach <= 2.9:
                rows[y][x] = pick(OXIDE, 0)
            elif reach <= 4.0:
                rows[y][x] = pick(BRASS, 10 if lit else 5)
            elif reach <= 4.8:
                rows[y][x] = pick(OXIDE, 0 if lit else 6)
            else:
                rows[y][x] = pick(OXIDE, 4 + 0.6 * (y % 3 == 0))
    return rows


def write_all():
    for name, painter in (("designer_top", designer_top), ("designer_screen", designer_screen),
                          ("designer_drawer", designer_drawer), ("pack_panel", pack_panel), ("pack_port", pack_port)):
        write_png("block/" + name, painter())
    write_items()


CLEAR = (0, 0, 0, 0)

# The casings' outlines by size: the box's edge in pixels, so a smaller size is a visibly smaller casing
CASING_EDGES = {"half_pack_casing": 14, "quarter_pack_casing": 11, "eighth_pack_casing": 8}


def casing_item(edge):
    """An empty pack casing seen from the front and above: a brass frame round a dark hollow, with a lit lid edge."""
    low = (SIZE - edge) // 2
    high = low + edge - 1

    def pixel(x, y):
        if not (low <= x <= high and low <= y <= high) or (x in (low, high) and y in (low, high)):
            return CLEAR
        if x == low or y == low:
            return pick(BRASS, 10)
        if x == high or y == high:
            return pick(BRASS, 1)
        if x == low + 1 or y == low + 1:
            return pick(BRASS, 7)
        if x == high - 1 or y == high - 1:
            return pick(BRASS, 4)
        if x == low + 2 or y == low + 2:
            return pick(OXIDE, 0)
        return pick(OXIDE, 3 + (y - low) % 3 * 0.6)

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def engine_plan():
    """A blue drawing sheet with a turned corner, and on it the side view of a cylinder over its crank."""
    ink = {(6, 4), (7, 4), (8, 4), (9, 4), (6, 5), (9, 5), (6, 6), (7, 6), (8, 6), (9, 6), (6, 7), (9, 7),
           (7, 8), (7, 9), (8, 9), (8, 10), (6, 11), (7, 11), (8, 11), (9, 11), (6, 12), (9, 12)}

    def pixel(x, y):
        if not (3 <= x <= 12 and 1 <= y <= 14) or x - y > 8:
            return CLEAR
        if x - y == 8 or (x >= 10 and y <= 4 and (x == 10 or y == 4)):
            return pick(BLUE, 5)
        if x in (3, 12) or y in (1, 14):
            return pick(BLUE, 1)
        if (x, y) in ink:
            return pick(IRON, 10)
        return pick(BLUE, 3 if x % 3 == 0 or y % 3 == 0 else 2)

    return [[pixel(x, y) for x in range(SIZE)] for y in range(SIZE)]


def engine_assembly():
    """A half-size casing with its front off: two pistons stand in the hollow and the third bore is still empty."""
    rows = casing_item(14)
    for x in (4, 7):
        for y in range(5, 8):
            for dx in (0, 1):
                rows[y][x + dx] = pick(IRON, 9 if y == 5 else 6 - dx * 2)
        for y in range(8, 11):
            rows[y][x] = pick(IRON, 4)
    for y in range(5, 8):
        rows[y][10] = pick(OXIDE, 0)
        rows[y][11] = pick(OXIDE, 0)
    for x in range(4, 12):
        rows[11][x] = pick(BRASS, 8 if x % 3 == 0 else 5)
    return rows


def write_items():
    for name, edge in CASING_EDGES.items():
        write_png("item/" + name, casing_item(edge))
    write_png("item/engine_plan", engine_plan())
    write_png("item/engine_assembly", engine_assembly())
