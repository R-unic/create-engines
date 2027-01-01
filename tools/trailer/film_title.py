"""The film cut's title card (film_cut.py, the `title` line of film/cut.txt), over footage that runs on behind it, after
the reference trailer of docs/TRAILER.md: the title is put together as a machine. A bed of engine casings rolls in on two
flywheels, the letters drop on to it as cylinders fire ("ENGINEER" in a V8's firing order, "ENGINE" in an inline six's) and
"CREATE" slams down on top. A cylinder is then built on each flywheel's crank (film_engine.py), and as the version comes up the
two of them catch and run, a turn to the beat, with the letters kicking in time. The works' cat looks over the end of
"ENGINEER", hops up beside it, watches a piston go up and down, and then looks at you. Nothing on it flashes white (the author,
2026-12-29): what is hot glows orange and cools.
"""
import subprocess
import sys
import tempfile
from collections import deque
from concurrent.futures import ThreadPoolExecutor
from functools import lru_cache

import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

import band
import cards
import film_cat
import film_engine
import film_parts
import mcfont
from film_look import ENCODE, TO_YUV, fitted, grade
from media import HERE, RATE, ffmpeg_command

SIZE = (1920, 1080)
FPS = 60
BLACK = (0, 0, 0)
SIX = (1, 5, 3, 6, 2, 4)
EIGHT = (1, 8, 4, 3, 6, 5, 7, 2)
BEAT = 60.0 / 96
STEP = BEAT / 4  # between one letter's firing and the next's
# Seconds into the card
ROLL, LAND = 0.15, 1.0  # the bed sets off, and is in its place
ENGINEER, ENGINE = 2 * BEAT, 4 * BEAT  # each word's first letter drops
HIT, PARTS = 6 * BEAT, 7 * BEAT  # "CREATE" slams down, the first part of the cylinders is in its place
VERSION, STORES, NOTICE = 8 * BEAT, 9 * BEAT, 10 * BEAT
REST = 60  # degrees past top dead centre the cranks stand at before they run
# The cylinders start to turn, and run at full speed; as long apart as brings them to the top on every beat from then on
CATCH, CAUGHT = VERSION, VERSION + 2 * (1 + REST / 360) * BEAT
PEEK, HOP, TURNS = 8.4 * BEAT, 10.5 * BEAT, 14.5 * BEAT  # the cat looks over the letters, hops up, looks round at the viewer
HOPS = 0.42  # how long it is in the air
DROP = 0.16  # how long a letter falls
PART_DROP = 0.24  # how long a part of a cylinder falls
COOL = 0.7  # how long a letter glows from its landing
FADE = 0.75  # to black at the end
SHUTTER = 1 / 100  # how long each frame is exposed, so what moves fast is blurred
TURN = 360 / BEAT  # degrees a second the cranks run at
# Pixels
CREATE_WIDTH, CREATE_TOP = 580, 45
MARK_WIDTH, MARK_TOP = 1150, 215
BLOCKS, BLOCK_SCALE = 6, 12.8  # the bed: engine casings in a row, and pixels to a sixteenth of one
PLATE_MIDDLE = 488
SHAFT_AT, SHAFT_Y = 768, 566  # the cylinders' crankshafts: from the middle of the screen, and down it
VERSION_Y, STORES_Y, NOTICE_Y = 697, 790, 910
STORE_COLOURS = ((27, 217, 106), (241, 100, 54))  # Modrinth's and CurseForge's own


def words():
    """The lines of captions.txt the card shows, so they are written once."""
    wanted = ("outro_sub", "outro_notice", "ai_docs")
    found = {}
    for line in (HERE / "captions.txt").read_text(encoding="utf-8").splitlines():
        key, colon, value = line.partition(":")
        if colon and key in wanted:
            found[key] = value.strip()
    missing = [key for key in wanted if key not in found]
    if missing:
        sys.exit(f"captions.txt has no {', '.join(missing)} line for the title card")
    return found


