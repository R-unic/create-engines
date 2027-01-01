"""Renders the mod's logo: the forged piston on its connecting rod and crank throw, tilted, on a blueprint disc.

Run from the repository root: python tools/generate_logo.py [output_dir]
The parts are rendered from the mod's own models (cylinder/forged_piston, cylinder/rod and crank_throw/block) with the mod's own
textures, in the inventory view, using the depth-buffered renderer of tools/preview_models.py at 3x supersampling. The crank
throw is turned so its shaft runs along the piston's pin and its pin sits in the rod's big end, as it does in an engine.
The rod, its big end and the piston's brass band are drawn heavier than the models have them, so they read in a mod list.
Create's shaft and casing textures are read out of Create's jar in the Gradle cache. Around the parts: contact shadows where one
part sits close in front of another, dark edges between parts, a warm light from the top left and a cool fill, a rim light, a
white outline, a spotlight on the blueprint and a cast shadow. The parts are centred by their mass, not their bounding box.
Pure Python, so it needs no packages. Writes icon.png (512x512) and logo.png (256x256); without an argument they go to
build/logo/. See docs/LISTING.md for where the two PNGs go.
"""
import glob
import math
import os
import struct
import sys
import zipfile
import zlib

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from preview_models import load_model, quad, texture  # noqa: E402

SIZE = 512
SS = 3                 # supersampling, per side
W = SIZE * SS
TILT = 24              # degrees clockwise, so the piston points up and to the right
YAW, PITCH = 225, 30   # the inventory view
MARGIN = 7             # transparent border round the disc, so a circular crop (Discord, Modrinth) never clips the rim
R_OUT = 256 - MARGIN   # the disc's outer radius, in output pixels
R_IN = R_OUT - 17      # the blueprint's radius, inside the rim
LIMIT = R_IN - 5       # nothing the parts draw, outline and particles included, may reach further than this from the centre
REACH = 222            # how far from the centre the parts' farthest corner may be, in output pixels
CRANK_DEGREES = 140   # the crank angle from top dead centre: 0 is straight up, so the rod and piston stand in one line
CORNER_RADIUS = 11     # output pixels: how much the silhouette's corners are rounded
OUTLINE = 3.0          # output pixels of white outline around the parts
GLOSS = 1.0            # strength of the sheen on upward faces
SPOT = 0.2            # strength of the spotlight in the middle of the disc
VIGNETTE = 0.6         # how far the blueprint darkens toward the rim, under the parts only
GRID = 1.0             # strength of the blueprint grid
CREATE_TEXTURES = ("axis", "axis_top", "andesite_casing")

# Minecraft's face shading, opened up a little (the game's own tops are 1.0, sides 0.8 and 0.6) so the black-oxide parts
# still show their bevels against the blue, with a warm key light from the top and a cool fill from the other sides
LIGHT = {"up": 1.38, "east": 1.14, "west": 0.8, "south": 0.74, "north": 0.62, "down": 0.45}
TINT = {"up": (1.03, 1.01, 0.97), "east": (1.02, 1.0, 0.98), "west": (0.94, 0.98, 1.06), "south": (0.94, 0.98, 1.06),
        "north": (0.92, 0.96, 1.07), "down": (0.9, 0.95, 1.08)}
TONE = 0.72            # exponent applied to the texture's brightness: below 1 lifts the shadows

