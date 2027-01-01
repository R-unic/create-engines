"""The mixing desk for the film's music (score.py): a channel for each instrument, the guitar amps, the room and the master.

What reaches it is already even (band.py), so the balance is the faders below and nothing else. Each channel is given its own
part of the range: the kick and the bass share the bottom by taking turns, the guitars stand at the sides and step back for
the tune, and what has no business in the bass is cut there. The master rides each act to its own loudness (ACTS), so the
music climbs by design and not by how many are playing.
"""
import numpy as np
from scipy import signal

from media import RATE
from meter import BLOCK, gain, limited, loudness, pressed

# channel: (fader in dB, share sent to the room)
FADERS = dict(kick=(3.5, 0.02), snare=(3.0, 0.12), toms=(2.5, 0.12), cymbals=(-3.5, 0.05), bass=(3.5, 0.0),
              guitar_left=(-9.0, 0.07), guitar_right=(-9.0, 0.07), clean=(1.0, 0.22), solo_high=(-6.5, 0.16), solo_low=(-9.0, 0.16),
              alto=(1.5, 0.2), bari=(0.5, 0.08), brass=(1.0, 0.22),
              horns=(-4.5, 0.25), strings=(-1.5, 0.25), glock=(3.5, 0.25), timpani=(4.0, 0.2), gong=(-3.0, 0.1),
              percussion=(-2.0, 0.14))
# act: its loudness in LUFS
ACTS = dict(intro=-19.5, build=-18.5, catch=-15.5, drive=-16.5, work=-14.5, bench=-20.5, packed=-15.0, train=-13.0,
            title=-14.0, sting=-14.0, tag=-20.0)
# channel: how much of it an echo gives back, each repeat softer and duller than the last
ECHOES = dict(clean=0.38, solo_high=0.2, solo_low=0.2, alto=0.2)
CEILING = 0.84


def band_pass(x, low=None, high=None, order=2):
    if low:
        x = signal.sosfilt(signal.butter(order, low, "highpass", fs=RATE, output="sos"), x, axis=0)
    if high:
        x = signal.sosfilt(signal.butter(order, high, "lowpass", fs=RATE, output="sos"), x, axis=0)
    return x


def peak(x, hz, decibels, q=1.0):
    """A bell of `decibels` at `hz`."""
    a = 10 ** (decibels / 40)
    w = 2 * np.pi * hz / RATE
    alpha = np.sin(w) / (2 * q)
    b = [1 + alpha * a, -2 * np.cos(w), 1 - alpha * a]
    den = [1 + alpha / a, -2 * np.cos(w), 1 - alpha / a]
    return signal.lfilter(np.array(b) / den[0], np.array(den) / den[0], x, axis=0)


def shelf(x, hz, decibels):
    """Everything above `hz` up by `decibels`, gently."""
    high = signal.sosfilt(signal.butter(1, hz, "highpass", fs=RATE, output="sos"), x, axis=0)
    return x + high * (gain(decibels) - 1)


def amp(x, drive):
    """A guitar amplifier and its cabinet: the lows cut before the drive, a soft clip, and a speaker's narrow range. The
    drive depends on how hard the strings are struck, as on a real one, so a muted stroke is cleaner than a ringing chord."""
    x = peak(band_pass(x, low=120), 900, 4.0, 0.7)
    x = np.tanh(drive * x / 0.35 + 0.12) - np.tanh(0.12)  # not quite even, as a valve is not
    x = band_pass(band_pass(x, low=100), high=5200, order=4)
    return 0.35 * peak(x, 350, -3.0, 0.9)


def lead_amp(x, drive):
    """The same amplifier turned up for a tune: evened out first, so that a note sings on instead of dying away."""
    x = pressed(band_pass(x, low=180), -30, 5, 0.006, 0.2)
    x = peak(x, 1100, 5.0, 0.7)
    x = np.tanh(drive * x / 0.2 + 0.1) - np.tanh(0.1)
    x = band_pass(band_pass(x, low=220), high=4600, order=4)
    return 0.3 * peak(peak(x, 420, -3.0, 0.9), 2300, 2.5, 0.9)


def echoed(x, seconds, level):
    """`x` with its echoes, which change sides as they come."""
    out, repeat = x.copy(), x
    step = int(seconds * RATE)
    for _ in range(3):
        repeat = band_pass(np.pad(repeat, ((step, 0), (0, 0)))[: len(x), ::-1], low=250, high=3200, order=1) * level
        out += repeat
    return out


def room(seed=11):
    """A wooden hall's echo: a few early walls and a tail that loses its top as it dies."""
    rng = np.random.default_rng(seed)
    n = int(1.1 * RATE)
    t = np.arange(n) / RATE
    tail = band_pass(rng.standard_normal((n, 2)) * np.exp(-t / 0.2)[:, None], low=300, high=6000)
    tail[: int(0.018 * RATE)] = 0
    for delay, level, side in ((0.011, 0.9, 0), (0.017, 0.8, 1), (0.026, 0.6, 0), (0.034, 0.55, 1)):
        tail[int(delay * RATE), side] += level * 6
    return tail / np.sqrt((tail ** 2).sum(axis=0).max())


