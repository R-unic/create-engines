"""What the film's title card (film_title.py) and its cylinders (film_engine.py) are drawn with: Create's textures, the dark
line round a part, and the bed plate the title stands on.
"""
import glob
import os
import re
import sys
import zipfile
from pathlib import Path

from PIL import Image, ImageFilter

import mcfont
from film_render import draw, move, turn

DARK = (40, 6, 22)  # near the outline of the wordmark


def create_textures(work):
    """Create's textures, which some of the parts' models use, out of its jar in the Gradle cache into `work`, and the cat's."""
    pattern = os.path.join(os.path.expanduser("~"), ".gradle", "caches", "modules-2", "files-2.1", "com.simibubi.create",
                           "create-1.21.1", "*", "*", "create-1.21.1-*.jar")
    jars = sorted(glob.glob(pattern), key=lambda p: [int(n) for n in re.findall(r"\d+", os.path.basename(p))])
    if not jars:
        sys.exit("Create's jar is not in the Gradle cache: build the mod once, then cut again")
    root = Path(work) / "create_textures"
    with zipfile.ZipFile(jars[-1]) as jar:
        jar.extractall(root, [n for n in jar.namelist()
                              if n.startswith("assets/create/textures/block/") and n.endswith((".png", ".mcmeta"))])
    # And the cat's own, out of the game's
    with zipfile.ZipFile(mcfont.game_jar()) as jar:
        jar.extract("assets/minecraft/textures/entity/cat/red.png", root)
    return str(root)


def sticker(picture, reach=7, pad=True):
    """A dark line round a picture, so it stands clear of what is behind. Without `pad` the picture keeps its size."""
    border = reach if pad else 0
    room = Image.new("RGBA", (picture.width + 2 * border, picture.height + 2 * border), (0, 0, 0, 0))
    room.alpha_composite(picture, (border, border))
    # Grown by a square and softened, then hardened again: a line of even width with no stairs in it
    grown = room.getchannel("A").filter(ImageFilter.MaxFilter(2 * reach + 1)).filter(ImageFilter.GaussianBlur(1.2))
    out = Image.new("RGBA", room.size, (0, 0, 0, 0))
    out.paste(Image.new("RGBA", room.size, (*DARK, 255)), (0, 0), grown.point(lambda a: max(0, min(255, (a - 70) * 2))))
    out.alpha_composite(room)
    return out


def plate(blocks, scale, pitch, textures):
    """The bed the title stands on: a row of the mod's riveted engine casings, seen from as high as the cylinders are."""
    row = [("engine_riveted_casing/block", move(16 * n - 8 * blocks, -8, -8)) for n in range(blocks)]
    size = (round(16 * blocks * scale) + 8, round(24 * scale))
    drawn = draw(row, turn("x", pitch), size, scale, (size[0] / 2, size[1] / 2), textures)
    dimmed = Image.merge("RGBA", (*(c.point(lambda v, k=k: int(v * k)) for c, k in zip(drawn.split(), (0.62, 0.60, 0.66))),
                                  drawn.getchannel("A")))
    return sticker(dimmed.crop(dimmed.getbbox()), 5)
