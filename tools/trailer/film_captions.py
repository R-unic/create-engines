"""The film cut's pieces and their captions (film_cut.py), after the reference trailer of docs/TRAILER.md: bottom left in
Minecraft's own font, a chapter's heading over a short gold bar and one line under it. The heading comes first and the line
after it, each easing in from the left; a caption that carries on into the next piece stays put over the cut.
"""
import subprocess
from dataclasses import dataclass

from PIL import Image, ImageDraw

import cards
import mcfont
from media import ffmpeg_command

LEFT = 110
HEADING_Y, BAR_Y, LINE_Y = 850, 928, 960
HEADING_SCALE, LINE_SCALE = 7, 5
BAR = (104, 8)
ACCENT = (255, 176, 40, 255)  # the wordmark's gold
FADE = 0.24
SLIDE = 18  # pixels a caption eases in by
# The Benchtop Designer's window in a 1920 wide recording, which a `screen` piece lifts out on to a blurred backdrop, so that
# its caption has the room under it
WINDOW = (1113, 784)
WINDOW_HEIGHT, WINDOW_TOP = 796, 30


@dataclass
class Caption:
    """What a piece says: a chapter's heading or none, the line, and whether each end of it fades or carries on."""
    heading: str = ""
    line: str = ""
    fades_in: bool = True
    fades_out: bool = True
    after: float = 0.0  # seconds into the piece before it comes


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
        parts += [(*_text(caption.heading, HEADING_SCALE), HEADING_Y, 0.10), (*_bar(), BAR_Y, 0.20)]
    if caption.line:
        parts.append((*_text(caption.line, LINE_SCALE), LINE_Y, 0.50 if caption.heading else 0.10))
    found = []
    for i, (picture, pad, y, comes) in enumerate(parts):
        path = work / f"{name}_caption{i}.png"
        picture.save(path)
        found.append((path, LEFT - pad, y - pad, caption.after + comes))
    return found


def render_black(ffmpeg, seconds, out):
    """Writes `seconds` of black, in the form of the cut's other pieces."""
    subprocess.run(ffmpeg_command(ffmpeg, "-f", "lavfi", "-i", "color=black:s=1920x1080:r=60", "-t", f"{seconds:.3f}", "-c:v",
                                  "libx264", "-preset", "veryfast", "-crf", "18", "-pix_fmt", "yuv420p", str(out)), check=True)


def render_piece(ffmpeg, raw, start, seconds, zoom, screen, caption, out, work, rise=0.0):
    """Writes one piece of the cut: `seconds` of `raw` from `start`, zoomed to the middle or with the designer's window
    lifted out, under its caption. It comes up out of black over its first `rise` seconds."""
    if screen:
        graph = [f"[0:v]fps=60,split[whole][part]",
                 "[whole]scale=1920:1080,boxblur=24:2,eq=brightness=-0.14[back]",
                 f"[part]crop={WINDOW[0]}:{WINDOW[1]}:(iw-{WINDOW[0]})/2:(ih-{WINDOW[1]})/2,"
                 f"scale=-2:{WINDOW_HEIGHT}:flags=lanczos[window]",
                 f"[back][window]overlay=(W-w)/2:{WINDOW_TOP}[v0]"]
    else:
        graph = [f"[0:v]fps=60,crop=iw/{zoom}:ih/{zoom},scale=1920:1080[v0]"]
    inputs = ["-ss", f"{start:.3f}", "-t", f"{seconds:.3f}", "-i", str(raw)]
    last = "v0"
    if rise:
        graph.append(f"[v0]fade=t=in:st=0:d={rise}[risen]")
        last = "risen"
    for i, (path, x, y, comes) in enumerate(layers(caption, work, out.stem) if caption else [], 1):
        inputs += ["-loop", "1", "-framerate", "60", "-t", f"{seconds:.3f}", "-i", str(path)]
        fades, left = ["format=rgba"], str(x)
        if caption.fades_in:
            fades.append(f"fade=t=in:st={comes:.3f}:d={FADE}:alpha=1")
            left = f"'{x}-{SLIDE}*pow(max(0,1-(t-{comes:.3f})/{FADE * 1.4:.3f}),2)'"
        if caption.fades_out:
            fades.append(f"fade=t=out:st={seconds - FADE:.3f}:d={FADE - 0.03:.3f}:alpha=1")
        graph.append(f"[{i}:v]{','.join(fades)}[c{i}]")
        graph.append(f"[{last}][c{i}]overlay=x={left}:y={y}:eval=frame[v{i}]")
        last = f"v{i}"
    subprocess.run(ffmpeg_command(ffmpeg, *inputs, "-filter_complex", ";".join(graph), "-map", f"[{last}]", "-an", "-t",
                                  f"{seconds:.3f}", "-c:v", "libx264", "-preset", "veryfast", "-crf", "18", "-pix_fmt",
                                  "yuv420p", str(out)), check=True)
