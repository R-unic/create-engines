"""The vertical teaser's end card (film_teaser.py): the film's title machine (film_title.py) laid out 9:16. The bed slides in
under "CREATE" and the letters drop on to it, the two cylinders stand under the title, their flywheels rolling in from either
side, with the version and the download sites between them, and under those the AI notice and the arrow to the full trailer.
The cat does what it does on the wide card. Until the cylinders catch, the card runs at twice the film's pace, as a teaser
has no time to spare; that keeps each blow on a beat of the music.
"""
import tempfile

import numpy as np

import cards
import film_engine
import film_title as title
import mcfont
from film_look import TO_YUV
from render import POINTER_BOB, POINTER_X

SIZE = (1080, 1920)
QUICK = title.CATCH  # up to here in the card's time it runs at twice the pace
ROLL_FROM = 450  # pixels outside its place each flywheel sets off from
VERSION_Y, OUT_NOW_Y, STORES_Y, NOTICE_Y = 650, 755, 845, 978
NOTICE_SCALE, NOTICE_ROW = 4, 40  # four screen pixels to a font pixel is the least that reads on a phone
POINTER_AT = title.STORES  # the card's time the arrow comes at


def clock(t):
    """The card's time `t` seconds into the end piece."""
    return 2 * t if t < QUICK / 2 else t + QUICK / 2


def unclock(at):
    """How far into the end piece the card's time `at` is."""
    return at / 2 if at < QUICK else at - QUICK / 2


SHORTEST = unclock(title.TURNS) + 0.8  # long enough for the cat to look round and be seen to


def sounds(music):
    """The card's own sounds, as (seconds into the end piece, stereo samples, gain). Under the music its crash is left out."""
    return [(unclock(at), sound, gain) for at, sound, gain in title.sounds() if not (music and at == title.HIT)]


class TallCard(title.Card):
    size = SIZE
    mark_width, mark_top = 900, 230
    create_width, create_top = 560, 80
    block_scale, plate_middle = 10.0, 444
    engine_scale, shaft_at, shaft_y = 0.61, 350, 870
    motes = (90, 990, 960, 700)
    light = (540, 590), (760, 950)

    def __init__(self, sub, pointer, work, seconds):
        self.shrunk = {}
        path = f"{work}/pointer.png"
        cards.pointer(pointer, path)
        with title.Image.open(path) as picture:
            self.arrow = picture.convert("RGBA")
        super().__init__(sub, work, seconds)
        # The cylinders stand clear of the title: the bed drawn over them would take their heads off
        built = self.sized(self.jobs(seconds)[0]).getchannel("A").getbbox()
        head = self.corner(0, self.shaft_y)[1] + built[1]
        bed = self.plate_middle + self.plate.height // 2
        if head < bed:
            raise SystemExit(f"the end card's cylinders start at y {head:.0f}, under the title, which reaches {bed}")

    clock = staticmethod(clock)

    def lines(self, sub):
        said = title.words()
        middle = SIZE[0] // 2
        version, _, news = sub.partition(",")
        big = cards.shaded(cards.outlined(version.strip().upper(), 18, cards.GOLD, cards.INK, 8, 8), cards.GOLD,
                           cards.GOLD_TOP, cards.GOLD_BOTTOM)
        rows = [(title.VERSION, title.shadowed(big), middle, VERSION_Y)]
        if news.strip():
            small = cards.outlined(news.strip().upper(), 7, cards.WHITE, cards.INK, 5, 5)
            rows.append((title.VERSION, title.shadowed(small), middle, OUT_NOW_Y))
        sites = [s.strip() for s in said["outro_sub"].split("|")]
        for n, (site, colour) in enumerate(zip(sites, title.STORE_COLOURS)):
            rows.append((title.STORES, title.shadowed(mcfont.render(site, 5, colour)), middle, STORES_Y + 52 * n))
        y = NOTICE_Y
        for text, colour in ((said["outro_notice"], cards.WHITE), (said["ai_docs"], cards.GOLD)):
            for row in title.balanced(text, NOTICE_SCALE, SIZE[0] - 180):
                rows.append((title.STORES, title.shadowed(mcfont.render(row, NOTICE_SCALE, colour)), middle, y))
                y += NOTICE_ROW
            y += 14
        arrow_top = cards.SAFE_BOTTOM + 20 - self.arrow.height - POINTER_BOB
        if y - 14 - NOTICE_ROW / 2 > arrow_top + 24:
            raise SystemExit(f"the end card's notice reaches y {y}, into the arrow under it")
        return rows

    def stands(self, side, t):
        # Each flywheel rolls in from its own side, turning the way it goes
        rolled = side * np.degrees(ROLL_FROM * title.rolling(t) / (film_engine.WHEEL_RADIUS * self.engine_scale))
        stood = title.pose(side, t, title.crank(t, rolled))
        # Nothing burns in a cylinder that has yet to be built
        return stood if t >= title.LAND else stood._replace(fire=0.0)

    def places(self, t, dx, dy):
        out = self.shaft_at + ROLL_FROM * title.rolling(t)
        return [self.corner(SIZE[0] // 2 + side * out + dx, self.shaft_y + dy) for side in (-1, 1)]

    def sized(self, job):
        found = self.shrunk.get(job)
        if found is None:
            picture = self.engines[job]
            size = tuple(round(v * self.engine_scale) for v in picture.size)
            found = self.shrunk[job] = picture.resize(size, title.Image.LANCZOS)
        return found

    def over(self, frame, t, engines):
        super().over(frame, t, engines)
        if t >= POINTER_AT:
            # Bobbing on the beat, down at the related video's link
            low = cards.SAFE_BOTTOM + 20 - self.arrow.height
            y = low - POINTER_BOB + POINTER_BOB * abs(np.sin(np.pi * (unclock(t) / title.BEAT)))
            title.stamped(frame, self.arrow, POINTER_X, y, alpha=min(1.0, (t - POINTER_AT) / 0.2))
        return frame


def render(ffmpeg, footage, seconds, sub, pointer, out):
    """Writes the end piece as video: the card over the frames of `footage` (film_title.record), `sub` its version line and
    `pointer` the arrow's words."""
    if seconds < SHORTEST:
        raise SystemExit(f"the end card needs {SHORTEST:.2f} s, and the end piece is {seconds} s")
    with tempfile.TemporaryDirectory(prefix="film_title_tall_") as work:
        card = TallCard(sub, pointer, work, seconds)
    title.record(ffmpeg, card, footage, seconds, out, TO_YUV + ",setsar=1")
