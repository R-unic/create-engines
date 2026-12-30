"""The film cut's music: an original tune in D, bright and driving, played on the free recordings of samples.py.

It is written to the cut. Each piece of film/cut.txt belongs to an act (`act=`), and each act is played for as long as its
pieces run: the hook arrives when the machines go to work, the drums double for the train, the big chord lands as the title's
top word does, and the music stops where the cut says `silent`. Change the cut and the music follows it.

The players are not exact: each note lands a few milliseconds early or late and a little louder or softer, the offbeat
sixteenths swing, strings of a chord are struck one after another, and no two recordings of a note follow each other. The seed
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
SWING = 0.012  # seconds the offbeat sixteenths come late

# chord: (root's pitch class, semitones to its third)
CHORDS = dict(D=(2, 4), C=(0, 4), G=(7, 4), A=(9, 4), Em=(4, 3), Bm=(11, 3))
# The hook: four bars as "note:sixteenths", each bar's two chords beside it
HOOK = (
    ("A4:2 D5:2 F#5:3 E5:1 D5:2 E5:2 F#5:4", ("D", "D")),
    ("G5:3 E5:3 C5:2 D5:3 B4:3 G4:2", ("C", "G")),
    ("A4:2 D5:2 F#5:3 G5:1 A5:6 F#5:2", ("D", "D")),
    ("G5:3 F#5:3 E5:2 E5:2 C#5:2 A4:4", ("C", "A")),
)
# The second tune, for the train: longer notes over faster drums
SOAR = (
    ("B5:6 A5:2 G5:4 D5:4", ("G", "G")),
    ("F#5:6 E5:2 F#5:4 A5:4", ("D", "D")),
    ("G5:6 F#5:2 E5:4 G5:4", ("Em", "Em")),
    ("A5:8 G5:2 F#5:2 E5:4", ("A", "A")),
)


class Piece(NamedTuple):
    at: float  # seconds into the cut
    seconds: float
    act: str
    silent: bool


def midi(name):
    """A note's name (F#5) as a MIDI number."""
    step = dict(C=0, D=2, E=4, F=5, G=7, A=9, B=11)[name[0]] + name.count("#")
    return 12 * (int(name[-1]) + 1) + step


def phrase(bar):
    """A written bar as (sixteenth it starts on, sixteenths it lasts, MIDI note)."""
    at = 0
    for word in bar.split():
        name, long = word.split(":")
        if name != "r":
            yield at, int(long), midi(name)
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


