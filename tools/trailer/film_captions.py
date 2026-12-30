"""The film cut's pieces and their captions (film_cut.py), after the reference trailer of docs/TRAILER.md: bottom left in
Minecraft's own font, a chapter's heading over a short gold bar and one line under it. The heading comes first and the line
after it, each easing in from the left; a caption that carries on into the next piece stays put over the cut. Over a heading
stands the chapter's little engine (film_chapter.py).
"""
import subprocess
from dataclasses import dataclass

from PIL import Image, ImageDraw

import cards
import film_chapter
import mcfont
from film_look import ENCODE, FPS, IRIS, SIZE, TO_YUV, fitted, grade, pushed
from media import ffmpeg_command

LEFT = 110
HEADING_Y, BAR_Y, LINE_Y = 850, 928, 960
HEADING_SCALE, LINE_SCALE = 7, 5
BAR = (104, 8)
ACCENT = (255, 176, 40, 255)  # the wordmark's gold
FADE = 0.24
SLIDE = 18  # pixels a caption eases in by
COMES = 0.10  # seconds into its piece a caption starts to come


@dataclass
class Caption:
    """What a piece says: a chapter's heading or none, the line, and whether each end of it fades or carries on."""
    heading: str = ""
    line: str = ""
    fades_in: bool = True
    fades_out: bool = True
    after: float = 0.0  # seconds into the piece before it comes
    chapter: int = 0  # which chapter its heading opens, from 1: how many cylinders the engine over it has
    since: int = 0  # frames it has been up for as the piece starts, when it carries on from the one before


def _text(words, scale):
    """Words with the game's own drop shadow and a soft dark halo, so they read on a bright picture, and the halo's reach."""
    return cards.soft_shadow(mcfont.render(words, scale, cards.WHITE), reach=9, strength=120)


def _bar():
    layer = Image.new("RGBA", (BAR[0] + 4, BAR[1] + 4), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    draw.rectangle((4, 4, BAR[0] + 3, BAR[1] + 3), fill=(40, 24, 8, 220))
    draw.rectangle((0, 0, BAR[0] - 1, BAR[1] - 1), fill=ACCENT)
    return cards.soft_shadow(layer, reach=8, strength=90)


def layers(caption, work, name):
    """The caption as (picture file, x, y, seconds into the piece it comes) for each of its parts."""
    parts = []
    if caption.heading:
        parts += [(*_text(caption.heading, HEADING_SCALE), HEADING_Y, COMES), (*_bar(), BAR_Y, 0.20)]
    if caption.line:
        parts.append((*_text(caption.line, LINE_SCALE), LINE_Y, 0.50 if caption.heading else COMES))
    found = []
    for i, (picture, pad, y, comes) in enumerate(parts):
        path = work / f"{name}_caption{i}.png"
        picture.save(path)
        found.append((path, LEFT - pad, y - pad, caption.after + comes))
    return found


def engine_file(caption, count, engines, work, name):
    """The chapter's engine over `count` frames of a piece, as raw RGBA pictures in a file: the file and their size."""
    path = work / f"{name}_engine.rgba"
    first = round((caption.after + COMES) * FPS)
    with open(path, "wb") as sink:
        for number in range(count):
            sink.write(engines[min(len(engines) - 1, max(0, caption.since + number - first))].tobytes())
    return path, engines[0].size


def render_black(ffmpeg, count, out):
    """Writes `count` frames of black, in the form of the cut's other pieces."""
    subprocess.run(ffmpeg_command(ffmpeg, "-f", "lavfi", "-i", f"color=black:s={SIZE[0]}x{SIZE[1]}:r={FPS}", "-frames:v",
                                  str(count), "-vf", TO_YUV, *ENCODE, str(out)), check=True)


def render_piece(ffmpeg, raw, start, count, caption, out, work, zoom=1.0, lift=1.0, screen=None, engines=None, rise=0.0, iris=None):
    """Writes one piece of the cut: `count` frames of `raw` from `start`, graded, zoomed to the middle or with the designer's
    window lifted out (`screen`, film_screen.py), under its caption and the chapter's `engines`. It comes up out of black over
    its first `rise` seconds, and an `iris` (a file of film_look.py's, the point it closes on and when it has) closes under
    the caption."""
    seconds = count / FPS
    inputs = ["-ss", f"{start:.4f}", "-t", f"{seconds + 0.1:.4f}", "-i", str(raw)]
    if screen:
        more, graph = screen.graph(start, seconds + 0.1)
        inputs += more
    else:
        graph = [f"[0:v]{fitted(zoom)}[f]", grade("f", "g0", lift), "[g0]format=gbrp[v0]"]
    last = "v0"

    def laid(label, x, y, fades):
        nonlocal last
        graph.append(f"[{label}:v]{','.join(['format=rgba', *fades])}[c{label}]")
        graph.append(f"[{last}][c{label}]overlay=x={x}:y={y}:eval=frame:format=gbrp:eof_action=repeat[v{label}]")
        last = f"v{label}"

    def added(*arguments):
        inputs.extend(arguments)
        return inputs.count("-i") - 1

    if rise:
        graph.append(f"[v0]fade=t=in:st=0:d={rise}[risen]")
        last = "risen"
    if iris:
        closing, at, closes = iris
        graph.append(f"[{last}]{pushed(at, closes)}[near]")
        last = "near"
        mask = added("-f", "rawvideo", "-pix_fmt", "gray", "-s", f"{IRIS[0]}x{IRIS[1]}", "-r", str(FPS), "-i", str(closing))
        graph.append(f"[{mask}:v]scale={SIZE[0]}:{SIZE[1]}:flags=neighbor,format=gray[closing]")
        graph.append(f"color=black:s={SIZE[0]}x{SIZE[1]}:r={FPS},format=rgba[night];[night][closing]alphamerge[shutter]")
        graph.append(f"[{last}][shutter]overlay=0:0:format=gbrp:shortest=1[shut]")
        last = "shut"

    def eased(x, comes):
        """How a part of the caption comes and goes: its x, and its fades."""
        fades, left = [], str(x)
        if caption.fades_in:
            fades.append(f"fade=t=in:st={comes:.3f}:d={FADE}:alpha=1")
            left = f"'{x}-{SLIDE}*pow(max(0,1-(t-{comes:.3f})/{FADE * 1.4:.3f}),2)'"
        if caption.fades_out:
            fades.append(f"fade=t=out:st={seconds - FADE:.3f}:d={FADE - 0.03:.3f}:alpha=1")
        return left, fades

    if caption and engines:
        path, (width, height) = engine_file(caption, count, engines, work, out.stem)
        label = added("-f", "rawvideo", "-pix_fmt", "rgba", "-s", f"{width}x{height}", "-r", str(FPS), "-i", str(path))
        left, fades = eased(LEFT - film_chapter.PAD, caption.after + COMES)
        laid(label, left, HEADING_Y - 4 - height + film_chapter.PAD, fades)
    for path, x, y, comes in layers(caption, work, out.stem) if caption else []:
        label = added("-loop", "1", "-framerate", str(FPS), "-t", f"{seconds + 0.1:.3f}", "-i", str(path))
        left, fades = eased(x, comes)
        laid(label, left, y, fades)
    graph.append(f"[{last}]{TO_YUV}[out]")
    subprocess.run(ffmpeg_command(ffmpeg, *inputs, "-filter_complex", ";".join(graph), "-map", "[out]", "-an", "-frames:v",
                                  str(count), *ENCODE, str(out)), check=True)
