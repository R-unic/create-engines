"""The film cut's music: an original tune in D for a rock band with saxophones and brass, played on the free recordings of
samples.py.

It is written to the cut. Each piece of film/cut.txt belongs to an act (`act=`), and each act is played for as long as its
pieces run: the riff arrives with the running engine, the tune when the machines go to work, everything goes up a tone as the
train leaves, the big chord lands as the title's top word does, and the music stops where the cut says `silent`. Change the
cut and the music follows it.

Who does what: the guitars, bass and baritone saxophone play the riff together; two lead guitars in harmony carry the tune,
and the alto saxophone takes it over once; trumpets and trombone only answer them, in the gaps. The players are not exact, but
they are together: the whole band leans forward and back over a beat or two, and each is a few milliseconds off that. The seed
is fixed, so a cut renders the same each time.
"""
from typing import NamedTuple

import numpy as np

from band import Band
from desk import Desk
from media import RATE

BPM = 96
BEAT = 60.0 / BPM
STEP = BEAT / 4  # a sixteenth; a bar is sixteen of them
SWING = 0.014  # seconds the offbeat sixteenths come late

# chord: (root's pitch class, semitones to its third)
CHORDS = dict(D=(2, 4), C=(0, 4), G=(7, 4), A=(9, 4), Em=(4, 3), Bm=(11, 3))
# The riff, as "note:sixteenths" where a guitar plays it, and the chord over each half of the bar
RIFF = (
    ("D3:3 D3:1 r:2 F#3:2 G3:2 A3:3 r:1 C4:2", ("D", "D")),
    ("D3:3 D3:1 r:2 F#3:2 G3:3 F#3:1 E3:2 D3:2", ("D", "D")),
    ("G3:3 G3:1 r:2 B3:2 C4:2 D4:3 r:1 B3:2", ("G", "G")),
    ("C4:3 C4:1 r:2 B3:2 A3:3 G3:1 F#3:2 E3:2", ("C", "A")),
)
# The tune: four bars, each with a gap the horns answer in
HOOK = (
    ("F#5:3 G5:3 A5:4 r:2 A5:2 B5:2", ("D", "D")),
    ("C6:3 B5:3 G5:4 r:2 D5:2 E5:2", ("C", "G")),
    ("F#5:3 G5:3 A5:4 r:2 F#5:2 D5:2", ("D", "Bm")),
    ("B4:2 D5:2 G5:3 F#5:1 E5:4 C#5:4", ("G", "A")),
)
# The second tune, for the train: longer notes over faster drums
SOAR = (
    ("B5:6 A5:1 B5:1 D6:4 B5:4", ("G", "G")),
    ("A5:6 G5:1 F#5:1 A5:4 D5:4", ("D", "D")),
    ("B5:6 C#6:2 D6:4 C#6:2 B5:2", ("Bm", "Bm")),
    ("C#6:6 B5:1 C#6:1 D6:4 C#6:4", ("A", "A")),
)
# act: semitones everything is played higher
KEYS = dict(train=2, title=2, tag=2)


class Piece(NamedTuple):
    at: float  # seconds into the cut
    seconds: float
    act: str
    silent: bool


def midi(name):
    """A note's name (F#5) as a MIDI number."""
    step = dict(C=0, D=2, E=4, F=5, G=7, A=9, B=11)[name[0]] + name.count("#")
    return 12 * (int(name[-1]) + 1) + step


def phrase(bar, steps=16):
    """A written bar, or its first `steps`, as (sixteenth it starts on, sixteenths it lasts, MIDI note)."""
    at = 0
    for word in bar.split():
        name, long = word.split(":")
        if name != "r" and at < steps:
            yield at, min(int(long), steps - at), midi(name)
        at += int(long)


def bass_note(chord):
    """The chord's root where a bass plays it: A1 to G#2."""
    return 33 + (CHORDS[chord][0] - 9) % 12


def guitar_note(chord):
    """The chord's root where a guitar plays it: G2 to F#3."""
    return 43 + (CHORDS[chord][0] - 7) % 12


def tones(chord, above):
    """The chord's three notes, stacked from its root at or above the MIDI note `above`."""
    pitch, third = CHORDS[chord]
    root = above + (pitch - above) % 12
    return root, root + third, root + 7


def under(note, chord):
    """A second voice a third or so below `note`: a note of the chord if one is near, else of the scale."""
    pitch, third = CHORDS[chord]
    held = {pitch, (pitch + third) % 12, (pitch + 7) % 12}
    scale = {2, 4, 6, 7, 9, 11, 0 if chord == "C" else 1}
    for wanted in (held, scale):
        for down in (3, 4, 5):
            if (note - down) % 12 in wanted:
                return note - down
    return note - 5


