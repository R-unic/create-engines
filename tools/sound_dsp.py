"""The sample rate and the few filters every synthesized sound uses."""
import numpy as np
from scipy import signal

SR = 44100


def band(noise, low, high, order=3):
    sos = signal.butter(order, [low, high], btype="bandpass", fs=SR, output="sos")
    return signal.sosfilt(sos, noise)


def lowpass(noise, cutoff, order=3):
    return signal.sosfilt(signal.butter(order, cutoff, btype="lowpass", fs=SR, output="sos"), noise)


def highpass(noise, cutoff, order=2):
    return signal.sosfilt(signal.butter(order, cutoff, btype="highpass", fs=SR, output="sos"), noise)


def struck(rng, n, at, shape, count, decay, spread=0.6, attack=0.0007):
    """A piece of metal struck `at` seconds into `n` samples: `count` unrelated modes that die almost at once, which is what a
    clank or a tick is. A few modes, or long ones, are a bell. `shape` is [(hz, dB), ...], how strong the metal is across the
    range; `decay` the usual mode's time constant in seconds, `spread` how far the modes' own differ from it (log-normal)."""
    t = np.arange(n) / SR - at
    after = np.maximum(t, 0)
    hz, db = np.log2([h for h, _ in shape]), [d for _, d in shape]
    out = np.zeros(n)
    for _ in range(count):
        f = rng.uniform(hz[0], hz[-1])
        level = 10 ** (np.interp(f, hz, db) / 20) * rng.rayleigh(0.8)
        # Higher modes die sooner
        tau = decay * np.exp(spread * rng.standard_normal()) * (2 ** (hz.mean() - f)) ** 0.35
        out += level * np.sin(2 * np.pi * 2 ** f * after + rng.uniform(0, 2 * np.pi)) * np.exp(-after / tau)
    return out * (t >= 0) * np.minimum(after / attack, 1) / np.sqrt(count)


def finish(mix, peak=0.9):
    return mix / np.max(np.abs(mix)) * peak
