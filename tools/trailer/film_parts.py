"""The mod's own parts as pictures for the film's title card (film_title.py), drawn from their block models by
tools/preview_models.py, and the bed plate the title stands on, drawn in the same blocky pixels.
"""
import glob
import os
import re
import sys
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

from media import ROOT

sys.path.insert(0, str(ROOT / "tools"))
import preview_models  # noqa: E402

preview_models.ROOT = str(ROOT / preview_models.ROOT)
preview_models.BLOCK_MODELS = os.path.join(preview_models.ROOT, "models", "block")

CLEAR = (255, 0, 255)  # the colour the renderer is given to draw on, taken out again after
DARK = (14, 10, 12)


def create_textures(work):
    """Create's textures, which some of the parts' models use, out of its jar in the Gradle cache into `work`."""
    pattern = os.path.join(os.path.expanduser("~"), ".gradle", "caches", "modules-2", "files-2.1", "com.simibubi.create",
                           "create-1.21.1", "*", "*", "create-1.21.1-*.jar")
    jars = sorted(glob.glob(pattern), key=lambda p: [int(n) for n in re.findall(r"\d+", os.path.basename(p))])
    if not jars:
        sys.exit("Create's jar is not in the Gradle cache: build the mod once, then cut again")
    root = Path(work) / "create_textures"
    with zipfile.ZipFile(jars[-1]) as jar:
        jar.extractall(root, [n for n in jar.namelist()
                              if n.startswith("assets/create/textures/block/") and n.endswith((".png", ".mcmeta"))])
    return str(root)


def part(models, yaw, pitch, size, textures):
    """A part drawn from its models (as preview_models.py names them) on nothing, cut to what it covers."""
    rows = preview_models.render(preview_models.parse_cell(models), size, yaw, textures, pitch_deg=pitch, background=CLEAR)
    picture = Image.new("RGBA", (size, size))
    picture.putdata([(0, 0, 0, 0) if tuple(p) == CLEAR else (*p, 255) for row in rows for p in row])
    return picture.crop(picture.getbbox())


def sticker(picture, reach=7):
    """A thick dark line round a picture, so it stands clear of what is behind."""
    pad = Image.new("RGBA", (picture.width + 2 * reach, picture.height + 2 * reach), (0, 0, 0, 0))
    pad.alpha_composite(picture, (reach, reach))
    grown = pad.getchannel("A").filter(ImageFilter.MaxFilter(2 * reach + 1))
    out = Image.new("RGBA", pad.size, (0, 0, 0, 0))
    out.paste(Image.new("RGBA", pad.size, (*DARK, 255)), (0, 0), grown)
    out.alpha_composite(pad)
    return out


def plate(width, height, pixel=8):
    """The bed plate: dark iron with a copper rim and a row of brass rivets along its top and bottom."""
    w, h = width // pixel, height // pixel
    art = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    draw = ImageDraw.Draw(art)
    for inset, colour in ((0, DARK), (1, (186, 108, 66)), (2, (122, 66, 44)), (3, (46, 40, 46)), (5, (30, 26, 32))):
        draw.rounded_rectangle((inset, inset, w - 1 - inset, h - 1 - inset), radius=max(1, (h - 2 * inset) // 4), fill=colour)
    for x in range(12, w - 10, 10):
        for y in (3, h - 5):
            draw.rectangle((x, y, x + 1, y + 1), fill=(240, 196, 92))
            draw.point((x + 1, y + 1), fill=(150, 108, 44))
    return art.resize((w * pixel, h * pixel), Image.NEAREST)
