"""The recorded instruments the film's music is played on (samples.py fetches them): loading, tuning and playing single notes
and hits. What is played is score.py's business; the amps and the room are desk.py's.

A pitched library is tuned by ear of a sort: each recording's pitch is measured, the octave its names are written in is taken
from the whole library's median, and each recording is then corrected to the note it names.

The recordings were made at all sorts of levels (one trumpet note can be 25 dB over its neighbour), so each is brought to the
same loudness, LEVEL, before it is played. How loud a note is then comes from how hard it is played and from nothing else.
"""
import re
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from functools import lru_cache

import numpy as np

from media import RATE, find_ffmpeg
from meter import gain, strike
from samples import FOLDER

LEVEL = -20.0  # LUFS of any recording played at full force
RANGE = 16.0  # dB between the softest playing and the hardest
NAMES = dict(c=0, d=2, e=4, f=5, g=7, a=9, b=11)


@lru_cache(maxsize=None)
def decoded(path):
    """A recording as float32 (samples, 2) at RATE. It is kept beside the file once read, which is much quicker the next time."""
    kept = path.with_name(path.name + ".npy")
    if kept.is_file() and kept.stat().st_mtime >= path.stat().st_mtime:
        return np.load(kept)
    out = subprocess.run([find_ffmpeg(), "-hide_banner", "-loglevel", "error", "-i", str(path), "-f", "f32le", "-ac", "2",
                          "-ar", str(RATE), "pipe:1"], capture_output=True, check=True).stdout
    x = np.frombuffer(out, dtype="<f4").reshape(-1, 2)
    np.save(kept, x)
    return x


def forced(velocity):
    """The gain of a note played at `velocity`, 0 to 1."""
    return gain(-RANGE * (1 - velocity))


def onset(x, threshold=0.04):
    """The sample a recording starts to sound at, a couple of milliseconds early."""
    level = np.abs(x).max(axis=1)
    peak = level.max()
    if peak <= 0:
        return 0
    return max(0, int(np.argmax(level > threshold * peak)) - int(0.002 * RATE))


@lru_cache(maxsize=None)
def trimmed(path):
    """A recording from where it starts to sound."""
    x = decoded(path)
    x = x[onset(x):]
    return x * np.float32(gain(LEVEL - strike(x)))


def measured(x):
    """The pitch of a recording as a MIDI note, by autocorrelation over its early part; None if it has none to find."""
    mono = x.mean(axis=1).astype(np.float64)
    first = int(0.05 * RATE) if len(mono) > int(0.2 * RATE) else 0
    part = mono[first:first + int(0.4 * RATE)]
    part = part - part.mean()
    size = 1
    while size < 2 * len(part):
        size *= 2
    spectrum = np.fft.rfft(part, size)
    ac = np.fft.irfft(spectrum * np.conj(spectrum))[: len(part)]
    low, high = int(RATE / 2500), min(int(RATE / 27), len(ac) - 2)
    if high <= low or ac[0] <= 0:
        return None
    window = ac[low:high]
    # The first peak that comes near the best one: a later, equal peak is the note an octave down
    peaks = np.flatnonzero((window[1:-1] > window[:-2]) & (window[1:-1] >= window[2:])) + 1
    if not len(peaks):
        return None
    best = window[peaks].max()
    lag = low + int(peaks[window[peaks] >= 0.85 * best][0])
    a, b, c = ac[lag - 1], ac[lag], ac[lag + 1]
    lag += 0.5 * (a - c) / (a - 2 * b + c) if a - 2 * b + c else 0.0
    return 69 + 12 * np.log2(RATE / lag / 440.0)


