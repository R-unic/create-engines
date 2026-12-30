"""The film cut's title card (film_cut.py, the `title` line of film/cut.txt), over footage that runs on behind it, after
the reference trailer of docs/TRAILER.md: the title is put together as a machine. A bed plate rolls in on two flywheels,
the letters drop on to it and fire as cylinders do ("ENGINEER" in a V8's firing order, "ENGINE" in an inline six's),
"CREATE" slams down on top, parts of the mod pop up round it, and the version and the download sites come under it.
"""
import subprocess
import sys
import tempfile

import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage

import cards
import film_parts
import mcfont
from media import HERE, RATE, ffmpeg_command

SIZE = (1920, 1080)
FPS = 60
BLACK = (0, 0, 0)
SIX = (1, 5, 3, 6, 2, 4)
EIGHT = (1, 8, 4, 3, 6, 5, 7, 2)
BEAT = 60.0 / 96
STEP = BEAT / 4  # between one letter's firing and the next's
# Seconds into the card
ROLL, LAND = 0.15, 1.0  # the plate sets off, and is in its place
ENGINEER, ENGINE = 2 * BEAT, 4 * BEAT  # each word's first letter drops
HIT, PARTS = 6 * BEAT, 7 * BEAT  # "CREATE" slams down, the parts pop up
VERSION, STORES, NOTICE = 8 * BEAT, 9 * BEAT, 10 * BEAT
DROP = 0.16  # how long a letter falls
FADE = 0.45  # to black at the end
# Pixels
CREATE_WIDTH, CREATE_TOP = 580, 70
MARK_WIDTH, MARK_TOP = 1150, 205
PLATE = (1520, 232)
PLATE_MIDDLE = 465
WHEEL_AT = 710  # from the middle of the screen to a flywheel's
VERSION_Y, STORES_Y, NOTICE_Y = 640, 718, 892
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


