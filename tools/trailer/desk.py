"""The mixing desk for the film's music (score.py): a bus for each instrument, the guitar amps, the room and the master.

Each bus is brought to its own level where it is sounding, so the balance is set here and not by how loud a library was
recorded.
"""
import numpy as np
from scipy import signal

from media import RATE

# bus: (level in dBFS where it sounds, share sent to the room)
BUSES = dict(drums=(-17.0, 0.10), bass=(-19.5, 0.02), guitar_left=(-23.0, 0.08), guitar_right=(-23.0, 0.08),
             clean=(-22.0, 0.28), brass=(-18.0, 0.22), horns=(-25.0, 0.3), strings=(-23.0, 0.3), glock=(-26.0, 0.35),
             hits=(-19.0, 0.3), percussion=(-27.0, 0.18))
LEVEL = -16.0  # the whole track's, where it is sounding


def rms(x, floor=1e-3):
    """The level of a track where it is sounding: the power of its tenth-of-a-second blocks above the floor."""
    block = RATE // 10
    mono = x.mean(axis=1)
    power = (mono[: len(mono) // block * block].reshape(-1, block) ** 2).mean(axis=1)
    loud = power[power > floor ** 2]
    return float(np.sqrt(loud.mean())) if len(loud) else 0.0


def band_pass(x, low=None, high=None, order=2):
    if low:
        x = signal.sosfilt(signal.butter(order, low, "highpass", fs=RATE, output="sos"), x, axis=0)
    if high:
        x = signal.sosfilt(signal.butter(order, high, "lowpass", fs=RATE, output="sos"), x, axis=0)
    return x


def peak(x, hz, gain, q=1.0):
    """A bell of `gain` dB at `hz`."""
    a = 10 ** (gain / 40)
    w = 2 * np.pi * hz / RATE
    alpha = np.sin(w) / (2 * q)
    b = [1 + alpha * a, -2 * np.cos(w), 1 - alpha * a]
    den = [1 + alpha / a, -2 * np.cos(w), 1 - alpha / a]
    return signal.lfilter(np.array(b) / den[0], np.array(den) / den[0], x, axis=0)


def shelf(x, hz, gain):
    """Everything above `hz` up by `gain` dB, gently."""
    high = signal.sosfilt(signal.butter(1, hz, "highpass", fs=RATE, output="sos"), x, axis=0)
    return x + high * (10 ** (gain / 20) - 1)


def amp(x, drive):
    """A guitar amplifier and its cabinet: the lows cut before the drive, a soft clip, and a speaker's narrow range."""
    x = band_pass(x, low=110)
    x = peak(x, 900, 4.0, 0.7)
    x = x / max(1e-9, np.percentile(np.abs(x), 99.5))
    x = np.tanh(drive * x + 0.12) - np.tanh(0.12)  # not quite even, as a valve is not
    x = band_pass(x, low=90)
    x = band_pass(x, high=4800, order=4)
    x = peak(x, 420, -3.0, 1.0)
    return peak(x, 2400, 3.5, 1.2)


def compressed(x, threshold, ratio, smooth=0.06):
    """Holds what is over `threshold` (dBFS) back by `ratio`."""
    a = np.exp(-1.0 / (smooth * RATE))
    power = signal.lfilter([1 - a], [1, -a], (x ** 2).mean(axis=1))
    # Read a little ahead, so a hit is caught as it lands and not after it
    ahead = int(0.008 * RATE)
    power = np.concatenate([power[ahead:], np.repeat(power[-1:], ahead)])
    level = 10 * np.log10(np.maximum(power, 1e-10))
    return x * (10 ** (-np.maximum(0, level - threshold) * (1 - 1 / ratio) / 20))[:, None]


def room(seed=11):
    """A wooden hall's echo: a few early walls and a tail that loses its top as it dies."""
    rng = np.random.default_rng(seed)
    n = int(1.3 * RATE)
    t = np.arange(n) / RATE
    tail = rng.standard_normal((n, 2)) * np.exp(-t / 0.22)[:, None]
    tail = band_pass(tail, low=280, high=6500)
    tail[: int(0.018 * RATE)] = 0
    for delay, gain, side in ((0.011, 0.9, 0), (0.017, 0.8, 1), (0.026, 0.6, 0), (0.034, 0.55, 1)):
        tail[int(delay * RATE), side] += gain * 6
    return tail / np.sqrt((tail ** 2).sum(axis=0).max())


class Desk:
    def __init__(self, seconds):
        self.length = int(seconds * RATE)
        self.buses = {name: np.zeros((self.length, 2)) for name in BUSES}

    def add(self, bus, at, sound, gain=1.0, pan=0.0):
        """Mixes `sound` on to a bus from `at` seconds, `pan` from -1 (left) to 1."""
        a = int(at * RATE)
        if a < 0:
            sound, a = sound[-a:], 0
        end = min(self.length, a + len(sound))
        if end <= a:
            return
        sides = np.array([min(1.0, 1.0 - pan), min(1.0, 1.0 + pan)])
        self.buses[bus][a:end] += sound[: end - a] * gain * sides

    def _processed(self, name):
        x = self.buses[name]
        if not np.any(x):
            return x
        if name == "guitar_left":
            x = amp(x, 3.2)
        elif name == "guitar_right":
            x = amp(x, 2.4)
        elif name == "bass":
            x = band_pass(x, low=38)
            x = np.tanh(1.8 * x / max(1e-9, np.percentile(np.abs(x), 99.5)))
            x = peak(band_pass(x, high=5000), 800, 2.5, 0.9)
        elif name == "drums":
            x = band_pass(x, low=32)
            x = x / max(1e-9, np.percentile(np.abs(x), 99.9))
            x = x + 0.7 * compressed(x, -24, 6.0, smooth=0.03)  # a squashed copy underneath, for weight
            x = shelf(peak(x, 70, 2.5, 1.0), 6000, 2.5)
        elif name in ("brass", "horns"):
            x = shelf(band_pass(x, low=120), 3500, 3.0 if name == "brass" else 0.0)
        elif name == "clean":
            x = shelf(band_pass(x, low=140), 4000, 2.0)
        elif name in ("strings", "percussion", "glock"):
            x = band_pass(x, low=180)
        level = rms(x)
        return x * (10 ** (BUSES[name][0] / 20) / level) if level else x

    def mixed(self):
        """The finished track."""
        dry = np.zeros((self.length, 2))
        send = np.zeros((self.length, 2))
        for name, (_, share) in BUSES.items():
            x = self._processed(name)
            dry += x
            send += x * share
        hall = room()
        for side in range(2):
            dry[:, side] += signal.fftconvolve(send[:, side], hall[:, side])[: self.length]
        dry = band_pass(dry, low=30)
        dry = shelf(dry, 7500, 2.0)
        dry *= 10 ** (LEVEL / 20) / max(1e-9, rms(dry))
        dry = compressed(dry, LEVEL + 3, 2.5)
        dry *= 10 ** (LEVEL / 20) / max(1e-9, rms(dry))
        # A soft ceiling: untouched below 0.7, and never over 0.95
        over = np.maximum(0, np.abs(dry) - 0.7)
        return np.sign(dry) * (np.minimum(np.abs(dry), 0.7) + 0.25 * np.tanh(over / 0.25))
