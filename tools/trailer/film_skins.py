"""Paints the skins of the film's two people (tools/trailer/film/skins), in the layout a player uploads.

python tools/trailer/film_skins.py             writes builder.png and fitter.png
python tools/trailer/film_skins.py --look OUT  the same, and a picture of each from the front and the back
"""
import random
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).parent / "film" / "skins"
CLEAR = (0, 0, 0, 0)


class Part:
    """One box of the body: its faces lie round (u, v) as Minecraft unwraps them."""

    def __init__(self, skin, u, v, wide, tall, deep):
        self.skin = skin
        self.size = {"right": (deep, tall), "front": (wide, tall), "left": (deep, tall), "back": (wide, tall),
                     "top": (wide, deep), "bottom": (wide, deep)}
        self.at = {"right": (u, v + deep), "front": (u + deep, v + deep), "left": (u + deep + wide, v + deep),
                   "back": (u + 2 * deep + wide, v + deep), "top": (u + deep, v), "bottom": (u + deep + wide, v)}

    def dot(self, face, x, y, colour, rough=5):
        wide, tall = self.size[face]
        if not (0 <= x < wide and 0 <= y < tall):
            return
        if colour != CLEAR:
            shade = self.skin.random.randint(-rough, rough)
            colour = tuple(max(0, min(255, c + shade)) for c in colour[:3]) + (255,)
        self.skin.image.putpixel((self.at[face][0] + x, self.at[face][1] + y), colour)

    def fill(self, face, colour, x0=0, y0=0, x1=99, y1=99, rough=5):
        wide, tall = self.size[face]
        for x in range(x0, min(x1, wide - 1) + 1):
            for y in range(y0, min(y1, tall - 1) + 1):
                # A little darker towards the edges and the foot, as painted cloth is
                edge = 0.93 if x in (0, wide - 1) else 1
                fall = 1.03 - 0.12 * y / max(1, tall - 1)
                self.dot(face, x, y, tuple(int(c * edge * fall) for c in colour), rough)

    def round(self, colour, y0=0, y1=99, rough=5):
        for face in ("right", "front", "left", "back"):
            self.fill(face, colour, 0, y0, 99, y1, rough)

    def all(self, colour, rough=5):
        self.round(colour, rough=rough)
        for face in ("top", "bottom"):
            self.fill(face, colour, rough=rough)


class Skin:

    def __init__(self, seed):
        self.random = random.Random(seed)
        self.image = Image.new("RGBA", (64, 64), CLEAR)
        self.head, self.hat = Part(self, 0, 0, 8, 8, 8), Part(self, 32, 0, 8, 8, 8)
        self.body, self.jacket = Part(self, 16, 16, 8, 12, 4), Part(self, 16, 32, 8, 12, 4)
        self.arms = [Part(self, 40, 16, 4, 12, 4), Part(self, 32, 48, 4, 12, 4)]
        self.sleeves = [Part(self, 40, 32, 4, 12, 4), Part(self, 48, 48, 4, 12, 4)]
        self.legs = [Part(self, 0, 16, 4, 12, 4), Part(self, 16, 48, 4, 12, 4)]
        self.trousers = [Part(self, 0, 32, 4, 12, 4), Part(self, 0, 48, 4, 12, 4)]

    def face(self, skin, eye, brow, mouth):
        head = self.head
        head.all(skin, 4)
        dark = tuple(int(c * 0.86) for c in skin)
        for x in (1, 5):
            head.dot("front", x + (0 if x == 1 else 1), 4, (240, 240, 240), 0)
        head.dot("front", 2, 4, eye, 0)
        head.dot("front", 5, 4, eye, 0)
        for x in (1, 2, 5, 6):
            head.dot("front", x, 3, brow, 4)
        for x in (3, 4):
            head.dot("front", x, 5, dark, 2)
            head.dot("front", x, 6, mouth, 2)