SEAM = (12, 20, 44)
EDGE = (206, 214, 228)    # the soft light edge of the disc, so it does not look cut out with a black line
GLOW = (246, 249, 253)     # the outline round the parts, which keeps them apart from the blue
COPPER_RAMP = ((58, 24, 12), (170, 78, 36), (232, 128, 62), (255, 196, 128))   # the conrod, so it stands out from the crank
TEXTURE_DETAIL = 0.55      # how much of each texture's pixel-level detail is kept: less reads better when the picture is small
GROUP_GAIN = (1.04, 1.15, 1.04)  # crank, rod and piston: the crank stays low enough that its pale faces keep their texture
BAND_BOOST = 2.6           # the brass band is drawn this much thicker than the model's, so it shows as a band
ROD_BOOST = 1.35           # the rod is drawn this much stouter than the model's
BIG_END = (2.9, 2.5)       # half the width and height of the rod's big end: wider than the crank pin, so it visibly clamps it
EDGE_JUMP = 0.4            # how far in front (model pixels) a box of the same part must stand to get a dark edge
PINHOLE = 150              # a gap in the silhouette smaller than this (output pixels) is shadow, not something to outline
SATURATION = 1.28          # the parts' colours are pushed a little so they still read when the picture is small
CONTRAST = 1.14
WHITE = (244, 246, 250)
BLUE = (44, 112, 198)

NORMAL = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}




def mechanism():
    """The crank, rod and piston positions for the current CRANK_DEGREES."""
    global CRANK_ANGLE, PIN, ROD_LEAN, GUDGEON
    CRANK_ANGLE = math.radians(CRANK_DEGREES)
    PIN = (SHAFT[0] + CRANK_THROW * math.sin(CRANK_ANGLE), SHAFT[1] + CRANK_THROW * math.cos(CRANK_ANGLE), SHAFT[2])
    ROD_LEAN = math.asin(CRANK_THROW * math.sin(CRANK_ANGLE) / ROD_LENGTH)   # the rod swings so its small end stays on the piston's axis
    GUDGEON = (PIN[0] - ROD_LENGTH * math.sin(ROD_LEAN), PIN[1] + ROD_LENGTH * math.cos(ROD_LEAN), PIN[2])


ROD_LENGTH = 14.0      # from the rod's big end to its small end, read off models/block/cylinder/rod.json
CRANK_THROW = 4.0      # from the crank shaft to the crank pin, read off models/block/crank_throw/block.json
SHAFT = (8.0, 0.0, 8.0)
mechanism()


def identity(p):
    return p


def turn(x, y, angle):
    """(x, y) turned counter-clockwise by angle."""
    return x * math.cos(angle) - y * math.sin(angle), x * math.sin(angle) + y * math.cos(angle)


def crank_point(p):
    """The crank throw turned so its shaft (the model's y axis) runs along z, the way the piston's pin does, then swung round the
    shaft to the crank angle. In the model the shaft is at (8, 8, 8) and the crank pin is at (8, 8, 12)."""
    x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
    x, y = turn(x, z, -CRANK_ANGLE)
    return SHAFT[0] + x, SHAFT[1] + y, SHAFT[2] - p[1] + 8


def crank_normal(n):
    x, y = turn(n[0], n[2], -CRANK_ANGLE)
    return (x, y, -n[1])


def rod_point(p):
    """The rod moved so its big end is on the crank pin, and swung to the lean that puts its small end on the piston's axis."""
    x, y = turn(p[0] - 8, p[1], ROD_LEAN)
    return PIN[0] + x, PIN[1] + y, PIN[2] + p[2] - 8


def rod_normal(n):
    x, y = turn(n[0], n[1], ROD_LEAN)
    return (x, y, n[2])


def shading(n):
    """Light and tint for a face normal: each axis contributes in proportion to how much the normal points along it."""
    light, tint = 0.0, [0.0, 0.0, 0.0]
    for axis, name in enumerate((("west", "east"), ("down", "up"), ("north", "south"))):
        weight = n[axis] * n[axis]
        side = name[1] if n[axis] > 0 else name[0]
        light += weight * LIGHT[side]
        for i in range(3):
            tint[i] += weight * TINT[side][i]
    return light, tint


def parts():
    """(model, offset, point transform, normal transform), in the order they are loaded."""
    return [("crank_throw/block", (0, 0, 0), crank_point, crank_normal),
            ("cylinder/rod", (0, 0, 0), rod_point, rod_normal),
            ("cylinder/forged_piston", (0, GUDGEON[1] - 0.5, 0), identity, identity)]   # the pin is centred at y = 0.5