def letters(width, top):
    """The wordmark's fourteen letters, "ENGINE" then "ENGINEER", left to right, as (picture, x, y) where each stands."""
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
        found.append((small.crop(box), (SIZE[0] - width) // 2 + box[0], top + box[1]))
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
    """How far a letter is kicked up, in pixels, while its word ticks over: each in its firing order, over and over."""
    if t < PARTS:
        return 0
    order, cylinder = (SIX, index + 1) if index < len(SIX) else (EIGHT, index - len(SIX) + 1)
    step = 2 * BEAT / len(order)
    since = (t - PARTS - order.index(cylinder) * step) % (2 * BEAT)
    return round(7 * np.exp(-since * 22))


def blat(pitch, seed):
    """One cylinder's firing: a thump falling to `pitch` Hz under a burst of dull noise."""
    rng = np.random.default_rng(seed)
    t = np.arange(int(0.3 * RATE)) / RATE
    tone = np.sin(2 * np.pi * np.cumsum(pitch * (1 + 1.4 * np.exp(-t * 45))) / RATE) * np.exp(-t * 17)
    burst = np.convolve(rng.standard_normal(len(t)), np.exp(-np.arange(90) / 22.0), mode="same")
    mono = tone + 0.6 * burst / np.abs(burst).max() * np.exp(-t * 28)
    mono *= np.minimum(1, t / 0.002)
    mono /= np.abs(mono).max()
    return np.stack([mono, mono], axis=1)


def sounds():
    """The card's own sounds, as (seconds into the card, stereo samples, gain)."""
    import sfx
    heard = [(LAND, sfx.impact(0.35), 0.4), (HIT, sfx.sting(), 0.65)]
    for i, at in enumerate(firings()):
        heard.append((at + DROP, blat(68 if i < len(SIX) else 54, i), 0.38))
    # The parts popping up, one after another
    for n, pitch in enumerate((150, 185, 230, 280)):
        heard.append((PARTS + n * STEP / 2, blat(pitch, 40 + n), 0.14))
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


def popped(since):
    """The size of something that springs up: past its own, then back to it."""
    if since <= 0:
        return 0.0
    u = min(1.0, since / 0.32)
    return 1 + 2.7 * (u - 1) ** 3 + 1.7 * (u - 1) ** 2


def smoke(frame, x, y, width, age, seed):
    """A puff of the game's kind of smoke, squares that rise, spread and thin out."""
    if not 0 <= age < 0.7:
        return
    rng = np.random.default_rng(seed)
    for _ in range(8):
        dx, speed, size = rng.uniform(0.05, 0.95), rng.uniform(40, 130), int(rng.integers(2, 6)) * 4
        left = int(x + dx * width + (dx - 0.5) * 110 * age)
        top = int(y - 10 - speed * age)
        grey = int(rng.integers(150, 225))
        alpha = int(170 * (1 - age / 0.7))
        frame.paste((grey, grey, grey), (left, top), Image.new("L", (size, size), alpha))


def sparks(frame, t):
    """Small warm motes drifting up round the title once the plate is down."""
    if t < LAND:
        return
    rng = np.random.default_rng(5)
    for n in range(70):
        x, speed, phase = rng.uniform(150, 1770), rng.uniform(25, 80), rng.uniform(0, 1)
        life = ((t - LAND) * speed / 420 + phase) % 1.0
        y = 700 - 460 * life
        size = 4 if n % 3 else 8
        alpha = int(200 * np.sin(np.pi * life) * min(1.0, (t - LAND) * 2))
        colour = (255, 214, 120) if n % 4 else (255, 255, 255)
        frame.paste(colour, (int(x + 18 * np.sin(t * 2 + n)), int(y)), Image.new("L", (size, size), alpha))


def twinkle(frame, x, y, age):
    """The spark at the plug: a cross of light that is gone at once."""
    if not 0 <= age < 0.14:
        return
    fade = 1 - age / 0.14
    for w, h in ((56, 8), (8, 56), (24, 24)):
        frame.paste((255, 246, 190), (x - w // 2, y - h // 2), Image.new("L", (w, h), int(255 * fade)))


def lettering(width, top):
    """The "CREATE" lettering on its own, cut to what it covers, with where that lies."""
    canvas = Image.new("RGBA", SIZE, (0, 0, 0, 0))
    cards.create_lettering.place(canvas, width, top)
    box = canvas.getbbox()
    return canvas.crop(box), box[0], box[1]


def shadowed(layer):
    return cards.soft_shadow(layer, reach=10, strength=130)[0]


def text_rows(sub):
    """The lines under the machine, as (seconds they come at, picture, middle's x, middle's y)."""
    said = words()
    middle = SIZE[0] // 2
    rows = [(VERSION, shadowed(mcfont.render(sub, 8, cards.WHITE)), middle, VERSION_Y)]
    sites = [s.strip() for s in said["outro_sub"].split("|")]
    pieces = [mcfont.render(sites[0], 8, STORE_COLOURS[0]), mcfont.render("/", 8, cards.GREY),
              mcfont.render(sites[1], 8, STORE_COLOURS[1])]
    gap = 40
    line = Image.new("RGBA", (sum(p.width for p in pieces) + 2 * gap, max(p.height for p in pieces)), (0, 0, 0, 0))
    x = 0
    for piece in pieces:
        line.alpha_composite(piece, (x, 0))
        x += piece.width + gap
    rows.append((STORES, shadowed(line), middle, STORES_Y))
    y = NOTICE_Y
    for text, colour in ((said["outro_notice"], cards.GREY), (said["ai_docs"], cards.GOLD)):
        for row in cards.wrapped(text, 3, SIZE[0] - 200):
            rows.append((NOTICE, shadowed(mcfont.render(row, 3, colour)), middle, y))
            y += 34
        y += 10
    return rows


def behind(frame, t):
    """The footage, going soft and dim as the card comes over it."""
    k = min(1.0, t / 0.6)
    soft = frame.resize((SIZE[0] // 4, SIZE[1] // 4), Image.BILINEAR).filter(ImageFilter.GaussianBlur(3))
    mixed = Image.blend(frame, soft.resize(SIZE, Image.BILINEAR), k)
    return Image.blend(mixed, Image.new("RGB", SIZE, BLACK), 0.45 * k)


class Card:
    """The card's pictures, made once, and the drawing of it at a moment over a frame of the footage."""

    def __init__(self, sub, work):
        textures = film_parts.create_textures(work)
        self.marks, self.times = letters(MARK_WIDTH, MARK_TOP), firings()
        self.hot = [Image.merge("RGBA", (*Image.new("RGB", p.size, (255, 250, 225)).split(), p.getchannel("A")))
                    for p, _, _ in self.marks]
        self.create, self.create_x, self.create_y = lettering(CREATE_WIDTH, CREATE_TOP)
        self.plate = film_parts.plate(*PLATE)
        self.wheel = film_parts.sticker(film_parts.part("cast_flywheel/disc", 0, 90, 640, textures), 8)
        self.cog = film_parts.sticker(film_parts.part("turbocharger/wheel", 0, 90, 480, textures), 6)
        piston = film_parts.part("cylinder/piston+cylinder/rod", 0, 0, 440, textures)
        self.piston = film_parts.sticker(piston).rotate(22, Image.NEAREST, expand=True)
        head = film_parts.part("cylinder_head/block_plug", 225, 24, 320, textures)
        self.head = film_parts.sticker(head).rotate(-14, Image.NEAREST, expand=True)
        self.rows = text_rows(sub)

    def draw(self, footage, t):
        frame = behind(footage, t)
        sparks(frame, t)
        # The plate's landing and the hit shake the whole card
        shake = sum(size * np.exp(-(t - at) * 10) for at, size in ((LAND, 8), (HIT, 16)) if t >= at)
        dx, dy = int(shake * np.sin(t * 91)), int(shake * np.cos(t * 77))
        middle = SIZE[0] // 2

        # The parts behind the plate spring up from it
        bob = round(12 * np.sin(2 * np.pi * (t - PARTS) / BEAT))
        centred(frame, self.piston, 330 + dx, 262 + dy + bob, popped(t - PARTS))
        centred(frame, self.head, 1600 + dx, 262 + dy, popped(t - PARTS - STEP / 2))
        since_spark = (t - PARTS - 0.4) % BEAT if t >= PARTS + 0.4 else -1
        twinkle(frame, 1590 + dx, 170 + dy, since_spark)

        # The plate rolls in on its flywheels, easing to rest
        if t >= ROLL:
            u = min(1.0, (t - ROLL) / (LAND - ROLL))
            away = round(-(SIZE[0] + 200) * (1 - u) ** 3)
            stamped(frame, self.plate, middle - PLATE[0] // 2 + away + dx, PLATE_MIDDLE - PLATE[1] // 2 + dy)
            # Turned as far as it has rolled, and ticking over from then on
            turn = -away / 150 * 57.3 - 80 * max(0.0, t - LAND)
            wheel = self.wheel.rotate(turn, Image.NEAREST)
            for side in (-1, 1):
                centred(frame, wheel, middle + side * WHEEL_AT + away + dx, PLATE_MIDDLE + dy)

        for n, side in enumerate((-1, 1)):
            cog = self.cog.rotate(side * 220 * t, Image.NEAREST)
            centred(frame, cog, middle + side * 815 + dx, 318 + dy, popped(t - PARTS - (2 + n) * STEP / 2))

        for i, (picture, x, y) in enumerate(self.marks):
            since = t - self.times[i]
            if since < 0:
                continue
            fall = max(0.0, 1 - since / DROP)
            landed = since - DROP
            kick = round(16 * np.exp(-landed * 18) * np.sin(landed * 34)) if landed > 0 else 0
            lift = y + dy - round(240 * fall ** 1.5) + kick - idle(i, t)
            grow = 1 + 0.45 * fall
            stamped(frame, picture, x + dx, lift, grow, min(1.0, since / 0.05))
            if landed >= 0:
                stamped(frame, self.hot[i], x + dx, lift, alpha=float(np.exp(-landed * 12)))
        for i, (picture, x, y) in enumerate(self.marks):
            smoke(frame, x, y + picture.height // 3, picture.width, t - self.times[i] - DROP, i)

        if t >= HIT - 0.13:
            drop = min(1.0, (t - HIT + 0.13) / 0.13)
            stamped(frame, self.create, self.create_x + dx, self.create_y + dy, 1 + 0.8 * (1 - drop) ** 2, drop)

        for at, picture, x, y in self.rows:
            if t >= at:
                came = min(1.0, (t - at) / 0.22)
                centred(frame, picture, x + dx, y + dy + round(20 * (1 - came) ** 2), alpha=came)

        if HIT <= t < HIT + 0.35:
            frame = Image.blend(frame, Image.new("RGB", SIZE, (255, 244, 214)), 0.6 * (1 - (t - HIT) / 0.35))
        return frame


def render(ffmpeg, raw, start, seconds, sub, out):
    """Writes the card as `seconds` of video, over `raw` from `start` on, with `sub` as the version line."""
    size = SIZE[0] * SIZE[1] * 3
    with tempfile.TemporaryDirectory(prefix="film_title_") as work:
        card = Card(sub, work)
    source = subprocess.Popen(ffmpeg_command(ffmpeg, "-ss", f"{start:.3f}", "-i", str(raw), "-t", f"{seconds:.3f}", "-vf",
                                             f"fps={FPS},scale={SIZE[0]}:{SIZE[1]}", "-an", "-f", "rawvideo", "-pix_fmt",
                                             "rgb24", "-"), stdout=subprocess.PIPE)
    sink = subprocess.Popen(ffmpeg_command(ffmpeg, "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{SIZE[0]}x{SIZE[1]}", "-r",
                                           str(FPS), "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "18",
                                           "-pix_fmt", "yuv420p", str(out)), stdin=subprocess.PIPE)
    footage = None
    for number in range(round(seconds * FPS)):
        t = number / FPS
        read = source.stdout.read(size)
        if len(read) == size:
            footage = Image.frombytes("RGB", SIZE, read)
        if footage is None:
            sys.exit(f"no footage behind the title card at {start:.2f} s of the take")
        frame = card.draw(footage, t)
        if t > seconds - FADE:
            frame = Image.blend(frame, Image.new("RGB", SIZE, BLACK), min(1.0, (t - seconds + FADE) / (FADE - 0.05)))
        sink.stdin.write(frame.tobytes())
    sink.stdin.close()
    source.stdout.close()
    source.wait()
    if sink.wait() != 0:
        sys.exit("ffmpeg could not write the title card")