def letters(width, top, across=SIZE[0]):
    """The wordmark's fourteen letters, "ENGINE" then "ENGINEER", left to right, as (picture, x, y) where each stands in a
    picture `across` wide."""
    mark = np.array(Image.open(cards.WORDMARK).convert("RGBA"))
    # A letter's face is its gold; the dark outline round it goes to the face it is nearest
    face = (mark[:, :, 3] > 128) & (mark[:, :, 0] > 120) & (mark[:, :, 1] > 50)
    labels, count = ndimage.label(face)
    big = [i for i in range(1, count + 1) if np.sum(labels == i) > 3000]
    if len(big) != len(SIX) + len(EIGHT):
        sys.exit(f"the wordmark splits into {len(big)} letters, not the {len(SIX) + len(EIGHT)} of its two words")
    kept = np.where(np.isin(labels, big), labels, 0)
    _, (rows, columns) = ndimage.distance_transform_edt(kept == 0, return_indices=True)
    owner = kept[rows, columns]
    centres = {i: ndimage.center_of_mass(kept == i) for i in big}
    order = sorted(big, key=lambda i: (centres[i][0] > mark.shape[0] / 2, centres[i][1]))
    height = round(mark.shape[0] * width / mark.shape[1])
    found = []
    for i in order:
        alone = mark.copy()
        alone[:, :, 3] = np.where(owner == i, mark[:, :, 3], 0)
        small = Image.fromarray(alone, "RGBA").resize((width, height), Image.LANCZOS)
        box = small.getchannel("A").point(lambda a: 255 if a > 8 else 0).getbbox()
        found.append((small.crop(box), (across - width) // 2 + box[0], top + box[1]))
    return found


def firings():
    """When each of the fourteen letters drops, in the order of `letters`."""
    times = [0.0] * (len(SIX) + len(EIGHT))
    for n, cylinder in enumerate(SIX):
        times[cylinder - 1] = ENGINE + n * STEP
    for n, cylinder in enumerate(EIGHT):
        times[len(SIX) + cylinder - 1] = ENGINEER + n * STEP
    return times


def idle(index, t):
    """How far a letter is kicked up, in pixels, once the cylinders run: each in its word's firing order, over and over."""
    begins = CATCH + 2 * BEAT
    if t < begins:
        return 0
    order, cylinder = (SIX, index + 1) if index < len(SIX) else (EIGHT, index - len(SIX) + 1)
    step = 2 * BEAT / len(order)
    since = (t - begins - order.index(cylinder) * step) % (2 * BEAT)
    if t - begins < order.index(cylinder) * step:
        return 0
    return 7 * np.exp(-since * 16) * min(1.0, since / 0.03)


def settle(since, size, rate=9.0, swing=30.0):
    """How far something heavy has sunk, in pixels, `since` seconds after a blow of `size` pixels: down, back and still."""
    return size * np.exp(-since * rate) * np.sin(since * swing) if since > 0 else 0.0


def rolling(t):
    """How much of their way the flywheels still have to roll: 1 as they set off, 0 once in place."""
    return (1 - min(1.0, max(0.0, (t - ROLL) / (LAND - ROLL)))) ** 3


def crank(t, rolled=None):
    """Degrees the cranks have turned: with their flywheels along the ground, then still, then running. `rolled` is what the
    rolling has yet to turn them back, for flywheels that come another way than from the left across the wide card."""
    if rolled is None:
        rolled = -np.degrees((SIZE[0] + 200) * rolling(t) / film_engine.WHEEL_RADIUS)
    ramp = CAUGHT - CATCH
    since = max(0.0, t - CATCH)
    ran = TURN * (since ** 2 / (2 * ramp) if since < ramp else since - ramp / 2)
    return rolled + ran + REST


def pose(side, t, at=None):
    """How a side's cylinder stands at a moment (film_engine.py), with its crank `at` if not where crank() has it."""
    lift = []
    for n in range(len(film_engine.FALLING)):
        ahead = (PARTS + n * STEP - t) / PART_DROP
        lift.append(None if ahead > 1 else round(film_engine.FROM * max(0.0, ahead) * (2 - max(0.0, ahead)), 2))
    at = crank(t) if at is None else at
    # Each fires every second turn, as four-strokes do, and the two of them by turns: the right one first
    burnt = at - (720 if side < 0 else 360)
    fire = float(np.exp(-(burnt % 720) / 110)) if burnt >= 0 else 0.0
    return film_engine.Pose(round(at % 720, 1) % 720, tuple(lift), round(fire, 2) if fire > 0.02 else 0.0)


def cat(t):
    """The cat at a moment: how far under its place it is in pixels, and how it looks (film_cat.py); None while it is hidden."""
    if t < PEEK:
        return None
    hidden, peeking = 190.0, 68.0
    tail = 24 * np.sin((t - PEEK) * 2.3)
    if t < HOP:
        up = smoothstep((t - PEEK) / 0.28)
        # A look along the letters and one at the engine, then down to spring
        yaw = -62 * smoothstep((t - PEEK - 0.35) / 0.14) + 70 * smoothstep((t - PEEK - 0.8) / 0.14)
        down = hidden + (peeking - hidden) * up + 26 * smoothstep((t - HOP + 0.18) / 0.16)
        return down, film_cat.Look(round(yaw / 2) * 2, 0, 0)
    since = t - HOP
    if since < HOPS:
        u = since / HOPS
        return (peeking + 26) * (1 - u) - 4 * 78 * u * (1 - u), film_cat.Look(8, 14 - round(14 * u), 0)
    watches = 1 - smoothstep((t - TURNS) / 0.16)
    # Its nose goes up and down with the piston it is watching
    nod = 6 + 15 * np.cos(np.radians(crank(t)))
    look = film_cat.Look(round(-44 + 58 * watches), round(nod * watches / 2) * 2, round(tail / 3) * 3)
    return settle(since - HOPS, 11, 11, 26), look


def sounds():
    """The card's own sounds, as (seconds into the card, stereo samples, gain). All are the score's recordings of real drums
    and an anvil (samples.py): made from sines and noise they sounded made up (the author, 2026-12-30). The letters are a
    fill on the toms, in their words' firing orders, each a little off the grid and no two as hard."""
    kit = band.Kit()
    anvil = band.Shots("percussion", r"Anvil_Hit[123]_(?P<layer>v[23])_rr\d_Mid\.wav")
    rng = np.random.default_rng(12)

    def peaked(sound):
        return sound / max(1e-9, float(np.abs(sound).max()))

    def loosely(at):
        return at + rng.uniform(-0.008, 0.008)

    heard = [(LAND, peaked(kit.hit("tom_low", 0.9)), 0.45), (LAND, peaked(kit.hit("kick", 0.8)), 0.4)]
    for i, at in enumerate(firings()):
        drum = "tom_high" if i < len(SIX) else "tom_low"
        first = at in (ENGINE, ENGINEER)
        velocity = 0.8 if first else rng.uniform(0.4, 0.65)
        heard.append((loosely(at + DROP), peaked(kit.hit(drum, velocity)), 0.34 if first else rng.uniform(0.2, 0.3)))
    # The cylinders' parts set on one another, metal on metal
    for n, gain in enumerate((0.13, 0.1, 0.16)):
        heard.append((loosely(PARTS + n * STEP), peaked(anvil.hit(0.3 + 0.2 * n)), gain))
    # Under the music this is left out (film_cut.py): the band plays its own as "CREATE" lands
    heard += [(HIT, peaked(kit.hit("crash", 0.9)), 0.4), (HIT, peaked(kit.hit("kick", 1.0)), 0.55)]
    return heard


def stamped(frame, layer, x, y, scale=1.0, alpha=1.0):
    """Draws `layer` with its middle where it would be at (x, y), grown by `scale` and faded to `alpha`."""
    if alpha <= 0 or scale <= 0.02:
        return
    if scale != 1.0:
        grown = layer.resize((max(1, round(layer.width * scale)), max(1, round(layer.height * scale))), Image.BILINEAR)
        x, y = x - (grown.width - layer.width) // 2, y - (grown.height - layer.height) // 2
        layer = grown
    mask = layer.getchannel("A")
    if alpha < 1:
        mask = mask.point(lambda a: int(a * alpha))
    frame.paste(layer.convert("RGB"), (int(x), int(y)), mask)


def centred(frame, layer, x, y, scale=1.0, alpha=1.0):
    """Draws `layer` with its middle at (x, y)."""
    stamped(frame, layer, x - layer.width // 2, y - layer.height // 2, scale, alpha)


@lru_cache(maxsize=None)
def puff(size):
    """A round, soft-edged spot of `size` pixels, full in the middle."""
    y, x = np.mgrid[0:size, 0:size]
    away = np.hypot(x - (size - 1) / 2, y - (size - 1) / 2) / (size / 2)
    return Image.fromarray((np.clip(1 - away, 0, 1) ** 0.8 * 255).astype(np.uint8), "L")


def smoke(frame, x, y, width, age, seed):
    """A puff of smoke that rises, swells and thins out."""
    if not 0 <= age < 0.7:
        return
    rng = np.random.default_rng(seed)
    left_over = 1 - age / 0.7
    for _ in range(6):
        dx, speed, size = rng.uniform(0.05, 0.95), rng.uniform(40, 120), int(rng.integers(5, 10)) * 4
        size = round(size * (1 + 1.2 * age))
        left = int(x + dx * width + (dx - 0.5) * 100 * age - size / 2)
        top = int(y - 10 - speed * age - size / 2)
        grey = int(rng.integers(105, 150))
        mask = puff(size).point(lambda a: int(a * 0.42 * left_over))
        frame.paste((grey, grey - 4, grey - 8), (left, top), mask)


def embers(frame, t, within=(150, 1770, 760, 520)):
    """Small motes of amber drifting up round the title once the bed is down: `within` is their left and right, where they
    start from and how far they rise."""
    if t < LAND:
        return
    rng = np.random.default_rng(5)
    left, right, low, rise = within
    for n in range(70):
        x, speed, phase = rng.uniform(left, right), rng.uniform(25, 80), rng.uniform(0, 1)
        life = ((t - LAND) * speed / 420 + phase) % 1.0
        y = low - rise * life
        size = 4 if n % 3 else 8
        alpha = int(150 * np.sin(np.pi * life) * min(1.0, (t - LAND) * 2))
        colour = (255, 176, 74) if n % 4 else (232, 112, 40)
        frame.paste(colour, (int(x + 18 * np.sin(t * 2 + n)), int(y)), Image.new("L", (size, size), alpha))


def heated(picture, heat):
    """A letter as it is when hot: dull orange, darker than its own gold, so it brightens as it cools and never flashes."""
    pixels = np.array(picture, dtype=np.float32)
    pixels[:, :, :3] *= 1 - heat * (1 - np.array((0.95, 0.50, 0.26), dtype=np.float32))
    return Image.fromarray(pixels.astype(np.uint8), "RGBA")


def shade_under(picture, reach=9, strength=150):
    """The soft shadow a letter throws on what is behind it, and how far it reaches past the letter."""
    pad = 2 * reach
    mask = Image.new("L", (picture.width + 2 * pad, picture.height + 2 * pad), 0)
    mask.paste(picture.getchannel("A").point(lambda a: a * strength // 255), (pad, pad))
    shade = Image.new("RGBA", mask.size, (0, 0, 0, 0))
    shade.putalpha(mask.filter(ImageFilter.GaussianBlur(reach)))
    return shade, pad


def lettering(width, top, size=SIZE):
    """The "CREATE" lettering on its own, cut to what it covers, with where that lies in a picture of `size`."""
    canvas = Image.new("RGBA", size, (0, 0, 0, 0))
    cards.create_lettering.place(canvas, width, top)
    box = canvas.getbbox()
    return canvas.crop(box), box[0], box[1]


def shadowed(layer):
    return cards.soft_shadow(layer, reach=10, strength=130)[0]


def ruled(picture, length=150, gap=44):
    """`picture` between two short gold rules, as the captions have under their headings."""
    canvas = Image.new("RGBA", (picture.width + 2 * (length + gap), picture.height), (0, 0, 0, 0))
    canvas.alpha_composite(picture, (length + gap, 0))
    draw = ImageDraw.Draw(canvas)
    middle = picture.height // 2 - 4  # the letters' middle: below them are the tails' row and the shadow
    for left in (0, canvas.width - length):
        draw.rectangle((left, middle - 3, left + length - 1, middle + 2), fill=(*cards.GOLD, 255))
    return canvas


def balanced(text, scale, width):
    """`text` in as few lines as fit `width`, and those as even as can be, so no word is left on a line of its own."""
    rows = cards.wrapped(text, scale, width)
    while True:
        width -= 20
        narrower = cards.wrapped(text, scale, width)
        if len(narrower) > len(rows) or max(mcfont.width(row) * scale for row in narrower) > width:
            return rows
        rows = narrower


def text_rows(sub):
    """The lines under the machine, as (seconds they come at, picture, middle's x, middle's y)."""
    said = words()
    middle = SIZE[0] // 2
    rows = [(VERSION, shadowed(ruled(mcfont.render(sub, 8, cards.WHITE))), middle, VERSION_Y)]
    sites = [s.strip() for s in said["outro_sub"].split("|")]
    pieces = [mcfont.render(site, 5, colour) for site, colour in zip(sites, STORE_COLOURS)]
    gap, dot = 34, 10
    line = Image.new("RGBA", (sum(p.width for p in pieces) + 2 * gap + dot, max(p.height for p in pieces)), (0, 0, 0, 0))
    line.alpha_composite(pieces[0], (0, 0))
    left = pieces[0].width + gap
    ImageDraw.Draw(line).rectangle((left, 14, left + dot - 1, 14 + dot - 1), fill=(*cards.GREY, 255))
    line.alpha_composite(pieces[1], (left + dot + gap, 0))
    rows.append((STORES, shadowed(line), middle, STORES_Y))
    y = NOTICE_Y
    for text, colour in ((said["outro_notice"], cards.GREY), (said["ai_docs"], cards.GOLD)):
        for row in balanced(text, 3, SIZE[0] - 440):
            rows.append((NOTICE, shadowed(mcfont.render(row, 3, colour)), middle, y))
            y += 36
        y += 14
    return rows


def smoothstep(u):
    u = min(1.0, max(0.0, u))
    return u * u * (3 - 2 * u)


def vignette(size=SIZE, middle=(960, 440), reach=(1150, 700)):
    """How much of the footage is left where: a pool of warm light behind the title, dark at the edges."""
    y, x = np.mgrid[0:size[1] // 4, 0:size[0] // 4]
    away = np.hypot((x * 4 - middle[0]) / reach[0], (y * 4 - middle[1]) / reach[1])
    left = np.clip(0.62 - 0.42 * away ** 1.6, 0.16, 1)[:, :, None]
    glow = np.exp(-(away * 1.9) ** 2)[:, :, None] * np.array((34, 17, 5))
    return left.astype(np.float32), glow.astype(np.float32)


def behind(frame, t, pool):
    """The footage, going soft and dim as the card comes over it, and pushed in a little by the blow of "CREATE"."""
    k = smoothstep(t / 0.8)
    size = frame.size
    small = frame.resize((size[0] // 4, size[1] // 4), Image.BILINEAR).filter(ImageFilter.GaussianBlur(3 * k))
    push = 1 + 0.05 * k + (0.035 * (1 - np.exp(-(t - HIT) * 9)) if t > HIT else 0)
    w, h = small.width / push, small.height / push
    small = small.resize(small.size, Image.BILINEAR, box=((small.width - w) / 2, (small.height - h) / 2,
                                                         (small.width + w) / 2, (small.height + h) / 2))
    left, glow = pool
    lit = np.array(small, dtype=np.float32) * (1 - k * (1 - left)) + glow * smoothstep((t - LAND) / 2)
    soft = Image.fromarray(np.clip(lit, 0, 255).astype(np.uint8)).resize(size, Image.BICUBIC)
    return soft if k >= 1 else Image.blend(frame, soft, k)


class Card:
    """The card's pictures, made once, and the drawing of it at a moment over a frame of the footage. This is the film's wide
    card; the teaser's tall one (film_title_tall.py) lays the same machine out otherwise, by these names and methods."""

    size = SIZE
    mark_width, mark_top = MARK_WIDTH, MARK_TOP
    create_width, create_top = CREATE_WIDTH, CREATE_TOP
    block_scale, plate_middle = BLOCK_SCALE, PLATE_MIDDLE
    engine_scale, shaft_at, shaft_y = 1.0, SHAFT_AT, SHAFT_Y  # the cylinders: their size, and their shafts' places
    motes = (150, 1770, 760, 520)
    light = (960, 440), (1150, 700)

    def __init__(self, sub, work, seconds):
        textures = film_parts.create_textures(work)
        self.times = firings()
        self.marks = []
        for picture, x, y in letters(self.mark_width, self.mark_top, self.size[0]):
            hot = [picture] + [heated(picture, n / 12) for n in range(1, 13)]
            self.marks.append((hot, *shade_under(picture), x, y))
        self.create, self.create_x, self.create_y = lettering(self.create_width, self.create_top, self.size)
        self.create_shade, self.create_pad = shade_under(self.create, 12)
        self.plate = film_parts.plate(BLOCKS, self.block_scale, film_engine.PITCH, textures)
        self.textures = textures
        # Where it sits: on the bed behind the last letter, beside the shorter word's end
        (e, *_, ex, _), (r, *_, rx, _) = self.marks[len(SIX) - 1], self.marks[-1]
        self.perch = (ex + e[0].width + rx + r[0].width) // 2 - 4, self.plate_middle - self.plate.height // 2 + 3
        self.sat(film_cat.Look(0, 0, 0))  # read its coat while the textures are still there
        self.rows = self.lines(sub)
        self.pool = vignette(self.size, *self.light)
        moments = [number / FPS for number in range(round(seconds * FPS))]
        self.engines = film_engine.pictures([job for t in moments for job in self.jobs(t)], textures)

    @staticmethod
    def lines(sub):
        return text_rows(sub)

    @staticmethod
    def clock(t):
        """Where in the card's own time, which the constants above are in, the moment `t` seconds into it lies."""
        return t

    def stands(self, side, t):
        """A side's cylinder at the card's time `t`."""
        return pose(side, t)

    @staticmethod
    def exposed(t):
        """The moments a frame is the mean of."""
        return [t + n * SHUTTER / film_engine.SAMPLES for n in range(film_engine.SAMPLES)]

    def jobs(self, t):
        """The four pictures of the cylinders a frame needs: each side's own, then each side's flywheel."""
        stood = {side: [self.stands(side, self.clock(at)) for at in self.exposed(t)] for side in (-1, 1)}
        return [(side, wheel, tuple(map(self.wheel_only, stood[side]) if wheel else stood[side]))
                for wheel in (False, True) for side in (-1, 1)]

    @staticmethod
    def wheel_only(stands):
        # A flywheel looks the same after a turn, and has no part in the rest
        return film_engine.Pose(round(stands.crank % 360, 1) % 360, (None,) * len(film_engine.FALLING), 0.0)

    @lru_cache(maxsize=None)
    def sat(self, look):
        return film_cat.picture(look, self.textures)

    def draw(self, footage, t):
        """The frame `t` seconds into the card. Until the cylinders run it is the mean of a few moments, so all that falls and
        shakes is blurred; after that only they move fast, and their own pictures are."""
        now = self.clock(t)
        ground = behind(footage, now, self.pool)
        embers(ground, now, self.motes)
        engines = [self.sized(job) for job in self.jobs(t)]
        moments = [self.clock(at) for at in self.exposed(t)] if ROLL <= now < CAUGHT else [now]
        if len(moments) == 1:
            return self.over(ground, now, engines)
        summed = sum(np.asarray(self.over(ground.copy(), at, engines), dtype=np.float32) for at in moments)
        return Image.fromarray((summed / len(moments) + 0.5).astype(np.uint8))

    def sized(self, job):
        """A cylinder's picture at the card's size."""
        return self.engines[job]

    def places(self, t, dx, dy):
        """Where the left and the right cylinder's pictures lie: rolling in together from the left."""
        u = min(1.0, (t - ROLL) / (LAND - ROLL))
        away = -(self.size[0] + 200) * (1 - u) ** 3
        return [self.corner(self.size[0] // 2 + side * self.shaft_at + away + dx, self.shaft_y + dy) for side in (-1, 1)]

    def corner(self, x, y):
        """A cylinder picture's top left, for its crankshaft at (x, y)."""
        return x - film_engine.SHAFT[0] * self.engine_scale, y - film_engine.SHAFT[1] * self.engine_scale

    def over(self, frame, t, engines):
        """Draws the machine and the words as they are at the card's time `t`."""
        if t < ROLL:
            return frame
        middle = self.size[0] // 2
        # The landing and the blow shake the card, and it sinks under whatever lands on it
        shake = sum(size * np.exp(-(t - at) * 11) for at, size in ((LAND, 5), (HIT, 10)) if t >= at)
        dx = shake * np.sin(t * 83)
        sunk = settle(t - LAND, 9) + settle(t - HIT, 16)
        sunk += sum(settle(t - at - DROP, 2.6, 14, 40) for at in self.times)
        sunk += sum(settle(t - PARTS - n * STEP, 5, 14, 40) for n in range(len(film_engine.FALLING)))
        # Running, it trembles
        if t > CATCH:
            sunk += 1.6 * smoothstep((t - CATCH) / (CAUGHT - CATCH)) * np.sin(2 * np.pi * 4 * t / BEAT)
        u = min(1.0, (t - ROLL) / (LAND - ROLL))
        away = -(self.size[0] + 200) * (1 - u) ** 3
        dy = sunk + shake * 0.6 * np.cos(t * 71)

        # Each side's cylinder behind the bed's end, then the bed, then the flywheels before it
        places = self.places(t, dx, dy)
        for picture, (x, y) in zip(engines[:2], places):
            stamped(frame, picture, x, y)
        if t < HOP + HOPS / 2:
            self.cat(frame, t, dx, dy)
        centred(frame, self.plate, middle + away + dx, self.plate_middle + dy)
        if t >= HOP + HOPS / 2:
            self.cat(frame, t, dx, dy)
        for picture, (x, y) in zip(engines[2:], places):
            stamped(frame, picture, x, y)
        self.exhaust(frame, t, places)

        for i, (hot, shade, pad, x, y) in enumerate(self.marks):
            since = t - self.times[i]
            if since < 0:
                continue
            fall = max(0.0, 1 - since / DROP)
            landed = since - DROP
            # The blow of "CREATE" runs out from the middle through the letters under it
            hop = settle(t - HIT - abs(x + hot[0].width / 2 - middle) / 5000, 13, 10, 26)
            down = y + dy - 420 * fall ** 1.3 + settle(landed, 9, 16, 36) - hop - idle(i, t)
            seen = min(1.0, since / 0.06)
            stamped(frame, shade, x + dx - pad + 5, y + dy - pad + 9, alpha=seen * (1 - fall) ** 2)
            heat = 1.0 if landed < 0 else (1 - min(1.0, landed / COOL)) ** 1.5
            stamped(frame, hot[round(12 * heat)], x + dx, down, 1 + 0.12 * fall, seen)
        for i, (hot, _, _, x, y) in enumerate(self.marks):
            smoke(frame, x, y + hot[0].height * 0.92, hot[0].width, t - self.times[i] - DROP, i)

        if t >= HIT - 0.15:
            u = min(1.0, (t - HIT + 0.15) / 0.15)
            down = self.create_y + dy - 260 * (1 - u ** 2)
            stamped(frame, self.create_shade, self.create_x - self.create_pad + dx + 5, self.create_y - self.create_pad + dy + 9,
                    alpha=u ** 3)
            stamped(frame, self.create, self.create_x + dx, down, 1 + 0.35 * (1 - u ** 2), min(1.0, u * 2.5))
            for n in range(3):
                smoke(frame, self.create_x - 40, self.create_y + self.create.height - 6, self.create.width + 80, t - HIT, 90 + n)

        for at, picture, x, y in self.rows:
            if t >= at:
                came = min(1.0, (t - at) / 0.35)
                centred(frame, picture, x + dx * 0.5, y + 26 * (1 - came) ** 3, alpha=smoothstep(came))
        return frame

    def cat(self, frame, t, dx, dy):
        """The cat: behind the bed until it is over it, then on it."""
        seen = cat(t)
        if seen:
            stamped(frame, self.sat(seen[1]), self.perch[0] + dx - film_cat.FEET[0], self.perch[1] + dy + seen[0] - film_cat.FEET[1])

    def exhaust(self, frame, t, places):
        """A puff from the outer side of each head as it fires."""
        k = self.engine_scale
        for (x, y), side in zip(places, (-1, 1)):
            for n in range(2, 9):
                # On the beat from when they have caught, the right one on even beats and the left on odd
                if (n % 2 == 0) == (side > 0):
                    smoke(frame, x + (film_engine.SHAFT[0] + side * 120) * k - 25 * k, y + 120 * k, 50 * k, t - CATCH - n * BEAT,
                          200 + n)


def record(ffmpeg, card, footage, seconds, out, finish, fade=0.0):
    """Writes `seconds` of `card` as video, over the frames ffmpeg makes of the `footage` arguments (which end in the picture to
    take), through the filters `finish`, going to black over its last `fade` seconds."""
    size = card.size
    source = subprocess.Popen(ffmpeg_command(ffmpeg, *footage, "-f", "rawvideo", "-pix_fmt", "rgb24", "-"),
                              stdout=subprocess.PIPE)
    sink = subprocess.Popen(ffmpeg_command(ffmpeg, "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{size[0]}x{size[1]}", "-r",
                                           str(FPS), "-i", "-", "-vf", finish, *ENCODE, str(out)), stdin=subprocess.PIPE)

    def finished(number, picture):
        t = number / FPS
        frame = card.draw(picture, t)
        if fade and t > seconds - fade:
            frame = Image.blend(frame, Image.new("RGB", size, BLACK), smoothstep((t - seconds + fade) / (fade - 0.03)))
        return frame.tobytes()

    # Drawn a few at a time and written in order: the drawing is nearly all in libraries that let other threads run
    with ThreadPoolExecutor(film_engine.WORKERS) as threads:
        waiting = deque()
        picture = None
        for number in range(round(seconds * FPS)):
            read = source.stdout.read(size[0] * size[1] * 3)
            if len(read) == size[0] * size[1] * 3:
                picture = Image.frombytes("RGB", size, read)
            if picture is None:
                sys.exit("no footage behind the title card")
            waiting.append(threads.submit(finished, number, picture))
            if len(waiting) >= 3 * film_engine.WORKERS:
                sink.stdin.write(waiting.popleft().result())
        while waiting:
            sink.stdin.write(waiting.popleft().result())
    sink.stdin.close()
    source.stdout.read()  # any frame or two to spare, so that ffmpeg ends without complaint
    source.stdout.close()
    source.wait()
    if sink.wait() != 0:
        sys.exit("ffmpeg could not write the title card")


def render(ffmpeg, raw, start, seconds, sub, out, lift=1.0):
    """Writes the card as `seconds` of video, over `raw` from `start` on, graded with `lift` (film_look.py), with `sub` as the
    version line."""
    with tempfile.TemporaryDirectory(prefix="film_title_") as work:
        card = Card(sub, work, seconds)
    record(ffmpeg, card, ("-ss", f"{start:.3f}", "-i", str(raw), "-t", f"{seconds:.3f}", "-filter_complex",
                          f"[0:v]{fitted()}[f];{grade('f', 'g', lift)}", "-map", "[g]"), seconds, out, TO_YUV, FADE)