def raw(p):
    """A model-space point as (screen x, screen y down, depth), before it is fitted to the picture."""
    yaw, pitch = math.radians(YAW), math.radians(PITCH)
    x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
    rx = x * math.cos(yaw) + z * math.sin(yaw)
    rz = -x * math.sin(yaw) + z * math.cos(yaw)
    ry = y * math.cos(pitch) - rz * math.sin(pitch)
    depth = y * math.sin(pitch) + rz * math.cos(pitch)
    a = math.radians(TILT)
    sx, sy = rx, -ry
    return sx * math.cos(a) - sy * math.sin(a), sx * math.sin(a) + sy * math.cos(a), depth


def create_root(out):
    """Pulls Create's shaft and casing textures out of its jar in the Gradle cache; None if the jar is not there."""
    pattern = os.path.join(os.path.expanduser("~"), ".gradle", "caches", "modules-2", "files-2.1", "com.simibubi.create",
                           "create-1.21.1", "*", "*", "create-1.21.1-*.jar")
    jars = sorted(glob.glob(pattern), key=lambda p: [int(n) for n in __import__("re").findall(r"\d+", os.path.basename(p))])
    if not jars:
        print("Create's jar was not found in the Gradle cache: its textures are drawn flat grey")
        return None
    root = os.path.join(out, "create_textures")
    folder = os.path.join(root, "assets", "create", "textures", "block")
    os.makedirs(folder, exist_ok=True)
    with zipfile.ZipFile(jars[-1]) as jar:
        for name in CREATE_TEXTURES:
            with open(os.path.join(folder, name + ".png"), "wb") as fh:
                fh.write(jar.read("assets/create/textures/block/%s.png" % name))
    return root


def boxed(path, element, offset):
    """An element's from and to with the part's offset, the brass band and the rod drawn heavier about their middles."""
    f = [element["from"][i] + offset[i] for i in range(3)]
    t = [element["to"][i] + offset[i] for i in range(3)]
    if all(spec["texture"] == "#band" for spec in element["faces"].values()):
        middle, half = (f[1] + t[1]) / 2, (t[1] - f[1]) / 2 * BAND_BOOST
        f[1], t[1] = middle - half, middle + half
    if path == "cylinder/rod":
        if element["from"][1] < 0:   # the big end, the one box that reaches below the crank pin's centre
            f[0], t[0], f[1], t[1] = 8 - BIG_END[0], 8 + BIG_END[0], -BIG_END[1], BIG_END[1]
        else:
            for i in (0, 2):
                f[i], t[i] = 8 + (f[i] - 8) * ROD_BOOST, 8 + (t[i] - 8) * ROD_BOOST
    return f, t


_averages = {}


def calmed(name, sprite, pixel):
    """A texture's pixel pulled toward the texture's average colour, keeping the pixel look but not all of its noise."""
    if name not in _averages:
        solid = [p for row in sprite for p in row if p[3] >= 128] or [(128, 128, 128, 255)]
        _averages[name] = tuple(sum(p[i] for p in solid) / len(solid) for i in range(3))
    mean = _averages[name]
    return tuple(mean[i] + (pixel[i] - mean[i]) * TEXTURE_DETAIL for i in range(3))