def shaped(name, x):
    """A channel's own equaliser and compressor."""
    if name == "kick":
        x = peak(peak(peak(band_pass(x, low=38), 62, 3.0, 1.1), 320, -5.0, 0.9), 3500, 3.0, 0.9)
        return pressed(x, -16, 3, 0.012, 0.1)
    if name == "snare":
        return pressed(peak(peak(band_pass(x, low=110), 200, 2.0), 4500, 2.0, 0.8), -18, 3, 0.01, 0.12)
    if name == "toms":
        return pressed(peak(band_pass(x, low=60), 420, -4.0, 0.9), -16, 3, 0.012, 0.15)
    if name == "cymbals":
        return pressed(band_pass(x, low=400), -26, 2.5, 0.004, 0.12)
    if name == "bass":
        x = pressed(band_pass(x, low=40), -24, 4, 0.012, 0.14)
        x = 0.3 * np.tanh(x / 0.3)
        return peak(peak(peak(band_pass(x, high=4500), 85, 3.5, 0.8), 260, -2.0), 900, 3.0, 0.9)
    if name.startswith("guitar"):
        return amp(x, 2.6 if name == "guitar_left" else 2.1)
    if name == "clean":
        return shelf(pressed(peak(band_pass(x, low=150), 300, -2.0), -24, 3, 0.008, 0.15), 3500, 3.0)
    if name.startswith("solo"):
        return lead_amp(x, 3.2 if name == "solo_high" else 2.6)
    if name == "alto":
        return shelf(pressed(peak(peak(band_pass(x, low=150), 480, -2.0, 0.9), 1800, 2.0, 0.8), -24, 3, 0.012, 0.18), 5000, 2.0)
    if name == "bari":
        return pressed(peak(peak(band_pass(x, low=75), 300, -2.5, 0.9), 1400, 3.0, 0.8), -24, 3, 0.01, 0.14)
    if name == "brass":
        return peak(pressed(band_pass(x, low=130), -24, 3, 0.012, 0.18), 1200, -1.5, 0.8)
    if name == "horns":
        return band_pass(pressed(x, -26, 2.5, 0.03, 0.25), low=140, high=3000)
    if name == "strings":
        return shelf(pressed(band_pass(x, low=170), -26, 3, 0.01, 0.15), 5000, 2.0)
    if name == "glock":
        return pressed(band_pass(x, low=500, high=11000), -28, 3, 0.002, 0.15)
    if name == "timpani":
        return pressed(peak(band_pass(x, low=50), 250, -2.0), -18, 3, 0.015, 0.2)
    return band_pass(x, low=60 if name == "gong" else 280)


class Desk:
    def __init__(self, seconds, echo):
        """A desk for a track `seconds` long, whose echoes come `echo` seconds apart."""
        self.length, self.echo = int(seconds * RATE), echo
        self.buses = {name: np.zeros((self.length, 2)) for name in FADERS}

    def add(self, bus, at, sound, level=0.0, pan=0.0):
        """Mixes `sound` on to a channel from `at` seconds, `level` dB up or down, `pan` from -1 (left) to 1."""
        a = int(at * RATE)
        if a < 0:
            sound, a = sound[-a:], 0
        end = min(self.length, a + len(sound))
        if end <= a:
            return
        # As loud at the side as in the middle
        sides = np.array([np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4)]) * np.sqrt(2)
        self.buses[bus][a:end] += sound[: end - a] * gain(level) * sides

    def channels(self):
        """Every channel that plays, shaped, at its fader and stepping back for the ones it makes room for."""
        out = {name: shaped(name, x) * gain(FADERS[name][0]) for name, x in self.buses.items() if np.any(x)}
        if "kick" in out and "bass" in out:
            out["bass"] = pressed(out["bass"], -28, 1.6, 0.004, 0.09, key=out["kick"])
        for name, level in ECHOES.items():
            if name in out:
                out[name] = echoed(out[name], self.echo, level)
        tunes = [out[name] for name in ("solo_high", "alto") if name in out]
        if tunes:
            for name in ("guitar_left", "guitar_right", "strings", "horns", "glock"):
                if name in out:
                    out[name] = pressed(out[name], -34, 1.35, 0.03, 0.25, key=sum(tunes))
        return out

    def mixed(self, acts):
        """The finished track. `acts` is (act, seconds it starts, seconds it lasts), which the master rides."""
        dry, send = np.zeros((self.length, 2)), np.zeros((self.length, 2))
        for name, x in self.channels().items():
            dry += x
            send += x * FADERS[name][1]
        hall = room()
        for side in range(2):
            dry[:, side] += signal.fftconvolve(send[:, side], hall[:, side])[: self.length]
        dry = shelf(peak(band_pass(dry, low=32), 480, -1.5, 0.8), 6500, 3.5)
        ride = np.zeros(self.length // BLOCK + 1)
        for act, at, seconds in acts:
            part = slice(int(at * RATE), int((at + seconds) * RATE))
            ride[part.start // BLOCK: part.stop // BLOCK] = np.clip(ACTS[act] - loudness(dry[part]), -9, 9)
        width = int(0.12 * RATE / BLOCK)
        ride = np.convolve(np.pad(ride, width, mode="edge"), np.ones(width) / width, mode="same")[width:-width]
        dry = dry * gain(np.interp(np.arange(self.length), np.arange(len(ride)) * BLOCK, ride))[:, None]
        # The glue: a slow, light hand on everything
        return limited(pressed(dry, -14, 1.4, 0.025, 0.2), CEILING)
