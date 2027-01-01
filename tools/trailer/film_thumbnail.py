"""The film teaser's Shorts thumbnail (film_teaser.py): one bright frame of the take with its lamps glowing, the title in
huge tilted block letters under the subject and "for" with the mod's own CREATE lettering under that, the logo top left and
the version on a copper plate top right, well clear of the word "Create". Its words and its frame are teaser.txt's
`vertical_` lines. The bottom fifth is left to the app.
"""
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFilter

import cards
import mcfont
from export import grab, tall_crop
from plan import shot_named

SIZE = (1080, 1920)
WORDS_Y = 975  # the title's top: under the lamps of the frame's subject
LOWEST = 1560  # nothing is drawn below this: the app's buttons and title cover the bottom fifth
ROOM = 820  # the widest the title's longer line may be, tilted
TILT = 4  # degrees the title rises to the right
GLOW_FROM = 205  # how bright a thing is before it glows


def glowing(picture):
    """`picture` with what is bright in it (lamps, fire, a low sun) spilling warm light round itself."""
    small = picture.resize((SIZE[0] // 4, SIZE[1] // 4), Image.BILINEAR)
    pixels = np.array(small, dtype=np.float32)
    lit = np.clip((pixels @ (0.3, 0.6, 0.1) - GLOW_FROM) / (255 - GLOW_FROM), 0, 1)[:, :, None]
    spill = Image.fromarray((pixels * lit).astype(np.uint8))
    wide, near = (spill.filter(ImageFilter.GaussianBlur(r)) for r in (22, 7))
    light = np.array(wide.resize(SIZE, Image.BICUBIC), dtype=np.float32) * 1.5
    light += np.array(near.resize(SIZE, Image.BICUBIC), dtype=np.float32) * 0.6
    light *= np.array((1.0, 0.82, 0.55), dtype=np.float32)
    return ImageChops.screen(picture, Image.fromarray(np.clip(light, 0, 255).astype(np.uint8)))


def shaded_for_words(picture):
    """Dark behind the words and a little at the top for the logo, and the corners drawn down."""
    y, x = np.mgrid[0:SIZE[1], 0:SIZE[0]].astype(np.float32)
    low = np.clip((y - (WORDS_Y - 90)) / 420, 0, 1) ** 1.3 * 0.74
    top = np.clip(1 - y / 320, 0, 1) ** 1.5 * 0.3
    corners = np.clip(np.hypot((x - 540) / 760, (y - 760) / 1300) - 0.55, 0, 1) * 0.6
    dark = np.maximum(np.maximum(low, top), corners)[:, :, None]
    mixed = np.array(picture, dtype=np.float32) * (1 - dark) + np.array((8, 4, 12), dtype=np.float32) * dark
    return Image.fromarray(mixed.astype(np.uint8)).convert("RGBA")


def title(lines):
    """The title's two lines as one tilted picture: white over a bigger shaded gold, each as big as fits."""
    arts = []
    for line, colour in zip(lines, (cards.WHITE, cards.GOLD)):
        scale = 1
        while mcfont.width(line) * (scale + 1) <= ROOM - 60 and scale < 25:
            scale += 1
        art = cards.outlined(line, scale, colour, cards.INK, reach=scale * 2 // 3, drop=scale * 2 // 3)
        arts.append(cards.shaded(art, cards.GOLD, cards.GOLD_TOP, cards.GOLD_BOTTOM) if colour == cards.GOLD else art)
    overlap = 8
    block = Image.new("RGBA", (max(a.width for a in arts), sum(a.height for a in arts) - overlap), (0, 0, 0, 0))
    y = 0
    for art in arts:
        block.alpha_composite(art, ((block.width - art.width) // 2, y))
        y += art.height - overlap
    halo, _ = cards.soft_shadow(block, reach=22, strength=170)
    return halo.rotate(TILT, resample=Image.BICUBIC, expand=True)


def named(sub):
    """The small line, "for Create", with the name as the mod's own CREATE lettering."""
    word = sub.upper().replace("CREATE", "").strip()
    small = cards.outlined(word, 10, cards.WHITE, cards.INK, reach=7, drop=7)
    width, gap = 400, 30
    tall = cards.create_lettering.height(width)
    line = Image.new("RGBA", (small.width + gap + width + 24, max(small.height, tall + 24)), (0, 0, 0, 0))
    line.alpha_composite(small, (0, (line.height - small.height) // 2))
    cards.create_lettering.place(line, width, (line.height - tall) // 2, small.width + gap)
    return line


def thumbnail(ffmpeg, words, shots, work, path):
    """Writes the 1080x1920 still."""
    shot = shot_named(shots, words["vertical_thumbnail"], "vertical_thumbnail")
    after = float(words.get("vertical_thumbnail_at", shot.length / 2))
    picture = grab(ffmpeg, shot, after, tall_crop(words), work / "frame_tall.png").convert("RGB")
    picture = ImageEnhance.Color(picture).enhance(1.3)
    picture = ImageEnhance.Contrast(picture).enhance(1.14)
    picture = picture.filter(ImageFilter.UnsharpMask(radius=3, percent=80, threshold=2))
    image = shaded_for_words(glowing(picture))
    art = title(words["vertical_title"].upper().split("|"))
    _, top, _, bottom = art.getchannel("A").point(lambda a: 255 if a > 200 else 0).getbbox()  # the letters, not their halo
    cards.centred(image, art, WORDS_Y - top)
    y = WORDS_Y + bottom - top - 8
    line = named(words["vertical_sub"])
    cards.centred(image, line, y)
    if y + line.height > LOWEST:
        raise SystemExit(f"the thumbnail's words reach y {y + line.height}, below {LOWEST}")
    badge = words.get("vertical_badge")
    if badge:  # far from the line above, so it does not read as part of it ("for Create update 3.0")
        text = mcfont.render(badge.upper(), 7, cards.WHITE)
        left, top = SIZE[0] - text.width - 86, 98
        ImageDraw.Draw(image).rectangle((left - 30, top, left + text.width + 29, top + text.height + 35), fill=cards.COPPER,
                                        outline=cards.INK, width=6)
        image.alpha_composite(text, (left, top + 18))
    ring = Image.new("RGBA", (190, 190), (0, 0, 0, 0))
    ImageDraw.Draw(ring).ellipse((0, 0, 189, 189), fill=(255, 255, 255, 255))
    image.alpha_composite(ring, (56, 44))
    image.alpha_composite(cards.logo(170), (66, 54))
    path.resolve().parent.mkdir(parents=True, exist_ok=True)
    image.convert("RGB").save(path)
