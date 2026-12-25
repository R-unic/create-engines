"""Hot metal ticking as it cools, for generate_sounds.py (imported as tick_sounds).

A tick is a joint that has been held by friction letting go: many short unrelated modes, not a note. Set beside recordings of
a cast-iron stove, two ovens, a flue pipe, a sheet-metal roof, a sauna stove and sheet metal in the sun (docs/DESIGN.md; none
ships), a tick has 20 to 90 modes spread evenly over 1.5 to 10 kHz, the usual one gone in 2 ms and the longest in 6, and
often slips again once or twice within a few hundredths. The one before it was a single 3 kHz tone ringing for 17 ms, which is
a glass. Three metals, two takes of each:

  metal_tick1..2   the iron of a block, as the stove
  metal_tick3..4   an exhaust pipe, lower and a little longer, as the sheet metal in the sun
  metal_tick5..6   a thin heat shield, high and dry, as the flue
"""
import numpy as np

from sound_dsp import SR, finish, struck

IRON = [(1300, -19), (1900, -9), (2600, -1), (4000, -1), (6400, -3), (9000, -7), (13000, -14)]
PIPE = [(1000, -12), (1500, -3), (2200, 0), (3200, -4), (5000, -6), (8000, -8), (12000, -16)]
SHIELD = [(1800, -14), (3000, -8), (4500, -3), (7000, -2), (10000, 0), (13000, -4)]


def metal_tick(seed, metal, decay, slips):
    """One tick of `metal`: the slip, and the smaller ones after it at `slips`, [(seconds, level), ...]."""
    rng = np.random.default_rng(seed)
    n = int(0.12 * SR)
    mix = np.zeros(n)
    for at, level in [(0.0, 1.0)] + slips:
        mix += level * struck(rng, n, at, metal, 90, decay, attack=0.0005)
        # What is left once the edge has gone: the part itself, faint
        mix += 0.07 * level * struck(rng, n, at, metal, 20, 3 * decay)
    return finish(mix, 0.8)


SOUNDS = {
    "metal_tick1": lambda: metal_tick(67, IRON, 0.0022, [(0.011, 0.3)]),
    "metal_tick2": lambda: metal_tick(71, IRON, 0.0026, [(0.007, 0.45), (0.026, 0.2)]),
    "metal_tick3": lambda: metal_tick(73, PIPE, 0.0030, [(0.017, 0.35)]),
    "metal_tick4": lambda: metal_tick(79, PIPE, 0.0026, []),
    "metal_tick5": lambda: metal_tick(83, SHIELD, 0.0016, [(0.005, 0.4), (0.019, 0.25)]),
    "metal_tick6": lambda: metal_tick(89, SHIELD, 0.0019, []),
}