def bend(seconds, scoop=0.0, vibrato=0.0, rate=5.4):
    """How a player bends a held note, in semitones sample by sample: up into it from `scoop` below, then a vibrato that
    only starts once the note has settled."""
    t = np.arange(int((seconds + 0.3) * RATE)) / RATE
    settled = np.clip((t - 0.22) / 0.25, 0, 1)
    return -scoop * np.clip(1 - t / 0.08, 0, 1) ** 1.5 + vibrato * settled * np.sin(2 * np.pi * rate * (t - 0.22))


class Score:
    def __init__(self, band, desk, seed=5):
        self.band, self.desk = band, desk
        self.rng = np.random.default_rng(seed)
        self.start = 0.0  # where the section being played starts, in seconds
        self.up = 0  # semitones the section is played higher
        # How far the whole band is ahead or behind, beat by beat
        sway, self.sway = 0.0, []
        for _ in range(int(desk.length / RATE / BEAT) + 2):
            sway = 0.7 * sway + self.rng.normal(0, 0.0028)
            self.sway.append(sway)

    # --- the players ---------------------------------------------------------------------------------------------------

    def when(self, step, lag=0.0, loose=0.003):
        """When a player lands on a sixteenth of the section: swung, with the band, and never quite to the grid."""
        swing = SWING if int(step) % 2 else 0.0
        at = self.start + step * STEP
        return max(0.0, at + swing + lag + np.interp(at / BEAT, np.arange(len(self.sway)), self.sway) + self.rng.normal(0, loose))

    def felt(self, velocity):
        return float(np.clip(velocity * (1 + self.rng.normal(0, 0.05)), 0.05, 1.0))

    # drum: (channel, dB beside the others on it, where it stands, seconds its player is ahead or behind)
    KIT = dict(kick=("kick", 0, 0.0, -0.002), snare=("snare", 0, 0.05, 0.005), hat=("cymbals", 0, 0.3, -0.003),
               hat_half=("cymbals", 0, 0.3, -0.003), hat_open=("cymbals", 1, 0.3, -0.003), crash=("cymbals", 7, -0.35, 0.0),
               ride=("cymbals", 1, 0.35, -0.002), tom_high=("toms", 0, -0.25, 0.0), tom_low=("toms", 0, 0.3, 0.0))

    def drum(self, name, step, velocity):
        channel, level, pan, lag = self.KIT[name]
        self.desk.add(channel, self.when(step, lag), self.band.kit.hit(name, self.felt(velocity)), level, pan)

    def swell(self, step, long=8, velocity=0.7):
        """A crash played backwards, sucked into the sixteenth `step`."""
        sound = self.band.kit.hit("crash", 0.95)[:int(long * STEP * RATE)][::-1].copy()
        sound *= np.linspace(0, 1, len(sound))[:, None] ** 1.3
        self.desk.add("cymbals", self.start + step * STEP - len(sound) / RATE, sound * velocity, 8, 0.1)

    def perc(self, name, step, velocity):
        level, pan = dict(clap=(0, -0.3), tambourine=(-3, 0.45), anvil=(3, 0.35))[name]
        self.desk.add("percussion", self.when(step, 0.002, 0.005), getattr(self.band, name).hit(self.felt(velocity)), level, pan)

    def bass(self, step, long, note, velocity):
        velocity = self.felt(velocity)
        layer = "f" if velocity > 0.75 else "mf"
        sound = self.band.bass.play(note + self.up, long * STEP * 0.92, velocity, layer=layer)
        self.desk.add("bass", self.when(step, 0.006), sound)

    def strum(self, step, long, root, velocity, open_=False, shape=(0, 7, 12)):
        """Both rhythm guitars on one chord or note: the left and the right are two players, so neither copies the other."""
        down = int(step) % 4 < 2
        for side, (name, pan) in enumerate((("guitar_left", -0.8), ("guitar_right", 0.8))):
            voice = (self.band.ring if open_ else self.band.chug)[side]
            at = self.when(step, 0.004 if side else -0.003, 0.005)
            for n, interval in enumerate(shape if down else shape[::-1]):
                sound = voice.play(root + interval + self.up, long * STEP * (0.95 if open_ else 0.7), self.felt(velocity), 0.04)
                self.desk.add(name, at + n * (0.007 + 0.002 * side), sound, pan=pan)

    def pick(self, step, long, note, velocity, pan=-0.25):
        """One clean, ringing guitar note; the desk sends it round an echo."""
        sound = self.band.ring[int(step) % 2].play(note + self.up, long * STEP, self.felt(velocity), 0.25)
        self.desk.add("clean", self.when(step), sound, pan=pan)

    def solo(self, step, written, chords, steps=16, velocity=0.95, both=True):
        """A bar of the tune on the two lead guitars. A note that follows close on its neighbour is hammered on and not
        picked, the first after a gap is bent up into, and a long one gets a vibrato."""
        notes = list(phrase(written, steps))
        for side in range(2 if both else 1):
            ended, last = -1, None
            for at, long, note in notes:
                played = under(note, chords[min(1, at // 8)]) if side else note
                tied = at == ended and abs(played - last) in (1, 2, 3)
                seconds = long * STEP
                curve = bend(seconds, 0.0 if tied else 1.0 if long >= 3 else 0.35, 0.28 if long >= 4 else 0.0,
                             5.6 if side else 5.2)
                voice = self.band.hammer if tied else self.band.ring[side]
                loud = self.felt(velocity * (1.0 if at % 4 == 0 or long >= 3 else 0.88))
                sound = voice.play(played + self.up, seconds, loud, 0.035, curve=curve)
                self.desk.add(("solo_high", "solo_low")[side], self.when(step + at, 0.009 * side, 0.004), sound,
                              pan=(-0.28, 0.32)[side])
                ended, last = at + long, played

    def alto(self, step, written, steps=16, velocity=0.9, down=12):
        """The same on the alto saxophone, an octave lower unless told."""
        ended, last = -1, None
        for at, long, note in phrase(written, steps):
            tied = at == ended
            seconds = long * STEP * (1.0 if long >= 3 else 0.88)
            curve = bend(seconds, 0.2 if tied else 0.9, 0.3 if long >= 4 else 0.0, 5.0)
            sound = self.band.alto.play(note - down + self.up, seconds, self.felt(velocity), 0.06, curve=curve)
            self.desk.add("alto", self.when(step + at, -0.6 * self.band.alto.lead, 0.005), sound, pan=0.12)
            ended, last = at + long, note

    def baritone(self, step, long, note, velocity):
        voice = self.band.bari if long <= 2 else self.band.bari_long
        sound = voice.play(note + self.up, long * STEP * 0.85, self.felt(velocity), 0.05)
        self.desk.add("bari", self.when(step, 0.004 - 0.6 * voice.lead), sound, pan=-0.12)

    def horn_line(self, step, long, note, velocity, voice="trumpet", pan=0.15, lag=0.0):
        """A brass player: tongued for a short note, held for a long one."""
        short = long <= 2
        instrument = getattr(self.band, voice if short else f"{voice}_long")
        seconds = long * STEP * (0.85 if short else 0.95)
        sound = instrument.play(note + self.up, seconds, self.felt(velocity), 0.05 if short else 0.11)
        # A player starts a slow note early, so that it is heard on the beat
        self.desk.add("brass", self.when(step, lag - 0.8 * instrument.lead, 0.005), sound, pan=pan)

    def horns(self, step, long, chord, velocity=0.85):
        """The horn section on one chord, close together."""
        root, third, fifth = tones(chord, 62)
        for note, pan, lag in ((third, 0.25, 0.0), (fifth, 0.05, 0.004), (root + 12, 0.4, 0.002)):
            self.horn_line(step, long, note, velocity, pan=pan, lag=lag)
        self.horn_line(step, long, root - 12, velocity, "trombone", -0.35)
        self.baritone(step, long, bass_note(chord) + 12, velocity)

    def pad(self, step, long, chord, velocity=0.6):
        root, _, fifth = tones(chord, 50)
        for note, pan in ((root, -0.35), (fifth, 0.35)):
            sound = self.band.horn.play(note + self.up, long * STEP, velocity, 0.25)
            self.desk.add("horns", self.when(step, -0.8 * self.band.horn.lead, 0.01), sound, pan=pan)

    def string(self, section, step, note, velocity, pan):
        voice = dict(violins=self.band.violins, violas=self.band.violas, cellos=self.band.cellos)[section]
        sound = voice.play(note + self.up, 0.35, self.felt(velocity), 0.08)
        self.desk.add("strings", self.when(step, -0.8 * voice.lead, 0.006), sound, pan=pan)

    def bell(self, step, note, velocity, pan=0.3):
        sound = self.band.glock.play(note + self.up, 1.2, self.felt(velocity), 0.2)
        self.desk.add("glock", self.when(step, 0.0, 0.004), sound, pan=pan)

    def boom(self, step, chord, velocity=1.0):
        """A kettledrum on the chord's root."""
        sound = self.band.timpani.play(bass_note(chord) + 12 + self.up, velocity)
        self.desk.add("timpani", self.when(step, -0.004, 0.003), sound, pan=-0.2)

    def stab(self, step, chord, long=2, velocity=0.95):
        """Everyone at once on one chord."""
        self.horns(step, long, chord, 0.9 * velocity)
        self.drum("kick", step, velocity)
        self.drum("crash", step, velocity)
        self.strum(step, max(long, 4), guitar_note(chord), velocity, open_=True)
        self.bass(step, long, bass_note(chord), velocity)
        self.boom(step, chord, velocity)

    # --- the parts -----------------------------------------------------------------------------------------------------

    # style: (the kicks of two bars that take turns, the snares, what keeps time, and how hard on the beat and off it)
    GROOVES = dict(
        light=(((0, 10), (0, 7, 10)), (4, 12), "hat", 0.55, 0.38),
        rock=(((0, 3, 8, 10), (0, 3, 8, 11, 14)), (4, 12), "hat_half", 0.72, 0.5),
        stomp=(((0, 4, 8, 12), (0, 4, 8, 12, 14)), (4, 12), "hat_open", 0.45, 0.72),
        half=(((0, 10), (0, 6)), (8,), "ride", 0.5, 0.36),
        gallop=(((0, 3, 4, 8, 11, 12), (0, 4, 7, 8, 12, 14)), (2, 6, 10, 14), "ride", 0.78, 0.55),
    )

    def beat(self, bar, steps, style, loud=1.0, clap=False, tambourine=False, anvil=False):
        """One bar of drums from sixteenth `bar`, `steps` of them long, in a style."""
        kicks, snares, time, on, off = self.GROOVES[style]
        kicks = kicks[(bar // 16) % len(kicks)]
        for i in range(steps):
            step = bar + i
            if i in kicks:
                self.drum("kick", step, loud * (0.97 if i % 8 == 0 else 0.8))
            if i in snares:
                self.drum("snare", step, loud * (0.65 if style == "light" else 0.94))
                if clap:
                    self.perc("clap", step, 0.75 * loud)
            elif style in ("rock", "stomp") and i in (7, 9, 15) and self.rng.random() < 0.5:
                self.drum("snare", step, 0.17)  # a ghost note
            if i % 2 == 0:
                lifted = style == "rock" and i == 14 and (bar // 16) % 2
                self.drum("hat_open" if lifted else time, step, loud * (on if i % 4 == 0 else off))
            if tambourine and i % 2 == 0:
                self.perc("tambourine", step, (0.75 if i % 4 == 2 else 0.35) * loud)
            if anvil and i in (4, 12):
                self.perc("anvil", step, 0.9 if i == 12 else 0.7)

    # fill: what is hit, as (sixteenths from its start, drum, how hard)
    FILLS = {
        4: (((0, "snare", 0.8), (1, "snare", 0.55), (2, "tom_high", 0.85), (3, "tom_low", 0.95)),
            ((0, "tom_high", 0.85), (1, "tom_high", 0.7), (2, "tom_low", 0.9), (3, "snare", 0.9))),
        8: (((0, "snare", 0.85), (1, "snare", 0.45), (2, "snare", 0.75), (3, "tom_high", 0.8), (4, "tom_high", 0.85), (5, "tom_low", 0.75),
             (6, "tom_low", 0.9), (7, "snare", 0.95)),
            ((0, "snare", 0.9), (3, "snare", 0.85), (4, "tom_high", 0.85), (5, "tom_high", 0.65), (6, "tom_low", 0.95), (7, "tom_low", 0.85))),
    }

    def fill(self, first, steps, which=0):
        """A drummer's run into what comes next."""
        for at, name, velocity in self.FILLS[steps][which]:
            self.drum(name, first + at, velocity)
        for at in range(0, steps, 4):
            self.drum("kick", first + at, 0.75)

    def riff(self, bar, steps, n, loud=1.0, sax=True, guitars=True):
        """One bar of the riff, by everyone who plays low."""
        written, _ = RIFF[n]
        for at, long, note in phrase(written, steps):
            hard = loud * (0.97 if at % 8 == 0 else 0.86)
            if guitars:
                self.strum(bar + at, long, note, hard, open_=long >= 3, shape=(0, 7) if long >= 2 else (0,))
            self.bass(bar + at, long, note - 12, hard)
            if sax:
                self.baritone(bar + at, long, note - 12, 0.9 * hard)

    def walk(self, bar, steps, chords, loud=1.0, busy=True):
        """One bar of bass under the tune."""
        shape = ((0, 0, 3, 1.0), (3, 0, 1, 0.65), (4, 12, 2, 0.8), (6, 7, 2, 0.75)) if busy else ((0, 0, 6, 0.9), (6, 12, 2, 0.6))
        for half, chord in enumerate(chords):
            for at, interval, long, velocity in shape:
                if half * 8 + at < steps:
                    self.bass(bar + half * 8 + at, long, bass_note(chord) + interval, velocity * loud)

    def chords(self, bar, steps, chords, accents, loud=1.0, muted=True):
        """One bar of rhythm guitar: the accented strokes ring until the next, and between them the hand mutes the strings."""
        marks = [i for i in accents if i < steps]
        for i in range(0, steps, 2) if muted else ():
            if i not in accents:
                self.strum(bar + i, 1, guitar_note(chords[i // 8]), 0.5 * loud, shape=(0,))
        for i, after in zip(marks, marks[1:] + [steps]):
            self.strum(bar + i, min(6, after - i), guitar_note(chords[i // 8]), 0.92 * loud, open_=True)

    def arpeggio(self, bar, steps, chords, velocity=0.7):
        """Clean guitar over a chord in threes, which the echo fills in between."""
        for i in range(0, steps, 3):
            root, third, fifth = tones(chords[i // 8], 62)
            self.pick(bar + i, 5, (root, fifth, root + 12, third, fifth, root + 12)[(i // 3) % 6], velocity * (1.0 if i % 8 == 0 else 0.8),
                      -0.35 if i % 2 == 0 else 0.35)

    # --- the acts ------------------------------------------------------------------------------------------------------

    def intro(self, steps):
        """A guitar and its echo over the engine, a pad under the wide shot, and the riff before anybody has explained it."""
        chords = (("D", "D"), ("D", "G"), ("Bm", "G"))
        riffs = max(32, steps - 32)
        for n, bar in enumerate(range(0, riffs, 16)):
            self.arpeggio(bar, 16, chords[n % 3], 0.75)
            if n:
                for half in range(2):
                    self.pad(bar + 8 * half, 8, chords[n % 3][half], 0.5)
                    self.bass(bar + 8 * half, 7, bass_note(chords[n % 3][half]), 0.6)
                for i in range(0, 16, 4):
                    self.drum("hat", bar + i, 0.4)
                    self.drum("kick", bar + i, 0.5)
        self.swell(riffs, 12)
        self.drum("crash", riffs, 0.8)
        for n, bar in enumerate(range(riffs, steps, 16)):
            length = min(16, steps - bar)
            self.riff(bar, length, n % 2, 0.9, sax=n > 0)
            self.beat(bar, min(length, 16 if n == 0 else 8), "rock", 0.85)
        self.fill(steps - 8, 8)

    def build(self, steps):
        """Hands and a plucked tune while the engine goes together, a little more with each bar, and a dead stop."""
        self.drum("crash", 0, 0.7)
        for n, bar in enumerate(range(0, steps, 16)):
            length = min(16, steps - bar)
            written, chords = HOOK[n % 4]
            self.beat(bar, length - (2 if bar + length == steps else 0), "light", 0.9 + 0.05 * n, clap=True, tambourine=n >= 2)
            self.walk(bar, length, chords, 0.8, busy=n >= 1)
            for at, long, note in phrase(written, length):
                self.pick(bar + at, long, note - 12, 0.85, 0.0)
                if n >= 1:
                    self.bell(bar + at, note, 0.55)
            if n >= 2:
                self.chords(bar, length, chords, (0, 6, 8, 14), 0.75)
        # What follows is often the engine alone
        self.fill(steps - 6, 4, 1)
        self.drum("kick", steps - 2, 1.0)
        self.drum("snare", steps - 2, 1.0)
        self.strum(steps - 2, 1, guitar_note("A"), 0.95, open_=True)

    def catch(self, steps):
        """One hit as it fires, then single blows with the engine heard between them."""
        self.stab(0, "D", 5, 1.0)
        self.perc("anvil", 0, 1.0)
        for at, chord in ((10, "D"), (14, "C"), (16, "G")):
            if at < steps - 8:
                self.strum(at, 3, guitar_note(chord), 0.85, open_=True, shape=(0, 7))
                self.bass(at, 3, bass_note(chord), 0.9)
                self.drum("kick", at, 0.9)
        for i in range(4, steps - 8, 4):
            self.drum("hat", i, 0.5)
        self.swell(steps, 12)
        self.fill(max(0, steps - 8), 8, 1)

    def drive(self, steps):
        """The riff, and no tune: an engine has to be heard over it."""
        order = (0, 1, 0, 1, 2, 3)
        self.drum("crash", 0, 0.9)
        bars = list(range(0, steps, 16))
        for n, bar in enumerate(bars):
            length = min(16, steps - bar)
            left = len(bars) - n
            which = order[-left] if left <= 2 else order[n % 4]
            self.riff(bar, length, which, 0.95, sax=n >= 1)
            self.beat(bar, length - (8 if left == 1 and length == 16 else 0), "rock", anvil=n % 2 == 1, tambourine=n >= 2)
            if left <= 2:
                for half in range(2):
                    self.pad(bar + 8 * half, 8, RIFF[which][1][half], 0.7)
            if n in (2, 4):
                self.drum("crash", bar, 0.7)
        climb = [midi(n) for n in ("A4", "B4", "C#5", "D5", "E5", "F#5", "G5", "A5")]
        for i, note in enumerate(climb):
            self.string("violins", steps - 8 + i, note, 0.5 + 0.06 * i, 0.3)
            self.string("violas", steps - 8 + i, note - 12, 0.5 + 0.06 * i, -0.3)
        self.swell(steps, 10)
        self.fill(steps - 8, 8)

    def answer(self, bar, n, steps, loud=0.85):
        """The horns in the tune's gap: two short blows and a push, or a held chord under its last bar."""
        chords = HOOK[n % 4][1]
        for at, long in ((10, 1), (11, 1)) if n % 4 < 3 else ((0, 2), (8, 6)):
            if at + long <= steps:
                self.horns(bar + at, long, chords[at // 8], loud * (1.0 if at != 10 else 0.9))

    def work(self, steps):
        """The tune in full, by the two lead guitars."""
        self.boom(0, "D", 0.9)
        for n, bar in enumerate(range(0, steps, 16)):
            length = min(16, steps - bar)
            written, chords = HOOK[n % 4]
            if n % 2 == 0:
                self.drum("crash", bar, 0.95)
            self.beat(bar, length, "rock", tambourine=True)
            self.walk(bar, length, chords)
            self.chords(bar, length, chords, (0, 3, 6, 10, 14))
            self.solo(bar, written, chords, length)
            self.answer(bar, n, length)
        self.fill(steps - 4, 4)

    def bench(self, steps):
        """The bench is quiet work: a guitar and its echo, a slow beat, and the alto thinking aloud. Then it gathers itself."""
        chords = (("Bm", "G"), ("D", "A"), ("Bm", "G"), ("Em", "A"))
        said = ("F#5:6 D5:2 r:2 E5:2 F#5:4", "A5:6 F#5:2 E5:8", "F#5:6 D5:2 r:2 B4:2 D5:4", "G5:4 F#5:4 E5:8")
        rise = min(24, steps // 2)
        for n, bar in enumerate(range(0, steps, 16)):
            length = min(16, steps - bar)
            two = chords[n % 4]
            self.arpeggio(bar, length, two, 0.85)
            self.walk(bar, length, two, 0.72, busy=False)
            self.beat(bar, min(length, max(0, steps - rise - bar)), "half", 0.7, clap=True)
            if 1 <= n < 5 and length == 16:
                self.alto(bar, said[(n - 1) % 4], length, 0.7)
            for half in range((length + 7) // 8):
                self.pad(bar + 8 * half, 8, two[half], 0.45)
        for i in range(0, rise, 2):
            level = i / rise
            root, third, fifth = tones(chords[((steps - rise + i) // 16) % 4][((steps - rise + i) % 16) // 8], 57)
            self.string("violas", steps - rise + i, (root, fifth)[i // 2 % 2], 0.4 + 0.4 * level, 0.3)
            self.string("violins", steps - rise + i, (third, root)[i // 2 % 2] + 12, 0.35 + 0.45 * level, -0.3)
            self.drum("tom_low" if level < 0.6 else "snare", steps - rise + i, 0.3 + 0.45 * level)
            if i % 4 == 0:
                self.drum("kick", steps - rise + i, 0.6 + 0.3 * level)
        self.swell(steps, 16, 0.85)
        self.fill(steps - 4, 4)

    def packed(self, steps):
        """Hands on every beat: the alto has the tune first and the guitars join it, then the riff carries the truck off."""
        bars = list(range(0, steps, 16))
        self.drum("crash", 0, 1.0)
        for n, bar in enumerate(bars):
            length = min(16, steps - bar)
            if n < 4:
                written, chords = HOOK[n]
                self.beat(bar, length, "stomp", clap=True, tambourine=n >= 2)
                self.walk(bar, length, chords)
                self.chords(bar, length, chords, (2, 6, 10, 14), 0.85, muted=False)
                self.alto(bar, written, length, 0.95)
                if n >= 2:
                    self.solo(bar, written, chords, length, 0.9)
                self.answer(bar, n, length, 0.8)
            else:
                self.beat(bar, length, "rock", tambourine=True)
                self.riff(bar, length, (2, 3, 0)[(n - 4) % 3])
                for half in range((length + 7) // 8):
                    self.horns(bar + 8 * half + 6, 1, RIFF[(2, 3, 0)[(n - 4) % 3]][1][half], 0.8)
            if n in (2, 4):
                self.drum("crash", bar, 0.9)
        self.swell(steps, 8)
        self.fill(steps - 4, 4, 1)

    def train(self, steps):
        """Everything a tone higher: a bar of the riff at double time, the second tune on top, then the first one home."""
        bars = list(range(0, steps, 16))
        tunes = [None, *SOAR, *HOOK][:len(bars)] if len(bars) <= 9 else [None, *(SOAR * 3)[:len(bars) - 5], *HOOK]
        for n, (bar, tune) in enumerate(zip(bars, tunes)):
            length = min(16, steps - bar)
            self.beat(bar, length, "gallop", tambourine=True)
            if n in (0, 1, 3, 5, 7):
                self.drum("crash", bar, 1.0)
            if tune is None:
                self.riff(bar, length, 0)
                continue
            written, chords = tune
            home = tune in HOOK
            self.walk(bar, length, chords)
            self.chords(bar, length, chords, (0, 3, 6, 8, 11, 14) if home else (0, 4, 8, 12), muted=False)
            self.solo(bar, written, chords, length, 1.0)
            self.alto(bar, written, length, 0.85)
            self.boom(bar, chords[0], 0.85)
            if home:
                self.answer(bar, HOOK.index(tune), length, 0.95)
            else:
                # Held chords under the long notes, and a push into the next bar
                self.horns(bar, 6, chords[0], 0.7)
                self.horns(bar + 14, 2, chords[1], 0.85)
            for half in range((length + 7) // 8):
                self.pad(bar + 8 * half, 8, chords[half], 0.75)
            for i in range(0, length, 2):
                root, third, fifth = tones(chords[i // 8], 62)
                self.string("violins", bar + i, (root + 12, fifth, third + 12, fifth)[i // 2 % 4], 0.72 if i % 4 == 0 else 0.5, 0.45)
                self.string("cellos", bar + i, root - 24 if i % 4 == 0 else fifth - 24, 0.7, -0.45)
        self.fill(steps - 8, 8)

    def title(self, steps):
        """Keyed to film_title.py's beats: a roll while the plate comes in, a stab for each word of the mark, and the big chord
        as "CREATE" lands on beat six. Little over that: runs of bells on top sounded made by machine."""
        for i in range(2, 12):
            self.drum("snare", i, 0.1 + 0.02 * i)
        # Twice as fast as it closes in, one hand a little softer than the other, as a drummer's are
        for n in range(24):
            self.drum("snare", 12 + n / 2, (0.28 + 0.45 * (n / 23) ** 1.8) * (1.0 if n % 2 == 0 else 0.78))
        for i in range(12, 24, 2):
            self.boom(i, "A", 0.2 + 0.5 * (i - 12) / 12)
        self.bass(0, 7, bass_note("A"), 0.7)
        self.stab(8, "A", 3, 0.8)
        self.stab(16, "C", 3, 0.85)
        self.swell(24, 8)
        self.stab(24, "D", 14, 1.0)
        # The two leads hold the chord's top between them
        self.solo(24, "A5:12", ("D", "D"), 12, 0.95)
        self.desk.add("gong", self.when(24), self.band.gong.hit(0.9))
        self.pad(24, max(4, steps - 24), "D", 0.8)
        # The tune's opening once more on a guitar, small, and the last chord
        for at, long, note in phrase("F#5:3 G5:3 A5:4"):
            if 42 + at < steps:
                self.pick(42 + at, max(long, 4), note - 12, 0.75, 0.0)
        last = min(52, steps - 4)
        for n, (interval, pan) in enumerate(((0, -0.4), (7, 0.1), (12, 0.4), (16, 0.0))):
            self.pick(last + 0.12 * n, max(4, steps - last), 50 + interval, 0.8, pan)
        self.bass(last, max(4, steps - last), bass_note("D"), 0.8)
        self.drum("kick", last, 0.7)

    def sting(self, steps):
        """The title's hits again at twice the pace, for the teaser's end card (film_title_tall.py): a stab on beats one and
        two, the big chord as "CREATE" lands on three, then a light beat under the running cylinders to a last chord."""
        for i in range(4):
            self.drum("snare", i, 0.2 + 0.1 * i)
        self.bass(0, 3, bass_note("A"), 0.7)
        self.stab(4, "A", 3, 0.8)
        self.stab(8, "C", 3, 0.85)
        self.swell(12, 6)
        self.stab(12, "D", 12, 1.0)
        self.solo(12, "A5:12", ("D", "D"), 12, 0.95)
        self.desk.add("gong", self.when(12), self.band.gong.hit(0.9))
        self.pad(12, max(4, steps - 12), "D", 0.8)
        last = max(16, steps - 8)
        for i in range(24, last, 4):
            self.drum("kick", i, 0.5)
            self.perc("clap", i + 2, 0.45)
        for at, long, note in phrase("F#5:3 G5:3 A5:4"):
            if 28 + at < last:
                self.pick(28 + at, max(long, 4), note - 12, 0.75, 0.0)
        for n, (interval, pan) in enumerate(((0, -0.4), (7, 0.1), (12, 0.4), (16, 0.0))):
            self.pick(last + 0.12 * n, max(4, steps - last), 50 + interval, 0.8, pan)
        self.bass(last, max(4, steps - last), bass_note("D"), 0.8)
        self.drum("kick", last, 0.7)

    def tag(self, steps):
        """After the title: the riff on tiptoe, baritone and bass, while the engine is pushed too far, and one button to end on."""
        sly = "D3:1 r:2 D3:1 F3:1 F#3:1 r:2 A3:1 r:2 G3:1 F3:1 D3:1 r:2"
        for bar in range(0, steps - 12, 16):
            length = min(16, steps - 10 - bar)
            for at, long, note in phrase(sly, length):
                self.bass(bar + at, 1, note - 12, 0.7)
                self.baritone(bar + at, 1, note - 12, 0.5)
                self.strum(bar + at, 1, note, 0.4, shape=(0,))
            for i in range(0, length, 4):
                self.drum("hat", bar + i + 2, 0.42)
                if i % 8 == 4:
                    self.perc("clap", bar + i, 0.55)
        self.stab(steps - 8, "D", 4, 0.9)

    ACTS = dict(intro=intro, build=build, catch=catch, drive=drive, work=work, bench=bench, packed=packed, train=train,
                title=title, sting=sting, tag=tag)


def sections(pieces):
    """The pieces run together into (act, seconds it starts, sixteenths it lasts); a silent piece ends what ran before it."""
    found = []
    carried = None
    for piece in pieces:
        if piece.silent:
            carried = None
            continue
        if piece.act == carried:
            act, at, seconds = found[-1]
            found[-1] = act, at, seconds + piece.seconds
        else:
            found.append((piece.act, piece.at, piece.seconds))
        carried = piece.act
    return [(act, at, round(seconds / STEP)) for act, at, seconds in found]


def played(pieces, seed=5, band=None):
    """Every note of a cut's music on the desk, not mixed yet."""
    score = Score(band or Band(), Desk(max(p.at + p.seconds for p in pieces), 3 * STEP), seed)
    for act, at, steps in sections(pieces):
        score.start, score.up = at, KEYS.get(act, 0)
        score.ACTS[act](score, steps)
    return score.desk


def render(pieces, seed=5, band=None):
    """The music of a cut as stereo floats at RATE, as long as the cut."""
    track = played(pieces, seed, band).mixed([(act, at, steps * STEP) for act, at, steps in sections(pieces)])
    # The music stops where the cut says so, rung out in a tenth of a second and not snapped off
    fade = int(0.1 * RATE)
    for piece in pieces:
        if piece.silent:
            a, b = int(piece.at * RATE), int((piece.at + piece.seconds) * RATE)
            track[a:a + fade] *= np.linspace(1, 0, len(track[a:a + fade]))[:, None]
            track[a + fade:b] = 0
    out = int(0.4 * RATE)
    track[-out:] *= np.linspace(1, 0, out)[:, None]
    return track