def render_part(root, shift=(0.0, 0.0), reach=None):
    """The parts into W x W buffers: colour (None where empty), depth and element id. Returns them and the projection."""
    corners = []
    for path, offset, point, _ in parts():
        for element in load_model(path)["elements"]:
            f, t = boxed(path, element, offset)
            for face in element["faces"]:
                corners += [raw(point(c)) for c in quad(face, f, t)[0]]
    xs, ys = [c[0] for c in corners], [c[1] for c in corners]
    cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
    k = (reach or REACH) * SS / max(math.hypot(c[0] - cx, c[1] - cy) for c in corners)

    def project(p):
        x, y, d = raw(p)
        return (x - cx) * k + W / 2 + shift[0], (y - cy) * k + W / 2 + shift[1], d

    image = [[None] * W for _ in range(W)]
    depth = [[-1e9] * W for _ in range(W)]
    ident = [[0] * W for _ in range(W)]
    upward = [[False] * W for _ in range(W)]
    element_id = 0
    group_of = {}
    for group, (path, offset, point, rotate) in enumerate(parts()):
        data = load_model(path)
        textures = data.get("textures", {})
        for element in data["elements"]:
            element_id += 1
            group_of[element_id] = group
            f, t = boxed(path, element, offset)
            for face, spec in element["faces"].items():
                pts = [project(point(p)) for p in quad(face, f, t)[0]]
                area = (pts[1][0] - pts[0][0]) * (pts[3][1] - pts[0][1]) - (pts[1][1] - pts[0][1]) * (pts[3][0] - pts[0][0])
                if area <= 0:
                    continue   # turned away from the viewer
                name = spec["texture"]
                while name.startswith("#"):
                    name = textures.get(name[1:], "missing")
                sprite = texture(name, root)
                sw, sh = len(sprite[0]), len(sprite)
                u0, v0, u1, v1 = spec.get("uv") or quad(face, element["from"], element["to"])[1]
                ax, ay = pts[1][0] - pts[0][0], pts[1][1] - pts[0][1]
                bx, by = pts[3][0] - pts[0][0], pts[3][1] - pts[0][1]
                det = ax * by - ay * bx
                if abs(det) < 1e-6:
                    continue
                normal = rotate(NORMAL[face])
                shade, tint = shading(normal)
                shade *= GROUP_GAIN[group]
                facing_up = normal[1] > 0.7
                da, db = pts[1][2] - pts[0][2], pts[3][2] - pts[0][2]
                for py in range(max(0, int(min(p[1] for p in pts))), min(W - 1, int(max(p[1] for p in pts)) + 1) + 1):
                    row, zrow, irow, urow = image[py], depth[py], ident[py], upward[py]
                    for px in range(max(0, int(min(p[0] for p in pts))), min(W - 1, int(max(p[0] for p in pts)) + 1) + 1):
                        dx, dy = px + 0.5 - pts[0][0], py + 0.5 - pts[0][1]
                        s = (dx * by - dy * bx) / det
                        q = (ax * dy - ay * dx) / det
                        if s < 0 or s > 1 or q < 0 or q > 1:
                            continue
                        z = pts[0][2] + da * s + db * q
                        if z <= zrow[px]:
                            continue
                        tx = (u0 + (u1 - u0) * s) * sw / 16
                        ty = (v0 + (v1 - v0) * q) * sh / 16
                        pixel = sprite[min(sh - 1, max(0, int(ty)))][min(sw - 1, max(0, int(tx)))]
                        if pixel[3] < 128:
                            continue
                        zrow[px] = z
                        irow[px] = element_id
                        urow[px] = facing_up
                        row[px] = grade(tuple(255 * (c / 255) ** TONE * shade * tint[i] for i, c in enumerate(copper(calmed(name, sprite, pixel)) if path == "cylinder/rod" else calmed(name, sprite, pixel))))
    return image, depth, ident, upward, project, group_of


def copper(colour):
    """A texture colour recoloured along the copper ramp by its brightness."""
    t = max(0.0, min(1.0, (0.3 * colour[0] + 0.59 * colour[1] + 0.11 * colour[2]) / 255)) * (len(COPPER_RAMP) - 1)
    i = min(len(COPPER_RAMP) - 2, int(t))
    return tuple(COPPER_RAMP[i][c] + (COPPER_RAMP[i + 1][c] - COPPER_RAMP[i][c]) * (t - i) for c in range(3))


def grade(colour):
    """More saturation and a touch more contrast, so the parts survive being shrunk."""
    grey = 0.3 * colour[0] + 0.59 * colour[1] + 0.11 * colour[2]
    return tuple(max(0.0, min(255.0, 128 + (grey + (c - grey) * SATURATION - 128) * CONTRAST)) for c in colour)