def builder():
    """Denim bib overalls over a red checked shirt, dark untidy hair and a short beard, and leather gloves."""
    s = Skin(3)
    skin, hair, denim, seam = (214, 164, 128), (62, 40, 28), (58, 84, 128), (38, 58, 96)
    red, black, brass, glove, boot = (170, 44, 40), (92, 24, 26), (214, 172, 84), (120, 82, 50), (70, 48, 34)
    s.face(skin, (70, 110, 70), hair, (150, 96, 80))
    for face in ("right", "left"):
        s.head.fill(face, hair, 0, 0, 99, 3)
        s.head.fill(face, hair, 5 if face == "left" else 0, 4, 7 if face == "left" else 2, 6)
        s.head.fill(face, hair, 0 if face == "left" else 6, 4, 1 if face == "left" else 7, 7)
    s.head.fill("top", hair)
    s.head.fill("back", hair, 0, 0, 99, 6)
    s.head.fill("front", hair, 0, 0, 7, 1)
    for x in (0, 1, 4, 7):
        s.head.dot("front", x, 2, hair)
    for x in range(8):
        s.head.dot("front", x, 7, hair)
        if x not in (3, 4):
            s.head.dot("front", x, 6, hair if x in (0, 1, 6, 7) else (96, 64, 46))
    # Hair stands off the head a little
    s.hat.fill("top", (74, 48, 34))
    s.hat.fill("back", hair, 0, 0, 99, 5)
    for face in ("right", "left"):
        s.hat.fill(face, hair, 0, 0, 99, 2)
    for x, tall in enumerate((2, 1, 1, 0, 1, 1, 0, 2)):
        for y in range(tall + 1):
            s.hat.dot("front", x, y, (74, 48, 34))

    def checked(part, face, y0=0, y1=99):
        wide, tall = part.size[face]
        for x in range(wide):
            for y in range(y0, min(y1, tall - 1) + 1):
                part.dot(face, x, y, black if x % 3 == 1 and y % 3 == 1 else (134, 34, 34) if x % 3 == 1 or y % 3 == 1 else red, 4)

    for face in s.body.size:
        checked(s.body, face)
    for arm, sleeve in zip(s.arms, s.sleeves):
        for face in arm.size:
            checked(arm, face)
        arm.round(skin, 6, 8, 3)
        arm.round(glove, 9)
        arm.fill("bottom", glove)
        # The sleeves are rolled to the elbow, and the gloves have cuffs
        sleeve.round((150, 38, 36), 5, 5)
        sleeve.round((140, 98, 62), 9, 9)
    s.body.round(denim, 7)
    s.body.fill("bottom", denim)
    s.body.fill("front", denim, 1, 3, 6, 6)
    for x in (1, 6):
        for y in range(3):
            s.body.dot("front", x, y, seam)
            s.body.dot("back", x, y, seam)
        s.body.dot("front", x, 3, brass, 0)
    for y in range(3, 7):
        for x in range(2 + (y == 3), 6 - (y == 3)):
            s.body.dot("back", x, y, seam)
    # A bib pocket with a pencil, and a tool belt
    s.jacket.fill("front", (74, 104, 152), 2, 4, 5, 6)
    s.jacket.dot("front", 5, 3, (226, 190, 70), 0)
    for face in ("right", "front", "left", "back"):
        s.jacket.fill(face, (104, 68, 40), 0, 9, 99, 9)
    s.jacket.dot("front", 3, 9, brass, 0)
    s.jacket.dot("front", 4, 9, brass, 0)
    s.jacket.fill("right", (120, 80, 48), 1, 10, 2, 11)
    s.jacket.fill("left", (120, 80, 48), 1, 10, 2, 11)
    for leg, cloth in zip(s.legs, s.trousers):
        leg.all(denim)
        for y in range(9):
            leg.dot("right", 1, y, seam)
        leg.fill("front", (88, 118, 164), 1, 4, 2, 5)
        leg.round(boot, 9)
        leg.fill("bottom", (40, 30, 26))
        cloth.round((70, 98, 144), 8, 8)
    return s


