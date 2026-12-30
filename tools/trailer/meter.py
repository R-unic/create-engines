"""How loud a sound is to an ear, and what holds it in place: the loudness of broadcasting (ITU-R BS.1770, in LUFS), a
compressor and a limiter. Shared by the music's instruments (band.py), its mixing desk (desk.py) and the film's cut (film_cut.py).
"""
import numpy as np
from scipy import signal

from media import RATE

BLOCK = 64  # samples between two readings of a compressor
# BS.1770's two filters at 48 kHz: a head's lift of the treble, and an ear's deafness to the deepest bass
HEAD = ((1.53512485958697, -2.69169618940638, 1.19839281085285), (1, -1.69065929318241, 0.73248077421585))
EAR = ((1, -2, 1), (1, -1.99004745483398, 0.99007225036621))


def _power(x):
    heard = signal.lfilter(*EAR, signal.lfilter(*HEAD, x, axis=0), axis=0)
    return (heard ** 2).sum(axis=1)


def _windows(power, seconds, step):
    """The mean power of windows `seconds` long, `step` seconds apart."""
    size, hop = int(seconds * RATE), int(step * RATE)
    if len(power) <= size:
        return np.array([power.sum() / size])
    total = np.concatenate([[0.0], np.cumsum(power)])
    first = np.arange(0, len(power) - size + 1, hop)
    return (total[first + size] - total[first]) / size


def loudness(x):
    """A stereo sound's loudness in LUFS where it sounds: silence and what is 10 below the rest is left out."""
    power = _windows(_power(x), 0.4, 0.1)
    power = power[power > 10 ** (-69.3 / 10)]
    if not len(power):
        return -99.0
    power = power[power > 0.1 * power.mean()]
    return float(-0.691 + 10 * np.log10(power.mean()))


def strike(x):
    """The loudness of a single note or hit: its loudest tenth of a second."""
    return float(-0.691 + 10 * np.log10(_windows(_power(x[: int(0.6 * RATE)]), 0.1, 0.01).max() + 1e-12))


def gain(decibels):
    return 10 ** (decibels / 20)


def _followed(wanted, attack, release):
    """A gain in dB that goes down over `attack` seconds and comes back over `release`."""
    down, up = (np.exp(-BLOCK / RATE / max(1e-5, t)) for t in (attack, release))
    out, now = np.empty(len(wanted)), 0.0
    for i, want in enumerate(wanted.tolist()):
        k = down if want < now else up
        now = want + (now - want) * k
        out[i] = now
    return out


def _applied(x, decibels):
    at = np.arange(len(x))
    return x * gain(np.interp(at, np.arange(len(decibels)) * BLOCK + BLOCK / 2, decibels))[:, None]


def _blocks(x):
    """The samples in rows of BLOCK, the last padded out."""
    level = np.abs(x).max(axis=1)
    return np.pad(level, (0, -len(level) % BLOCK)).reshape(-1, BLOCK)


def pressed(x, threshold, ratio, attack=0.01, release=0.12, key=None):
    """A compressor: what is over `threshold` dBFS is held back by `ratio`. With a `key` it is that sound's level that counts,
    so one instrument makes room for another."""
    level = 10 * np.log10((_blocks(x if key is None else key) ** 2).mean(axis=1) + 1e-10)
    return _applied(x, _followed(-np.maximum(0, level - threshold) * (1 - 1 / ratio), attack, release))


def limited(x, ceiling=0.8, release=0.15):
    """Nothing over `ceiling`: the gain is already down when a peak comes, so the peak is not clipped."""
    peaks = _blocks(x).max(axis=1)
    wanted = -np.maximum(0, 20 * np.log10(np.maximum(peaks, 1e-9) / ceiling))
    ahead = 6  # blocks, 8 ms
    padded = np.pad(wanted, (ahead, ahead), mode="edge")
    wanted = np.lib.stride_tricks.sliding_window_view(padded, 2 * ahead + 1).min(axis=1)
    return np.clip(_applied(x, _followed(wanted, 0.0015, release)), -ceiling, ceiling)
