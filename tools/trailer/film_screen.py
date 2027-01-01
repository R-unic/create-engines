"""The Benchtop Designer in the film cut (film_cut.py): its window, lifted out of the recording and laid over the shop it stands
in, gone soft. It comes up out of the Designer's own block and goes back into it, so the shop is seen first and last.
"""
import subprocess

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import mcfont
from film_look import FPS, SIZE, frames
from media import ffmpeg_command

WINDOW = (1115, 786)  # its size in a 1920 wide recording, in the middle of it
HEIGHT, TOP = 796, 30  # how high it is drawn, and how far down: its caption has the room under it
WIDTH = round(WINDOW[0] * HEIGHT / WINDOW[1])
LEFT = (SIZE[0] - WIDTH) // 2
SHOP = "shop_near"  # the shot whose start shows the block
SHOP_LIFT = 1.25
BLOCK, BLOCK_WIDTH = (200, 700), 300  # where the block's top is as that shot starts, and how wide
SOFT, DIM = 15, 0.5
DRIFT = 60  # pixels the shop slides by behind the window over a piece
# A tooltip lies over the window's corner for as long as the dyno is open. What is under it is seen in the same recording: the
# tabs just before it comes, and the dyno's own as the pointer leaves. As (seconds into the shot, box in the recording)
CLEAR = ((10.25, (1089, 120, 1606, 212)), (13.24, (1056, 120, 1089, 212)))
PIN, PIN_WORD = (1070, 196, 1170, 212), (1104, 204)  # the top of the Pin button, which both hide, and where its word starts
DYNO = (10.6, 13.2)  # seconds of the shot the dyno is open for


def window_box():
    left, top = (SIZE[0] - WINDOW[0]) // 2, (SIZE[1] - WINDOW[1]) // 2
    return left, top, left + WINDOW[0], top + WINDOW[1]


def shade():
    """The soft shadow the window throws, as big as the screen."""
    mask = Image.new("L", SIZE, 0)
    ImageDraw.Draw(mask).rectangle((LEFT + 6, TOP + 12, LEFT + WIDTH + 6, TOP + HEIGHT + 14), fill=190)
    layer = Image.new("RGBA", SIZE, (0, 0, 0, 0))
    layer.putalpha(mask.filter(ImageFilter.GaussianBlur(20)))
    return layer