def frame(image):
    """Where to centre the parts and how far from that centre their farthest pixel is, in supersampled pixels. The centre is
    halfway between the parts' mass and the middle of their bounding box, so the heavy piston is near the middle and the
    extents are still balanced."""
    n = sx = sy = 0
    lo_x, hi_x, lo_y, hi_y = W, 0, W, 0
    for y, row in enumerate(image):
        for x, c in enumerate(row):
            if c is not None:
                n += 1
                sx += x
                sy += y
                lo_x, hi_x, lo_y, hi_y = min(lo_x, x), max(hi_x, x), min(lo_y, y), max(hi_y, y)
    cx, cy = (sx / n + (lo_x + hi_x) / 2) / 2, (sy / n + (lo_y + hi_y) / 2) / 2
    far = 0.0
    for y, row in enumerate(image):
        for x, c in enumerate(row):
            if c is not None:
                far = max(far, (x - cx) ** 2 + (y - cy) ** 2)
    return cx, cy, math.sqrt(far)


def mass_centre(image):
    n = sx = sy = 0
    for y, row in enumerate(image):
        for x, c in enumerate(row):
            if c is not None:
                n += 1
                sx += x
                sy += y
    return sx / n, sy / n


def contact_shadows(image, depth, ident):
    """Darkens a part where a different part stands close in front of it to the upper left, which is where the light is."""
    reach = int(2.4 * SS)
    for y in range(reach, W):
        row, zrow, irow = image[y], depth[y], ident[y]
        for x in range(reach, W):
            if row[x] is None:
                continue
            blocked = 0
            for nx, ny in ((x - reach, y - reach), (x - reach, y), (x, y - reach)):
                if ident[ny][nx] and ident[ny][nx] != irow[x] and depth[ny][nx] > zrow[x] + 0.05:
                    blocked += 1
            if blocked:
                row[x] = tuple(c * (1 - 0.17 * blocked) for c in row[x])


def seams(image, depth, ident, group_of):
    """A dark line along the edge of a part where it passes in front of another part, and a thinner, fainter one where a box
    of a part stands well in front of another box of it, so the shapes stay separate when the picture is small."""
    reach, thin = int(2.2 * SS), int(1.4 * SS)
    for y in range(reach, W - reach):
        row, zrow, irow = image[y], depth[y], ident[y]
        for x in range(reach, W - reach):
            if row[x] is None or not irow[x]:   # nothing, or a filled pinhole, which belongs to no box
                continue
            for nx, ny in ((x + thin, y), (x - thin, y), (x, y + thin), (x, y - thin)):
                other = ident[ny][nx]
                if other and other != irow[x] and group_of[other] == group_of[irow[x]] and depth[ny][nx] > zrow[x] + EDGE_JUMP:
                    row[x] = tuple(c * 0.45 for c in row[x])
                    break
            for nx, ny in ((x + reach, y), (x - reach, y), (x, y + reach), (x, y - reach)):
                other = ident[ny][nx]
                if other and group_of[other] != group_of[irow[x]] and depth[ny][nx] > zrow[x] + 0.05:
                    row[x] = tuple(c * 0.2 + k * 0.8 for c, k in zip(row[x], SEAM))
                    break


def gloss(image, upward):
    """A diagonal sheen across the surfaces that face up, like light on a polished crown."""
    for y in range(W):
        row, flags = image[y], upward[y]
        for x in range(W):
            if flags[x] and row[x] is not None:
                a = ((x + y) / SS) % 60
                k = 1.0 + GLOSS * (0.20 if a < 9 else 0.09 if 14 <= a < 18 else 0.0)
                if k > 1.0:
                    row[x] = tuple(min(255.0, c * k + (k - 1) * 70) for c in row[x])