def attack(x):
    """Seconds a recording takes to reach half its loudest: how long a note is before it is heard to speak."""
    level = np.abs(x[: RATE // 2]).max(axis=1)
    level = np.convolve(level, np.ones(480) / 480, mode="same")
    return float(np.argmax(level > 0.5 * level.max())) / RATE


def struck(x, key):
    """How many semitones off `key` the strongest frequency near it rings; 0 if nothing rings there."""
    part = x.mean(axis=1)[: RATE // 2]
    size = 1 << 17
    spectrum = np.abs(np.fft.rfft(part * np.hanning(len(part)), size))
    hz = 440.0 * 2 ** ((key - 69) / 12)
    low, high = (int(hz * 2 ** (side / 24) * size / RATE) for side in (-1, 1))
    if high <= low or high >= len(spectrum):
        return 0.0
    best = low + int(np.argmax(spectrum[low:high]))
    if spectrum[best] < 0.02 * spectrum.max():
        return 0.0
    return float(12 * np.log2(best * RATE / size / hz))


def shifted(x, ratio, curve=None):
    """A recording read at `ratio` times its own speed, by four-point interpolation. `curve` is how many semitones the player
    bends it, sample by sample from the note's start; it holds its last value."""
    if curve is not None:
        count = int(len(x) / ratio)
        bend = np.pad(curve[:count], (0, max(0, count - len(curve))), mode="edge")
        at = 1 + np.cumsum(ratio * 2 ** (bend / 12)) - ratio
        at = at[at < len(x) - 2]
    elif abs(ratio - 1) < 1e-4:
        return x
    else:
        at = np.arange(1, len(x) - 2, ratio)
    i = at.astype(np.int64)
    f = (at - i)[:, None]
    a, b, c, d = x[i - 1], x[i], x[i + 1], x[i + 2]
    return b + 0.5 * f * (c - a + f * (2 * a - 5 * b + 4 * c - d + f * (3 * (b - c) + d - a)))


def files(folder, pattern):
    """The fetched files of a library folder whose names match `pattern`, with each match; stops if there are none."""
    found = []
    for path in sorted((FOLDER / folder).rglob("*")):
        match = re.fullmatch(pattern, path.name)
        if match and path.is_file():
            found.append((path, match))
    if not found:
        sys.exit(f"no samples for {pattern} in {FOLDER / folder}: run python tools/trailer/samples.py first")
    return found


def loudness(layer):
    """Where a layer's name (mf, f, v2) stands from soft to loud."""
    marks = dict(p=1, mp=2, mf=3, f=4)
    return marks[layer] if layer in marks else int(re.sub(r"\D", "", layer) or 0)


class Voice:
    """A pitched instrument: the recordings of each note in its loudness layers, taken in turn."""

    def __init__(self, folder, pattern, bar=False):
        """`pattern` names the groups `note` (as a#3 or ab3), and `layer` if the library has more than one. A struck `bar`
        rings with overtones that are not its note's, so it is tuned by its strongest frequency near the note named."""
        found = files(folder, pattern)
        labelled = []
        for path, match in found:
            text = match["note"].lower()
            step = NAMES[text[0]] + text.count("#") - (1 if text[1:2] == "b" else 0)
            labelled.append((path, 12 * (int(text[-1]) + 1) + step, match.groupdict().get("layer") or ""))
        # Each recording is its own ffmpeg run, so they are read side by side
        with ThreadPoolExecutor(max_workers=8) as pool:
            pitches = dict(pool.map(lambda entry: (entry[0], measured(trimmed(entry[0]))), labelled))
        # The octave the names are written in: what most recordings say
        gaps = [round((pitches[path] - label) / 12) for path, label, _ in labelled if pitches[path] is not None]
        octave = 12 * int(np.median(gaps))
        self.notes = {}
        for path, label, layer in labelled:
            key, pitch = label + octave, pitches[path]
            off = 0.0
            if bar:
                off = struck(trimmed(path), key)
            elif pitch is not None:
                off = (pitch - key + 6) % 12 - 6
                off = off if abs(off) < 0.6 else 0.0
            self.notes.setdefault(key, {}).setdefault(layer, []).append((path, off, attack(trimmed(path))))
        self.turn = {}
        self.lead = 0.0  # how long the last note played takes to speak

    def play(self, midi, seconds, velocity=1.0, release=0.05, layer=None, curve=None):
        """The note `midi` held `seconds` and let go over `release`, from the nearest note recorded, bent by `curve`."""
        key = min(self.notes, key=lambda k: (abs(k - midi), k))
        layers = self.notes[key]
        names = sorted(layers, key=loudness)
        name = layer if layer in layers else names[min(len(names) - 1, int(velocity * len(names)))]
        turn = self.turn[(key, name)] = self.turn.get((key, name), -1) + 1
        path, off, speaks = layers[name][turn % len(layers[name])]
        ratio = 2 ** ((midi - key - off) / 12)
        self.lead = speaks / ratio
        n = int((seconds + release) * RATE)
        x = shifted(trimmed(path)[:int(n * ratio * 1.2) + 64], ratio, curve)
        n = min(len(x), int((seconds + release) * RATE))
        out = x[:n].copy()
        fade = min(n, int(release * RATE))
        if fade:
            out[n - fade:] *= np.linspace(1, 0, fade)[:, None]
        start = min(n, 48)
        out[:start] *= np.linspace(0, 1, start)[:, None]
        return out * forced(velocity)


class Kit:
    """The drum kit: each hit is a close microphone and the overheads, in loudness layers, taken in turn."""

    # name: (folder under drums/Samples, the file name's start, the close microphone)
    PIECES = dict(kick=("kick_24/kick", "k", "kick"), snare=("snare_14/center", "sn_center", "top"),
                  hat=("hihat_14/cl", "ht_cl", "cl"), hat_half=("hihat_14/qo", "ht_qo", "cl"),
                  hat_open=("hihat_14/open", "ht_open", "cl"), crash=("crash_17/cr", "cr", "cl"),
                  ride=("ride_22/bl", "rd_bl", "cl"), tom_high=("tom_14/center", "t14", "cl"),
                  tom_low=("tom_18/center", "t18", "cl"))

    def __init__(self):
        self.layers = {}
        for name, (folder, start, close) in self.PIECES.items():
            base = FOLDER / "drums" / "Samples" / folder
            layers = {}
            for path, match in files(f"drums/Samples/{folder}/{close}", rf"{start}_vl(\d+)_rr\d\.flac"):
                layers.setdefault(int(match[1]), []).append((path, base / "oh" / path.name))
            self.layers[name] = [layers[v] for v in sorted(layers)]
        self.turn = {}

    @staticmethod
    @lru_cache(maxsize=None)
    def struck(close, over):
        """One recorded hit. The two microphones keep the gap between them, as they were recorded."""
        a, b = decoded(close), decoded(over)
        start, n = onset(a), min(len(a), len(b))
        x = 0.75 * a[start:n] + 0.9 * b[start:n]
        return x * np.float32(gain(LEVEL - strike(x)))

    def hit(self, name, velocity):
        """One hit of `name`, `velocity` 0 to 1."""
        layers = self.layers[name]
        index = min(len(layers) - 1, int(velocity * len(layers)))
        turn = self.turn[name] = self.turn.get(name, -1) + 1
        return self.struck(*layers[index][turn % len(layers[index])]) * forced(velocity)


class Shots:
    """Unpitched one-shots: the recordings of each loudness layer, taken in turn."""

    def __init__(self, folder, pattern):
        """`pattern` may name the group `layer`, where the library has soft and hard hits."""
        layers = {}
        for path, match in files(folder, pattern):
            layers.setdefault(match.groupdict().get("layer") or "", []).append(path)
        self.layers = [layers[name] for name in sorted(layers)]
        self.turn = -1

    def hit(self, velocity=1.0):
        self.turn += 1
        paths = self.layers[min(len(self.layers) - 1, int(velocity * len(self.layers)))]
        return trimmed(paths[self.turn % len(paths)]) * forced(velocity)


class Drums:
    """The five timpani, each hit tuned from the nearest one."""

    # The note each was recorded at, measured: its lowest strong tone, with the next a fifth or so over it as a kettledrum has
    PITCHES = {"1": 41.47, "2": 46.81, "3": 49.51, "4": 52.46, "5": 54.60}

    def __init__(self, folder, pattern):
        self.drums = {}
        for path, match in files(folder, pattern):
            self.drums.setdefault(self.PITCHES[match["drum"]], []).append(path)
        self.turn = -1

    def play(self, midi, velocity):
        """A hit on the note `midi`, in whichever octave lies nearest a drum."""
        off, pitch = min(((((p - midi + 6) % 12) - 6, p) for p in self.drums), key=lambda drum: abs(drum[0]))
        self.turn += 1
        paths = self.drums[pitch]
        return shifted(trimmed(paths[self.turn % len(paths)]), 2 ** (-off / 12)) * forced(velocity)


class Band:
    """Everyone who plays: loaded once."""

    def __init__(self):
        self.kit = Kit()
        stac, ring = r"staccato_(?P<note>[a-g]b?\d)_rr\d\.wav", r"twang_(?P<note>[a-g]b?\d)_f_rr\d\.wav"
        self.chug = [Voice(f"guitars/Samples/{side}/stac", stac) for side in ("black", "green")]
        self.ring = [Voice(f"guitars/Samples/{side}/ord", ring) for side in ("black", "green")]
        self.hammer = Voice("guitars/Samples/green/hammer", r"hammer_(?P<note>[a-g]b?\d)_rr\d\.wav")
        self.alto = Voice("alto", r"(?P<note>[a-g]b?\d)_f_rr\d_cnd\.wav")
        self.bari = Voice("baritone", r"(?P<note>[a-g]b?\d)_(?P<layer>vl[34])_rr\d\.wav")
        self.bari_long = Voice("baritone", r"(?P<note>[a-g]b?\d)_looped_f\.wav")
        self.bass = Voice("bass", r"darkblack_(?P<note>[a-g]b?\d)_(?P<layer>mf|f)_rr\d\.wav")
        brass = "orchestra/Brass"
        self.trumpet = Voice(f"{brass}/Trumpet/stac", r"Sum_SHTrumpet_stac_(?P<note>[A-G]#?\d)_(?P<layer>v\d)_rr\d\.wav")
        self.trumpet_long = Voice(f"{brass}/Trumpet/sus", r"Sum_SHTrumpet_sus_(?P<note>[A-G]#?\d)_v3_rr1\.wav")
        self.trombone = Voice(f"{brass}/Tenor Trombone/stac", r"tenortbn_stac_(?P<note>[A-G]#?\d)_(?P<layer>v[34])_rr\d\.wav")
        self.trombone_long = Voice(f"{brass}/Tenor Trombone/sus", r"tenortbn_sus_(?P<note>[A-G]#?\d)_(?P<layer>v[23])_1\.wav")
        self.horn = Voice(f"{brass}/F Horn/sus", r"MOHorn_sus_(?P<note>[A-G]#?\d)_v3_1\.wav")
        strings = r"\w*[Ss]pic_(?P<note>[A-G]#?\d)_v2_(?:rr|RR)\d\.wav"
        self.violins = Voice("orchestra/Strings/Violin Section/Spic", strings)
        self.violas = Voice("orchestra/Strings/Viola Section/spic", strings)
        self.cellos = Voice("orchestra/Strings/Cello Section/spic", strings)
        self.glock = Voice("orchestra/Percussion/Glock", r"glock_medium_(?P<note>[A-G]\d)\.wav", bar=True)
        self.timpani = Drums("orchestra/Percussion/Timpani", r"Timpani(?P<drum>\d)_Hit_v[34]_rr\d_Sum\.wav")
        self.gong = Shots("orchestra/VSCO 1 Percussion/varMetal/Gong", r"gong_hit_ff?\.wav")
        self.clap = Shots("percussion", r"Clap_rr\d+\.wav")
        self.tambourine = Shots("percussion", r"Tamb1_Hit_(?P<layer>v\d)_rr\d_Mid\.wav")
        self.anvil = Shots("percussion", r"Anvil_Hit[123]_(?P<layer>v[23])_rr\d_Mid\.wav")