def softened(picture, k=1.0):
    """The shop `k` of the way to how it is behind the window."""
    if k <= 0:
        return picture
    small = picture.resize((SIZE[0] // 2, SIZE[1] // 2), Image.BILINEAR).filter(ImageFilter.GaussianBlur(SOFT * k / 2))
    soft = small.resize(SIZE, Image.BICUBIC)
    return soft.point(lambda v: int(v * (1 - (1 - DIM) * k)))


class Screen:
    """What all of the Designer's pieces share: the shop's first frame, and the clear corner for the dyno's."""

    def __init__(self, ffmpeg, raw, shop, designer, work):
        """`shop` and `designer` are where those shots start in `raw`."""
        self.ffmpeg, self.raw, self.shop, self.designer, self.work = ffmpeg, raw, shop, designer, work
        self.shadow = shade()
        first = Image.fromarray(frames(ffmpeg, raw, shop, 1, SHOP_LIFT)[0])
        wide = softened(first).resize((SIZE[0] + DRIFT, round(SIZE[1] * (SIZE[0] + DRIFT) / SIZE[0])), Image.BICUBIC)
        self.back = work / "designer_back.png"
        wide.save(self.back)
        self.wide = wide
        self.patch = work / "designer_clear.png"
        self.clear().save(self.patch)

    def clear(self):
        layer = Image.new("RGBA", SIZE, (0, 0, 0, 0))
        for at, box in CLEAR:
            seen = Image.fromarray(plain(self.ffmpeg, self.raw, self.designer + at, 1)[0])
            layer.paste(seen.crop(box), box[:2])
        # The button's top is made again from its own left end and the game's font
        left, top, right, bottom = PIN
        seen = Image.fromarray(plain(self.ffmpeg, self.raw, self.designer + CLEAR[1][0], 1)[0])
        end = seen.crop((left, top, left + 14, bottom))
        button = Image.new("RGB", (right - left + 6, bottom - top))
        button.paste(end.crop((13, 0, 14, bottom - top)).resize(button.size), (0, 0))
        button.paste(end, (0, 0))
        button.paste(end.transpose(Image.FLIP_LEFT_RIGHT), (button.width - end.width, 0))
        word = mcfont.render("Pin", 3, (228, 220, 207), shadow=False)
        button.paste(word, (PIN_WORD[0] - left, PIN_WORD[1] - top), word)
        layer.paste(button, (left, top))
        return layer

    def graph(self, start, seconds):
        """The inputs and filters of a piece from `start` of `raw`: the window over the shop, labelled v0. The first input is
        the recording."""
        inputs = ["-loop", "1", "-framerate", str(FPS), "-t", f"{seconds:.3f}", "-i", str(self.back),
                  "-loop", "1", "-framerate", str(FPS), "-t", f"{seconds:.3f}", "-i", str(self.shade_file())]
        left, top, _, _ = window_box()
        since = start - self.designer
        source = "[0:v]"
        filters = []
        if since < DYNO[1] and since + seconds > DYNO[0]:
            inputs += ["-loop", "1", "-framerate", str(FPS), "-t", f"{seconds:.3f}", "-i", str(self.patch)]
            filters.append(f"[0:v]fps={FPS},format=gbrp[bare];[bare][3:v]overlay=0:0:format=gbrp:"
                           f"enable='between(t,{DYNO[0] - since:.3f},{DYNO[1] - since:.3f})'[whole]")
            source = "[whole]"
        filters += [f"{source}fps={FPS},crop={WINDOW[0]}:{WINDOW[1]}:{left}:{top},scale={WIDTH}:{HEIGHT}:flags=lanczos,format=gbrp[window]",
                    f"[1:v]crop={SIZE[0]}:{SIZE[1]}:'{DRIFT}*t/{seconds:.3f}':{(self.wide.height - SIZE[1]) // 2},format=gbrp[back]",
                    "[back][2:v]overlay=0:0:format=gbrp[shaded]",
                    f"[shaded][window]overlay={LEFT}:{TOP}:format=gbrp[v0]"]
        return inputs, filters

    def shade_file(self):
        path = self.work / "designer_shade.png"
        if not path.is_file():
            self.shadow.save(path)
        return path

    def swing(self, windows, shops, opening):
        """The window coming up out of the block, or going back in: `windows` are frames of the recording with it and `shops`
        the shop's own."""
        box = window_box()
        count = len(windows)
        for i, (recorded, shop) in enumerate(zip(windows, shops)):
            u = (i + 1) / count
            if opening:
                # The shop is seen for a moment, then the window springs up a little too far and settles
                u = max(0.0, (u - 0.3) / 0.7)
                k = 1 + 1.9 * (u - 1) ** 3 + 0.9 * (u - 1) ** 2
            else:
                k = 1 - u ** 2.2
            soft = min(1.0, max(0.0, k))
            behind = softened(Image.fromarray(shop), soft)
            if opening and soft > 0:
                # By the end it is the still that the piece goes on over
                still = self.wide.crop((0, (self.wide.height - SIZE[1]) // 2, SIZE[0], (self.wide.height - SIZE[1]) // 2 + SIZE[1]))
                behind = Image.blend(behind, still.convert("RGB"), soft * u)
            if k > 0.01:
                scale = (BLOCK_WIDTH + (WIDTH - BLOCK_WIDTH) * k) / WIDTH
                middle = [b + (w - b) * k for b, w in zip(BLOCK, (LEFT + WIDTH / 2, TOP + HEIGHT / 2))]
                shown = Image.fromarray(recorded).crop(box).resize((max(1, round(WIDTH * scale)), max(1, round(HEIGHT * scale))), Image.LANCZOS)
                seen = min(1.0, k * 5)
                corner = (round(middle[0] - shown.width / 2), round(middle[1] - shown.height / 2))
                if k > 0.7:
                    dark = self.shadow.getchannel("A").point(lambda a: int(a * (min(1.0, k) - 0.7) / 0.3))
                    behind.paste((0, 0, 0), (0, 0), dark)
                behind.paste(shown, corner, Image.new("L", shown.size, int(255 * seen)))
            yield np.asarray(behind)


def plain(ffmpeg, raw, start, count):
    """Frames of the recording as they are: the grade is for the world, and would tint the screen's own colours."""
    got = subprocess.run(ffmpeg_command(ffmpeg, "-ss", f"{start:.4f}", "-i", str(raw), "-vf", f"fps={FPS},format=rgb24", "-frames:v",
                                        str(count), "-f", "rawvideo", "-"), stdout=subprocess.PIPE, check=True).stdout
    return np.frombuffer(got, dtype=np.uint8).reshape(-1, SIZE[1], SIZE[0], 3)