class Score:
    def __init__(self, band, desk, seed=5):
        self.band, self.desk = band, desk
        self.rng = np.random.default_rng(seed)
        self.start = 0.0  # where the section being played starts, in seconds

    # --- the players ---------------------------------------------------------------------------------------------------

    def when(self, step, lag=0.0, loose=0.005):
        """When a player lands on a sixteenth of the section: swung, and never quite to the grid."""
        swing = SWING if int(step) % 2 else 0.0
        return max(0.0, self.start + step * STEP + swing + lag + self.rng.normal(0, loose))

    def felt(self, velocity):
        return float(np.clip(velocity * (1 + self.rng.normal(0, 0.07)), 0.05, 1.0))

    # drum: (channel, dB beside the others on it, where it stands)
    KIT = dict(kick=("kick", 0, 0.0), snare=("snare", 0, 0.05), hat=("cymbals", 0, 0.3), hat_half=("cymbals", 0, 0.3),
               hat_open=("cymbals", 1, 0.3), crash=("cymbals", 7, -0.35), ride=("cymbals", 1, 0.35), tom_high=("toms", 0, -0.25),
               tom_low=("toms", 0, 0.3))

    def drum(self, name, step, velocity):
        channel, level, pan = self.KIT[name]
        self.desk.add(channel, self.when(step, -0.002, 0.004), self.band.kit.hit(name, self.felt(velocity)), level, pan)

    def perc(self, name, step, velocity):
        level, pan = dict(clap=(0, -0.3), tambourine=(-3, 0.45), anvil=(3, 0.35))[name]
        self.desk.add("percussion", self.when(step, 0.0, 0.007), getattr(self.band, name).hit(self.felt(velocity)), level, pan)

    def bass(self, step, long, note, velocity):
        velocity = self.felt(velocity)
        layer = "f" if velocity > 0.75 else "mf"
        self.desk.add("bass", self.when(step, 0.008), self.band.bass.play(note, long * STEP * 0.92, velocity, layer=layer))

    def strum(self, step, long, chord, velocity, open_=False, shape=(0, 7, 12)):
        """Both guitars on a power chord: the left and the right are two players, so neither is a copy of the other."""
        root = guitar_note(chord)
        down = int(step) % 4 < 2
        for side, (name, pan) in enumerate((("guitar_left", -0.75), ("guitar_right", 0.75))):
            voice = (self.band.ring if open_ else self.band.chug)[side]
            at = self.when(step, 0.004 if side else -0.003, 0.008)
            for n, interval in enumerate(shape if down else shape[::-1]):
                sound = voice.play(root + interval, long * STEP * (1.0 if open_ else 0.7), self.felt(velocity), 0.04)
                self.desk.add(name, at + n * (0.009 + 0.002 * side), sound, pan=pan)

    def pick(self, step, long, note, velocity, pan=-0.25):
        """One clean, ringing guitar note."""
        sound = self.band.ring[int(step) % 2].play(note, long * STEP, self.felt(velocity), 0.25)
        self.desk.add("clean", self.when(step), sound, pan=pan)

    def horn_line(self, step, long, note, velocity, voice="trumpet", pan=0.15, lag=0.0, channel="brass"):
        """A brass player: tongued for a short note, held for a long one."""
        short = long <= 2
        instrument = getattr(self.band, voice if short else f"{voice}_long")
        seconds = long * STEP * (0.85 if short else 0.95)
        sound = instrument.play(note, seconds, self.felt(velocity), 0.05 if short else 0.11)
        # A player starts a slow note early, so that it is heard on the beat
        self.desk.add(channel, self.when(step, lag - 0.8 * instrument.lead, 0.009), sound, pan=pan)

    def pad(self, step, long, chord, velocity=0.6):
        root, _, fifth = tones(chord, 50)
        for note, pan in ((root, -0.35), (fifth, 0.35)):
            sound = self.band.horn.play(note, long * STEP, velocity, 0.25)
            self.desk.add("horns", self.when(step, -0.8 * self.band.horn.lead, 0.012), sound, pan=pan)

    def string(self, section, step, note, velocity, pan):
        voice = dict(violins=self.band.violins, violas=self.band.violas, cellos=self.band.cellos)[section]
        sound = voice.play(note, 0.35, self.felt(velocity), 0.08)
        self.desk.add("strings", self.when(step, -0.8 * voice.lead, 0.009), sound, pan=pan)

    def bell(self, step, note, velocity, pan=0.3):
        self.desk.add("glock", self.when(step, 0.0, 0.004), self.band.glock.play(note, 1.2, self.felt(velocity), 0.2), pan=pan)

    def boom(self, step, chord, velocity=1.0):
        """A kettledrum on the chord's root."""
        self.desk.add("timpani", self.when(step, -0.004, 0.003), self.band.timpani.play(bass_note(chord) + 12, velocity), pan=-0.2)

    def stab(self, step, chord, long=2, velocity=0.95):
        """Everyone at once on one chord."""
        root, third, fifth = tones(chord, 62)
        for note, pan in ((root, -0.2), (third, 0.25), (fifth, 0.05), (root + 12, 0.15)):
            self.horn_line(step, long, note, 0.8 * velocity, pan=pan)
        self.horn_line(step, long, root - 12, 0.9 * velocity, "trombone", -0.3)
        self.drum("kick", step, velocity)
        self.drum("crash", step, velocity)
        self.strum(step, max(long, 4), chord, velocity, open_=True)
        self.bass(step, long, bass_note(chord), velocity)
        self.boom(step, chord, velocity)

    # --- the parts -----------------------------------------------------------------------------------------------------

    def beat(self, bar, steps, style, anvil=False, loud=1.0):
        """One bar of drums from sixteenth `bar`, `steps` of them long, in a style."""
        kicks = dict(light=(0, 8, 10), drive=(0, 6, 8, 11), full=(0, 3, 8, 10, 14), gallop=(0, 3, 4, 8, 11, 12))[style]
        snares = (2, 6, 10, 14) if style == "gallop" else (4, 12)
        for i in range(steps):
            step = bar + i
            if i in kicks:
                self.drum("kick", step, loud * (0.95 if i % 8 == 0 else 0.75))
            if i in snares:
                self.drum("snare", step, loud * (0.65 if style == "light" else 0.92))
                if style in ("light", "full"):
                    self.perc("clap", step, 0.7 * loud)
            elif style in ("drive", "full") and i in (7, 15) and self.rng.random() < 0.7:
                self.drum("snare", step, 0.18)  # a ghost note
            if style == "gallop":
                if i % 2 == 0:
                    self.drum("ride", step, loud * (0.7 if i % 4 == 0 else 0.5))
                self.perc("tambourine", step, (0.8 if i % 4 == 2 else 0.35) * loud)
            elif style == "full":
                if i % 2 == 0:
                    self.drum("hat_half", step, loud * (0.75 if i % 4 == 0 else 0.55))
                self.perc("tambourine", step, (0.75 if i % 4 == 2 else 0.3) * loud)
            elif style == "drive":
                self.drum("hat_open" if i == 14 else "hat", step, loud * (0.8, 0.3, 0.55, 0.3)[i % 4])
            elif i % 2 == 0:
                self.drum("hat", step, loud * (0.6 if i % 4 == 0 else 0.4))
            if anvil and i in (4, 12):
                self.perc("anvil", step, 0.9 if i == 12 else 0.75)

    def walk(self, bar, steps, chords, style, loud=1.0):
        """One bar of bass: its two chords, and a step up or down into the next."""
        shapes = dict(
            light=((0, 0, 3, 0.85), (4, 0, 2, 0.6), (6, 12, 2, 0.7)),
            drive=((0, 0, 2, 0.95), (2, 0, 1, 0.6), (3, 0, 1, 0.55), (4, 12, 2, 0.85), (6, 0, 1, 0.7), (7, 7, 1, 0.6)),
            full=((0, 0, 2, 1.0), (2, 12, 1, 0.7), (3, 0, 2, 0.75), (5, 7, 1, 0.65), (6, 12, 2, 0.85)),
            gallop=((0, 0, 2, 1.0), (2, 12, 2, 0.75), (4, 0, 2, 0.9), (6, 12, 2, 0.7)))[style]
        for half, chord in enumerate(chords):
            for at, interval, long, velocity in shapes:
                if half * 8 + at < steps:
                    self.bass(bar + half * 8 + at, long, bass_note(chord) + interval, velocity * loud)

    def chugs(self, bar, steps, chords, accents=(0, 6, 12), loud=1.0):
        """One bar of rhythm guitar in eighths, the accented strokes let ring and the rest muted."""
        marked = sorted({*accents, *range(0, 16, 2)})
        for i in marked:
            if i >= steps:
                break
            chord = chords[i // 8]
            if i in accents:
                self.strum(bar + i, 3, chord, 0.95 * loud, open_=True)
            else:
                self.strum(bar + i, 2, chord, 0.6 * loud, shape=(0, 7))

    def arpeggio(self, bar, steps, chords, velocity=0.7):
        """Clean guitar rolling up and down a chord in eighths."""
        for i in range(0, steps, 2):
            root, third, fifth = tones(chords[i // 8], 50)
            roll = (root, fifth, root + 12, third + 12, fifth + 12, third + 12, root + 12, fifth)
            self.pick(bar + i, 4, roll[i // 2], velocity * (1.0 if i % 8 == 0 else 0.75), -0.35 if i % 4 == 0 else 0.3)

    def tune(self, bar, steps, written, chords, voices):
        """One written bar of a tune. `voices` names who plays it: lead, second, low, bells."""
        for at, long, note in phrase(written):
            if at >= steps:
                break
            long = min(long, steps - at)
            chord = chords[at // 8]
            if "lead" in voices:
                self.horn_line(bar + at, long, note, 0.95 if at % 4 == 0 else 0.85, pan=0.0, channel="lead")
                self.horn_line(bar + at, long, note, 0.7, pan=0.3, lag=0.016, channel="lead")
            if "second" in voices:
                self.horn_line(bar + at, long, under(note, chord), 0.65, pan=-0.3, lag=0.009)
            if "low" in voices:
                # Under the trumpets it fills out the section; without them the tune is its own
                alone = "lead" not in voices
                self.horn_line(bar + at, long, note - 12, 0.95 if alone else 0.75, "trombone", 0.0 if alone else -0.2, 0.006,
                               "lead" if alone else "brass")
            if "bells" in voices:
                self.bell(bar + at, note + 12, 0.75 if at % 4 == 0 else 0.55)

    def fill(self, first, steps):
        """Toms and snare running down into what comes next."""
        for i in range(steps):
            velocity = 0.5 + 0.5 * i / max(1, steps - 1)
            run = i / steps
            name = "snare" if run < 0.4 else "tom_high" if run < 0.7 else "tom_low"
            self.drum(name, first + i, velocity)
        self.drum("kick", first, 0.8)

    # --- the acts ------------------------------------------------------------------------------------------------------

    def intro(self, steps):
        chords = ("D", "D", "G", "A")
        for bar in range(0, steps, 16):
            n = min(16, steps - bar)
            two = chords[(bar // 8) % 4], chords[(bar // 8 + 1) % 4]
            self.arpeggio(bar, n, two, 0.8)
            for i in range(0, n, 4):
                self.perc("tambourine", bar + i + 2, 0.5)
        self.bass(8, max(1, steps - 16), bass_note("D"), 0.7)
        self.bell(0, midi("A5"), 0.6)
        self.bell(6, midi("D6"), 0.7)
        self.fill(max(0, steps - 6), min(6, steps))

    def build(self, steps):
        self.drum("crash", 0, 0.8)
        for n, bar in enumerate(range(0, steps, 16)):
            length = min(16, steps - bar)
            written, chords = HOOK[n % 4]
            self.beat(bar, length, "light" if n < 2 else "drive")
            self.walk(bar, length, chords, "light" if n < 2 else "drive", 0.85)
            self.tune(bar, length, written, chords, ("bells",))
            if n < 2:
                self.arpeggio(bar, length, chords, 0.65)
            else:
                self.chugs(bar, length, chords, loud=0.75)
                self.pad(bar, length, chords[0])
        # A flourish, and a dead stop: what follows is often the engine alone
        self.fill(steps - 5, 3)
        self.drum("kick", steps - 2, 1.0)
        self.drum("crash", steps - 2, 0.7)

    def catch(self, steps):
        self.stab(0, "D", 5, 1.0)
        self.perc("anvil", 0, 1.0)
        for i in range(8, steps - 8, 4):
            self.drum("kick", i, 0.6)
            self.drum("hat", i + 2, 0.5)
        for i in range(8, steps, 2):
            self.bass(i, 2, bass_note("D"), 0.45 + 0.4 * i / steps)
        for i in range(8, steps - 8):
            self.drum("hat", i, 0.2 + 0.4 * i / steps)
        self.fill(max(0, steps - 8), min(8, steps))

    def drive(self, steps):
        riff = (("D", "D"), ("D", "C"), ("G", "G"), ("D", "D"), ("C", "A"))
        bars = range(0, steps, 16)
        self.drum("crash", 0, 0.75)
        for n, bar in enumerate(bars):
            length = min(16, steps - bar)
            chords = riff[n % len(riff)]
            self.beat(bar, length, "drive", anvil=True)
            self.walk(bar, length, chords, "drive")
            self.chugs(bar, length, chords, loud=0.85)
            if n % 2 == 1:
                for at, note in ((8, "A5"), (11, "F#5"), (14, "D5")):
                    if at < length:
                        self.bell(bar + at, midi(note), 0.6)
        # Strings climb into the hook
        climb = [midi(n) for n in ("A4", "B4", "C#5", "D5", "E5", "F#5", "G5", "A5")]
        for i, note in enumerate(climb):
            self.string("violins", steps - 8 + i, note, 0.5 + 0.06 * i, 0.3)
            self.string("violas", steps - 8 + i, note - 12, 0.5 + 0.06 * i, -0.3)
        self.fill(steps - 6, 6)

    def theme(self, steps, variant=False):
        """The hook in full. `variant` is its second time round: the trombone leads the call and the trumpets answer."""
        self.drum("crash", 0, 1.0)
        self.boom(0, "D", 0.9)
        bars = list(range(0, steps, 16))
        for n, bar in enumerate(bars):
            length = min(16, steps - bar)
            written, chords = HOOK[n % 4]
            if variant:
                voices = ("low", "bells") if n % 4 < 2 else ("lead", "second", "low", "bells")
            else:
                voices = ("lead", "low") if n % 4 < 2 else ("lead", "second", "low")
            self.beat(bar, length, "full", anvil=variant)
            self.walk(bar, length, chords, "full")
            self.chugs(bar, length, chords, accents=(0, 3, 6, 10, 12))
            self.tune(bar, length, written, chords, voices)
            for half in range((length + 7) // 8):
                self.pad(bar + half * 8, min(8, length - half * 8), chords[half])
            if variant:
                for i in range(0, length, 2):
                    root, _, fifth = tones(chords[i // 8], 45)
                    self.string("cellos", bar + i, root if i % 4 == 0 else fifth, 0.7, -0.4)
        self.fill(steps - 4, 4)

    def work(self, steps):
        self.theme(steps)

    def packed(self, steps):
        self.theme(steps, variant=True)

    def bench(self, steps):
        """The breakdown: the bench is quiet work, so the band thins to guitar, bells and claps, then gathers itself."""
        chords = (("Bm", "G"), ("D", "A"), ("Bm", "G"), ("Em", "A"))
        for n, bar in enumerate(range(0, steps, 16)):
            length = min(16, steps - bar)
            two = chords[n % 4]
            self.arpeggio(bar, length, two, 0.85)
            for i in range(0, length, 8):
                self.drum("kick", bar + i, 0.65)
                if i + 4 < length:
                    self.perc("clap", bar + i + 4, 0.8)
                self.bass(bar + i, 5, bass_note(two[i // 8]), 0.65)
                self.bass(bar + i + 6, 2, bass_note(two[i // 8]) + 12, 0.5)
            self.tune(bar, length, HOOK[0 if n % 2 == 0 else 2][0], two, ("bells",))
            for i in range(0, length, 2):
                self.drum("hat", bar + i, 0.45 if i % 4 == 0 else 0.25)
            if bar >= steps // 2:
                for i in range(0, length, 2):
                    root, third, _ = tones(two[i // 8], 57)
                    self.string("violas", bar + i, third if i % 4 else root, 0.45 + 0.3 * (bar + i) / steps, 0.3)
        rise = min(16, steps // 2)
        for i in range(rise):
            self.drum("snare", steps - rise + i, 0.15 + 0.5 * (i / rise) ** 1.5)
        self.fill(steps - 4, 4)

    def train(self, steps):
        """The climax: drums at double time, the second tune on top and the strings sawing under it, then the hook home."""
        tunes = list(SOAR) + [HOOK[2], HOOK[3]]
        bars = list(range(0, steps, 16))
        for n, bar in enumerate(bars):
            length = min(16, steps - bar)
            # The last two bars are always the hook's answer, however long the act is
            left = len(bars) - n
            written, chords = tunes[n % 4] if left > 2 or len(bars) < 3 else tunes[-left]
            self.beat(bar, length, "gallop")
            self.walk(bar, length, chords, "gallop")
            self.chugs(bar, length, chords, accents=(0, 4, 8, 12))
            self.tune(bar, length, written, chords, ("lead", "second", "low", "bells"))
            self.boom(bar, chords[0], 0.85)
            if n % 2 == 0:
                self.drum("crash", bar, 0.95)
            for half in range((length + 7) // 8):
                self.pad(bar + half * 8, min(8, length - half * 8), chords[half], 0.8)
            for i in range(length):
                root, third, fifth = tones(chords[i // 8], 62)
                self.string("violins", bar + i, (root, fifth, third, fifth)[i % 4] + 12, 0.75 if i % 4 == 0 else 0.45, 0.45)
                if i % 2 == 0:
                    self.string("cellos", bar + i, root - 24 if i % 4 == 0 else fifth - 24, 0.7, -0.45)
        self.fill(steps - 6, 6)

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
        self.stab(24, "D", 14, 1.0)
        self.desk.add("gong", self.when(24), self.band.gong.hit(0.9))
        self.pad(24, max(4, steps - 24), "D", 0.8)
        # The hook's opening once more on a guitar, small, and the last chord
        for at, note in ((34, "A4"), (36, "D5"), (38, "F#5")):
            self.pick(at, 3, midi(note) - 12, 0.8)
        for interval, pan in ((0, -0.4), (4, 0.0), (7, 0.4), (12, 0.2)):
            self.pick(40, max(4, steps - 40), 62 + interval, 0.85, pan)
        self.bell(40, midi("D6"), 0.8)
        self.bass(40, max(4, steps - 40), bass_note("D"), 0.9)
        self.drum("kick", 40, 0.9)
        self.drum("crash", 40, 0.6)

    def tag(self, steps):
        """After the title: something sly and small while the engine is pushed too far, and one button to end on."""
        sly = ((0, "D", 2), (3, "D", 1), (6, "C", 2), (10, "D", 2), (14, "A", 2))
        for bar in range(0, steps - 12, 16):
            for at, chord, long in sly:
                if bar + at < steps - 8:
                    self.strum(bar + at, long, chord, 0.45, shape=(0, 7))
                    self.bass(bar + at, long, bass_note(chord), 0.55)
            for i in range(0, min(16, steps - 8 - bar), 4):
                self.drum("hat", bar + i + 2, 0.4)
        self.stab(steps - 8, "D", 4, 0.9)

    ACTS = dict(intro=intro, build=build, catch=catch, drive=drive, work=work, bench=bench, packed=packed, train=train,
                title=title, tag=tag)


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


def render(pieces, seed=5, band=None):
    """The music of a cut as stereo floats at RATE, as long as the cut."""
    length = max(p.at + p.seconds for p in pieces)
    desk = Desk(length)
    score = Score(band or Band(), desk, seed)
    for act, at, steps in sections(pieces):
        score.start = at
        score.ACTS[act](score, steps)
    track = desk.mixed([(act, at, steps * STEP) for act, at, steps in sections(pieces)])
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