def fitter():
    """An orange work vest with pale bands over a grey hooded top, a teal knitted cap over fair hair, and black trousers."""
    s = Skin(8)
    skin, hair, teal, dark = (240, 200, 172), (206, 156, 84), (40, 130, 128), (30, 98, 100)
    grey, shadow, orange, band = (112, 116, 126), (84, 88, 98), (232, 118, 34), (232, 232, 206)
    black, sole = (44, 46, 54), (226, 226, 226)
    s.face(skin, (66, 118, 176), (164, 118, 62), (204, 130, 120))
    s.head.dot("front", 0, 5, (236, 176, 150))
    s.head.dot("front", 7, 5, (236, 176, 150))
    for face in ("right", "left", "back"):
        s.head.fill(face, hair)
    s.head.fill("right", skin, 5, 3, 7, 7)
    s.head.fill("left", skin, 0, 3, 2, 7)
    s.head.fill("top", hair)
    for x in range(8):
        s.head.dot("front", x, 0, hair)
        s.head.dot("front", x, 1, hair)
    for x in (0, 1, 6, 7):
        s.head.dot("front", x, 2, hair)
    for y in (3, 4, 5, 6):
        s.head.dot("front", 0, y, hair)
        s.head.dot("front", 7, y, hair)
    # The cap, turned up at its edge, and hair that hangs out from under it
    s.hat.fill("top", teal)
    for face in ("right", "front", "left", "back"):
        s.hat.fill(face, teal, 0, 0, 99, 1)
        for x in range(8):
            s.hat.dot(face, x, 2, dark if x % 2 else (52, 146, 142))
    s.hat.fill("back", hair, 0, 3, 99, 7)
    s.hat.fill("right", hair, 0, 3, 3, 7)
    s.hat.fill("left", hair, 4, 3, 7, 7)
    s.body.all(grey)
    for x in (3, 4):
        s.body.dot("front", x, 0, shadow)
    s.body.dot("front", 3, 2, (230, 230, 230), 0)
    s.body.dot("front", 4, 3, (230, 230, 230), 0)
    s.body.fill("back", shadow, 1, 0, 6, 2)
    for face in ("right", "front", "left", "back"):
        s.jacket.fill(face, orange, 0, 1, 99, 9)
        s.jacket.fill(face, band, 0, 7, 99, 7, 2)
    s.jacket.fill("top", orange, 0, 0, 1, 3)
    s.jacket.fill("top", orange, 6, 0, 7, 3)
    # Open down the front, over the shoulders with bands
    for y in range(1, 10):
        for x in (3, 4):
            s.jacket.dot("front", x, y, CLEAR)
    for y in range(1, 7):
        for x in (1, 6):
            s.jacket.dot("front", x, y, band, 2)
            s.jacket.dot("back", x, y, band, 2)
    for arm, sleeve in zip(s.arms, s.sleeves):
        arm.all(grey)
        arm.round(shadow, 9, 9)
        arm.round(skin, 10, 11, 3)
        arm.fill("bottom", skin)
        sleeve.round(shadow, 8, 9)
    for leg, cloth in zip(s.legs, s.trousers):
        leg.all(black)
        leg.fill("front", (66, 70, 80), 1, 4, 2, 5)
        leg.round((150, 60, 50), 10, 10)
        leg.round(sole, 11, 11, 3)
        leg.fill("bottom", (190, 190, 190))
        cloth.fill("right", (60, 64, 74), 1, 3, 2, 5)
    return s


def look(skins, out):
    """The two as they stand, flat, front and back, with the outer layer over the inner."""
    size = 12
    sheet = Image.new("RGBA", (40 * len(skins), 34), (120, 150, 170, 255))
    for i, s in enumerate(skins):
        for side, face in enumerate(("front", "back")):
            x = 40 * i + 2 + 19 * side
            swap = -1 if side else 1
            for inner, outer, at in ((s.head, s.hat, (4, 0)), (s.body, s.jacket, (4, 8)),
                                     *((s.arms[k], s.sleeves[k], (0 if (k == 0) == (swap > 0) else 12, 8)) for k in (0, 1)),
                                     *((s.legs[k], s.trousers[k], (4 if (k == 0) == (swap > 0) else 8, 20)) for k in (0, 1))):
                for part in (inner, outer):
                    u, v = part.at[face]
                    wide, tall = part.size[face]
                    piece = s.image.crop((u, v, u + wide, v + tall))
                    sheet.alpha_composite(piece, (x + at[0], 1 + at[1]))
    sheet.resize((sheet.width * size, sheet.height * size), Image.NEAREST).save(out)


def main():
    HERE.mkdir(parents=True, exist_ok=True)
    skins = {"builder": builder(), "fitter": fitter()}
    for name, skin in skins.items():
        skin.image.save(HERE / f"{name}.png")
    if "--look" in sys.argv:
        look(list(skins.values()), sys.argv[sys.argv.index("--look") + 1])


if __name__ == "__main__":
    main()