def fill_pinholes(image):
    """Fills the specks of background left between boxes with shadow; the outline would otherwise paint them white."""
    seen = bytearray(W * W)
    for start in range(W * W):
        if seen[start] or image[start // W][start % W] is not None:
            continue
        seen[start] = 1
        gap, open_ = [start], [start]
        while open_:
            at = open_.pop()
            y, x = divmod(at, W)
            for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                to = ny * W + nx
                if 0 <= nx < W and 0 <= ny < W and not seen[to] and image[ny][nx] is None:
                    seen[to] = 1
                    gap.append(to)
                    open_.append(to)
        if len(gap) < PINHOLE * SS * SS:
            for at in gap:
                image[at // W][at % W] = SEAM


def row_masks(image):
    """Each row as an int whose bit x is set where there is something."""
    return [int("".join("1" if c is not None else "0" for c in reversed(row)), 2) for row in image]


def step(masks, square, grow):
    """One 3x3 step of growing or shrinking a shape held as row bitmasks, square (8 neighbours) or cross (4)."""
    full = (1 << W) - 1
    combine = (lambda a, b: a | b) if grow else (lambda a, b: a & b)
    horizontal = [combine(combine(m, m << 1), m >> 1) for m in masks]
    out = []
    for y in range(W):
        above = (horizontal if square else masks)[y - 1] if y > 0 else (0 if not grow else 0)
        below = (horizontal if square else masks)[y + 1] if y < W - 1 else 0
        if not grow:
            above = above if y > 0 else 0
            below = below if y < W - 1 else 0
        row = horizontal[y] if square else (combine(combine(masks[y], masks[y] << 1), masks[y] >> 1))
        out.append(combine(combine(row, above), below) & full)
    return out


def octagon(masks, radius, grow):
    """Grows or shrinks by about radius pixels with an octagon, which is close enough to a disc to round corners."""
    for i in range(radius):
        masks = step(masks, i % 2 == 0, grow)
    return masks


def round_corners(image):
    """Rounds the silhouette's convex corners by opening it (shrink, then grow) with a disc, and drops what that removes."""
    masks = row_masks(image)
    radius = CORNER_RADIUS * SS
    opened = octagon(octagon(masks, radius, False), radius, True)
    for y in range(W):
        gone = masks[y] & ~opened[y]
        row = image[y]
        x = 0
        while gone >> x:
            if (gone >> x) & 1:
                row[x] = None
            x += 1


def finish(image):
    """The rim light and the outline, drawn into the picture."""
    masks = row_masks(image)
    # rim light: pixels with nothing to their upper left, which face the light
    reach = 2 * SS
    for y in range(W):
        above = masks[y - reach] if y >= reach else 0
        rim = masks[y] & ~(above << reach)
        row = image[y]
        x = 0
        while rim >> x:
            if (rim >> x) & 1:
                row[x] = (min(255.0, row[x][0] * 1.4 + 62), min(255.0, row[x][1] * 1.35 + 40), min(255.0, row[x][2] * 1.25 + 14))
            x += 1
    # outline: the mask grown by an octagon, minus the mask
    edge_rows = octagon(masks, int(OUTLINE * SS), True)
    for y in range(W):
        edge = edge_rows[y] & ~masks[y]
        row = image[y]
        x = 0
        while edge >> x:
            if (edge >> x) & 1:
                row[x] = GLOW
            x += 1


def backdrop(x, y):
    """The blueprint disc at one supersampled position: RGB, or None outside the disc."""
    u, v = (x + 0.5) / SS, (y + 0.5) / SS
    r = math.hypot(u - SIZE / 2, v - SIZE / 2)
    if r > R_OUT:
        return None
    if r > R_OUT - 3:
        return EDGE
    if r > R_IN + 2:
        return WHITE
    if r > R_IN:
        return (26, 66, 134)
    lift = SPOT * (1 - (r / R_IN) ** 1.6)    # a soft spotlight in the middle
    colour = tuple(c + (255 - c) * lift for c in BLUE)
    for coord in (u, v):   # a fine grid with a heavier line every fourth, lines centred on 32i - 16
        i = round((coord + 16) / 32)
        d = abs(coord - (i * 32 - 16))
        heavy = i % 4 == 0
        if d <= (1.5 if heavy else 0.75):
            a = (0.26 if heavy else 0.13) * GRID
            colour = tuple(c + (255 - c) * a for c in colour)
    # a vignette over the blueprint, deepening toward the white rim
    shade = VIGNETTE * (r / R_IN) ** 2.6
    return tuple(c + (k - c) * shade for c, k in zip(colour, (8, 26, 78)))


def compose(part):
    """Backdrop, then the cast shadow, then the parts."""
    mask_dx, mask_dy = 12 * SS, 14 * SS
    out = [[None] * W for _ in range(W)]
    for y in range(W):
        row, source = out[y], part[y]
        shadow_row = part[y - mask_dy] if y >= mask_dy else None
        for x in range(W):
            if source[x] is not None and math.hypot((x + 0.5) / SS - SIZE / 2, (y + 0.5) / SS - SIZE / 2) < R_IN - 1:
                row[x] = source[x]
                continue
            colour = backdrop(x, y)
            if colour is None:
                continue
            if shadow_row is not None and x >= mask_dx and shadow_row[x - mask_dx] is not None \
                    and math.hypot((x + 0.5) / SS - SIZE / 2, (y + 0.5) / SS - SIZE / 2) < R_IN:
                colour = tuple(c * 0.72 for c in colour)
            row[x] = colour
    return out


def downsample(image, factor):
    """Box-filters the W x W picture down by factor, as RGBA rows with transparency outside the disc."""
    size = W // factor
    rows = []
    for oy in range(size):
        row = []
        for ox in range(size):
            r = g = b = n = 0
            for y in range(oy * factor, (oy + 1) * factor):
                line = image[y]
                for x in range(ox * factor, (ox + 1) * factor):
                    c = line[x]
                    if c is not None:
                        r += c[0]
                        g += c[1]
                        b += c[2]
                        n += 1
            total = factor * factor
            row.append((int(r / n), int(g / n), int(b / n), int(255 * n / total)) if n else (0, 0, 0, 0))
        rows.append(row)
    return rows


def write_png(path, rows):
    raw_bytes = b"".join(b"\x00" + b"".join(bytes(p) for p in row) for row in rows)

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    with open(path, "wb") as fh:
        fh.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", len(rows[0]), len(rows), 8, 6, 0, 0, 0)) +
                 chunk(b"IDAT", zlib.compress(raw_bytes, 9)) + chunk(b"IEND", b""))
    print("wrote", path)


def render(root):
    """The whole picture for the current options, at W x W."""
    mechanism()
    # Solve the scale so the parts, outline included, fit inside LIMIT around their centre, then render them there
    reach = REACH
    for _ in range(4):
        first = render_part(root, (0.0, 0.0), reach)[0]
        fill_pinholes(first)
        round_corners(first)
        finish(first)
        cx, cy, far = frame(first)
        need = (far / SS + 2) / LIMIT
        if abs(need - 1) < 0.01:
            break
        reach /= need
    part, depth, ident, upward, project, group_of = render_part(root, (W / 2 - cx, W / 2 - cy), reach)
    fill_pinholes(part)
    round_corners(part)
    contact_shadows(part, depth, ident)
    seams(part, depth, ident, group_of)
    gloss(part, upward)
    finish(part)
    return compose(part)


def main():
    """Writes icon.png and logo.png into the folder given, or build/logo."""
    out = sys.argv[1] if len(sys.argv) > 1 else "build/logo"
    os.makedirs(out, exist_ok=True)
    image = render(create_root(out))
    write_png(os.path.join(out, "icon.png"), downsample(image, SS))
    write_png(os.path.join(out, "logo.png"), downsample(image, SS * 2))


main()
