"""Composes the seamless background music loop for every colour theme.

Run with: python3 tools/sound/generate_music.py
"""

import math
import os
import random
import struct
import wave

SR = 22050
TAIL = 6.0
ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "core", "src", "commonMain", "composeResources", "files", "music")

NOTE_INDEX = {"C": -9, "C#": -8, "Db": -8, "D": -7, "D#": -6, "Eb": -6, "E": -5, "F": -4, "F#": -3, "Gb": -3,
              "G": -2, "G#": -1, "Ab": -1, "A": 0, "A#": 1, "Bb": 1, "B": 2}


def hz(name):
    pitch, octave = name[:-1], int(name[-1])
    return 440.0 * 2 ** ((NOTE_INDEX[pitch] + (octave - 4) * 12) / 12)


def lowpass(samples, cutoff):
    a = 1 - math.exp(-2 * math.pi * cutoff / SR)
    y = 0.0
    out = []
    for x in samples:
        y += a * (x - y)
        out.append(y)
    return out


def highpass(samples, cutoff):
    low = lowpass(samples, cutoff)
    return [x - l for x, l in zip(samples, low)]


def release(samples, hold, fade=0.12):
    start = int(hold * SR)
    length = max(1, int(fade * SR))
    for i in range(start, len(samples)):
        k = i - start
        samples[i] *= max(0.0, 1 - k / length)
    return samples[:start + length]


def attack(samples, seconds):
    n = max(1, int(seconds * SR))
    for i in range(min(n, len(samples))):
        samples[i] *= i / n
    return samples


def additive(freq, seconds, spectrum, tremolo=(0.0, 0.0), seed=0):
    rnd = random.Random(seed)
    n = int(seconds * SR)
    out = [0.0] * n
    for ratio, amp, decay in spectrum:
        f = freq * ratio
        if f >= SR * 0.45:
            continue
        w = 2 * math.pi * f / SR
        k = math.exp(-1.0 / (decay * SR))
        phase = rnd.uniform(0, 2 * math.pi)
        e = amp
        for i in range(n):
            out[i] += e * math.sin(w * i + phase)
            e *= k
    rate, depth = tremolo
    if depth:
        w = 2 * math.pi * rate / SR
        out = [v * (1 - depth * (0.5 + 0.5 * math.sin(w * i))) for i, v in enumerate(out)]
    return attack(out, 0.003)


def epiano(name, beats, beat, velocity=1.0, dark=False):
    f = hz(name)
    hold = beats * beat
    spectrum = [(1, 1.0, 1.8), (2, 0.14, 0.7), (3, 0.05, 0.35)]
    if not dark:
        spectrum.append((7.0, 0.04, 0.06))
    tone = additive(f, hold + 0.4, spectrum, tremolo=(4.6, 0.12), seed=int(f))
    return [v * velocity for v in release(tone, hold, 0.35)]


def piano(name, beats, beat, velocity=1.0):
    f = hz(name)
    hold = beats * beat
    brightness = (220 / f) ** 0.3
    spectrum = [(n * math.sqrt(1 + 0.0004 * n * n), (1 / n) ** 1.4, 2.6 * brightness / (1 + 0.6 * (n - 1)))
                for n in range(1, 8)]
    tone = additive(f, hold + 0.5, spectrum, seed=int(f) + 3)
    return [v * velocity for v in release(tone, hold, 0.45)]


def vibes(name, beats, beat, velocity=1.0):
    f = hz(name)
    hold = beats * beat
    tone = additive(f, hold + 0.6, [(1, 1.0, 2.2), (4.0, 0.3, 0.45), (10.0, 0.06, 0.08)], tremolo=(5.2, 0.32),
                    seed=int(f) + 5)
    return [v * velocity for v in release(tone, hold, 0.6)]


def upright(name, beats, beat, velocity=1.0):
    f = hz(name)
    hold = beats * beat
    tone = additive(f, hold + 0.2, [(1, 0.8, 1.1), (2, 0.75, 0.5), (3, 0.35, 0.25), (4, 0.12, 0.12)], seed=int(f) + 7)
    thump = lowpass([random.Random(int(f)).uniform(-1, 1) * math.exp(-i / (0.012 * SR)) for i in range(int(0.05 * SR))], 500)
    for i, v in enumerate(thump):
        tone[i] += v * 0.5
    return [v * velocity for v in release(tone, hold, 0.08)]


def saw(freq, seconds, detune_cents=0.0):
    f = freq * 2 ** (detune_cents / 1200)
    step = f / SR
    phase = random.Random(int(freq * 10 + detune_cents)).random()
    out = []
    for _ in range(int(seconds * SR)):
        out.append(2 * phase - 1)
        phase += step
        if phase >= 1:
            phase -= 1
    return out


def pad(names, beats, beat, cutoff=1400, velocity=1.0, rise=0.8):
    hold = beats * beat
    seconds = hold + 1.2
    n = int(seconds * SR)
    out = [0.0] * n
    for name in names:
        f = hz(name)
        for cents in (-7, 0, 7):
            for i, v in enumerate(saw(f, seconds, cents)):
                out[i] += v
    out = lowpass(lowpass(out, cutoff), cutoff)
    out = attack(out, min(rise, hold * 0.5))
    out = release(out, hold, 1.0)
    scale = velocity / (len(names) * 3)
    return [v * scale for v in out]


def pluck(freq, seconds, velocity=1.0, brightness=0.5, seed=0):
    rnd = random.Random(seed)
    period = max(2, int(SR / freq))
    line = lowpass(lowpass([rnd.uniform(-1, 1) for _ in range(period)], 900 + 2200 * brightness), 900 + 2200 * brightness)
    offset = sum(line) / period
    line = [v - offset for v in line]
    out = []
    decay = 0.996
    for i in range(int(seconds * SR)):
        index = i % period
        value = line[index]
        out.append(value)
        line[index] = decay * 0.5 * (value + line[(index + 1) % period])
    return [v * velocity for v in attack(out, 0.003)]


def synth_bass(name, beats, beat, velocity=1.0):
    f = hz(name)
    hold = beats * beat
    raw = [a * 0.6 + b * 0.4 for a, b in zip(saw(f, hold + 0.1), saw(f / 2, hold + 0.1, 3))]
    cutoff_start, cutoff_end = 1400, 260
    out, y = [], 0.0
    for i, x in enumerate(raw):
        t = i / SR
        cutoff = cutoff_end + (cutoff_start - cutoff_end) * math.exp(-t / 0.09)
        y += (1 - math.exp(-2 * math.pi * cutoff / SR)) * (x - y)
        out.append(y)
    return [v * velocity for v in release(attack(out, 0.004), hold, 0.05)]


def saw_lead(name, seconds, velocity=1.0):
    f = hz(name)
    raw = [a + 0.5 * b for a, b in zip(saw(f, seconds + 0.08, -5), saw(f * 2, seconds + 0.08, 4))]
    out, y = [], 0.0
    for i, x in enumerate(raw):
        t = i / SR
        cutoff = 700 + 3800 * math.exp(-t / 0.07)
        y += (1 - math.exp(-2 * math.pi * cutoff / SR)) * (x - y)
        out.append(y)
    return [v * velocity * 0.6 for v in release(attack(out, 0.003), seconds, 0.06)]


def noise(seconds, seed):
    rnd = random.Random(seed)
    return [rnd.uniform(-1, 1) for _ in range(int(seconds * SR))]


def kick(velocity=1.0, punch=1.0):
    n = int(0.32 * SR)
    out, phase = [], 0.0
    for i in range(n):
        t = i / SR
        f = 58 + 90 * punch * math.exp(-t / 0.035)
        phase += 2 * math.pi * f / SR
        out.append(math.sin(phase) * math.exp(-t / 0.11))
    return [v * velocity for v in out]


def snare(velocity=1.0, tail=0.14, seed=1):
    body = additive(190, 0.12, [(1, 0.6, 0.04), (1.6, 0.3, 0.03)])
    rattle = highpass(noise(tail * 2.5, seed), 1800)
    rattle = [v * math.exp(-i / (tail * SR)) for i, v in enumerate(rattle)]
    out = attack(rattle, 0.0015)
    for i, v in enumerate(body):
        out[i] += v
    return [v * velocity for v in out]


def gated_snare(velocity=1.0, seed=2):
    out = snare(1.0, 0.3, seed)
    gate = int(0.24 * SR)
    return [v * velocity * (1.0 if i < gate else max(0.0, 1 - (i - gate) / (0.02 * SR))) for i, v in enumerate(out)]


def rim(velocity=1.0):
    return [v * velocity for v in additive(1700, 0.05, [(1, 0.7, 0.012), (2.3, 0.4, 0.008)])]


def hat(velocity=1.0, open_=False, seed=3):
    decay = 0.16 if open_ else 0.035
    out = highpass(noise(decay * 4, seed), 6500 if SR > 20000 else 5000)
    return [v * velocity * math.exp(-i / (decay * SR)) for i, v in enumerate(attack(out, 0.001))]


def ride(velocity=1.0, seed=4):
    out = highpass(noise(0.5, seed), 4200)
    ping = additive(3150, 0.5, [(1, 0.25, 0.25), (1.48, 0.15, 0.2)])
    return [(v * math.exp(-i / (0.09 * SR)) + p) * velocity for i, (v, p) in enumerate(zip(out, ping))]


def brush(seconds, velocity=1.0, seed=5):
    out = lowpass(highpass(noise(seconds, seed), 1800), 6000)
    n = len(out)
    return [v * velocity * math.sin(math.pi * i / n) ** 2 for i, v in enumerate(out)]


def shaker(velocity=1.0, seed=6):
    out = highpass(noise(0.07, seed), 5000)
    n = len(out)
    return [v * velocity * math.sin(math.pi * i / n) for i, v in enumerate(out)]


class Track:
    def __init__(self, bpm, bars, beats=4):
        self.beat = 60.0 / bpm
        self.beats = beats
        self.length = bars * beats * self.beat
        self.buses = {}

    def time(self, bar, beat):
        return (bar * self.beats + beat) * self.beat

    def add(self, bus, samples, bar, beat, gain=1.0):
        target = self.buses.setdefault(bus, [0.0] * int((self.length + TAIL) * SR))
        start = int(self.time(bar, beat) * SR)
        end = min(len(target), start + len(samples))
        for i in range(start, end):
            target[i] += samples[i - start] * gain

    def pump(self, bus, depth=0.55, recover=0.13):
        samples = self.buses.get(bus)
        if not samples:
            return
        beat_n = self.beat * SR
        for i in range(len(samples)):
            since = (i % beat_n) / SR
            samples[i] *= 1 - depth * math.exp(-since / recover)

    def balance(self, **gains):
        for bus, gain in gains.items():
            self.buses[bus] = [v * gain for v in self.buses[bus]]

    def levels(self):
        return {bus: math.sqrt(sum(v * v for v in highpass(samples, 48)) / len(samples))
                for bus, samples in self.buses.items()}

    def render(self, master_cutoff=None, peak=0.82):
        size = int((self.length + TAIL) * SR)
        mixed = [0.0] * size
        for samples in self.buses.values():
            for i, v in enumerate(samples):
                mixed[i] += v
        mixed = highpass(highpass(mixed, 48), 48)
        if master_cutoff:
            mixed = lowpass(mixed, master_cutoff)
        loop = int(self.length * SR)
        out = mixed[:loop]
        for i in range(loop, size):
            out[i - loop] += mixed[i]
        out = [math.tanh(v * 1.2) for v in out]
        loudest = max(abs(v) for v in out)
        return [v * peak / loudest for v in out]


def emerald():
    track = Track(bpm=84, bars=8)
    swing = 0.62
    chords = [
        [(0, 4, ["A3", "C4", "E4", "G4"])],
        [(0, 2, ["G3", "B3", "D4", "E4"]), (2, 2, ["G3", "C#4", "E4", "F#4"])],
        [(0, 4, ["F3", "A3", "C4", "E4"])],
        [(0, 2, ["Eb3", "G3", "Bb3", "D4"]), (2, 2, ["Eb3", "A3", "C4", "D4"])],
        [(0, 4, ["D3", "F3", "A3", "C4"])],
        [(0, 4, ["Db3", "F3", "G3", "Bb3"])],
        [(0, 2, ["G3", "C4", "E4"]), (2, 2, ["F#3", "C4", "E4"])],
        [(0, 2, ["F3", "Bb3", "D4"]), (2, 2, ["E3", "Bb3", "D4"])],
    ]
    walk = [["F2", "A2", "C3", "F2"], ["E2", "G2", "A2", "Eb2"], ["D2", "F2", "A2", "Db2"], ["C2", "G2", "F2", "A2"],
            ["Bb1", "D2", "F2", "A1"], ["Bb1", "Db2", "F2", "Bb1"], ["A1", "E2", "D2", "F#2"], ["G1", "D2", "C2", "E2"]]
    melody = {0: [(0, "C5", 1.0), (1 + swing, "A4", 0.4), (2, "G4", 1.6)],
              2: [(0, "E5", 1.0), (1 + swing, "D5", 0.4), (2, "C5", 1.6)],
              4: [(0, "F5", 1.0), (1 + swing, "E5", 0.4), (2, "D5", 1.6)],
              6: [(0, "E5", 1.0), (1, "C5", swing), (2 + swing, "D5", 1.0)]}
    for bar in range(8):
        for start, length, voicing in chords[bar]:
            for offset, name in enumerate(voicing):
                stab = epiano(name, min(length, 1.6), track.beat, 0.32)
                track.add("keys", stab, bar, start + offset * 0.012)
                if length == 4:
                    track.add("keys", epiano(name, 1.0, track.beat, 0.2), bar, 1 + swing + offset * 0.01)
        for beat, name in enumerate(walk[bar]):
            track.add("bass", upright(name, 0.95, track.beat, 0.75), bar, beat)
        for beat, name, length in melody.get(bar, []):
            track.add("lead", epiano(name, length, track.beat, 0.3), bar, beat)
        for beat in (0, 1, 1 + swing, 2, 3, 3 + swing):
            track.add("drums", ride(0.05 if beat % 1 else 0.07, seed=bar * 10 + int(beat * 10)), bar, beat)
        for beat in (1, 3):
            track.add("drums", brush(0.35, 0.06, seed=bar * 7 + beat), bar, beat - 0.1)
        track.add("drums", kick(0.35, 0.5), bar, 0)
        track.add("drums", kick(0.22, 0.5), bar, 2 + swing)
    track.balance(bass=0.55, lead=2.2, drums=2.8)
    return track.render(master_cutoff=7000)


def royal_navy():
    track = Track(bpm=72, bars=8)
    chords = [
        ("D2", ["D3", "A3", "D4", "F#4"]), ("C#2", ["C#3", "A3", "C#4", "E4"]), ("B1", ["B2", "F#3", "B3", "D4"]),
        ("G1", ["G2", "D3", "G3", "B3"]), ("E2", ["E3", "B3", "D4", "G4"]), ("A1", ["A2", "E3", "A3", "C#4"]),
        ("F#2", ["F#3", "C#4", "F#4", "A4"]), ("G2", ["G3", "B3", "D4", "F#4"]),
    ]
    melody = [[(0, "F#5", 2), (2, "E5", 1), (3, "D5", 1)], [(0, "E5", 3), (3, "C#5", 1)],
              [(0, "D5", 2), (2, "B4", 2)], [(0, "B4", 3), (3, "D5", 1)],
              [(0, "G5", 2), (2, "F#5", 1), (3, "E5", 1)], [(0, "E5", 3), (3, "C#5", 1)],
              [(0, "C#5", 2), (2, "A4", 2)], [(0, "B4", 2), (2, "C#5", 2)]]
    pattern = [0, 1, 2, 3, 2, 1, 2, 3]
    for bar, (root, voicing) in enumerate(chords):
        tones = [voicing[0]] + voicing[1:]
        for step, index in enumerate(pattern):
            track.add("piano", piano(tones[index], 0.9, track.beat, 0.3), bar, step * 0.5)
        track.add("piano", piano(root, 3.8, track.beat, 0.45), bar, 0)
        for beat, name, length in melody[bar]:
            track.add("lead", piano(name, length, track.beat, 0.42), bar, beat)
        track.add("strings", pad(voicing[1:], 4, track.beat, cutoff=1300, velocity=0.5, rise=1.2), bar, 0)
    track.add("strings", pad(["A3", "C#4", "E4"], 2, track.beat, cutoff=1300, velocity=0.35, rise=0.4), 7, 2)
    track.balance(lead=1.2, strings=1.6)
    return track.render(master_cutoff=8000)


def amber_gold():
    track = Track(bpm=120, bars=8)
    chords = [
        ("A2", "E3", ["G3", "B3", "C4", "E4"]), ("D2", "A2", ["F#3", "A3", "C4", "E4"]),
        ("G2", "D3", ["F#3", "B3", "D4"]), ("C3", "G2", ["E3", "G3", "B3", "D4"]),
        ("F#2", "C3", ["E3", "A3", "C4"]), ("B1", "F#2", ["D#3", "A3", "C4"]),
        ("E2", "B2", ["G3", "B3", "D4", "F#4"]), ("E2", "B2", ["G#3", "D4", "F4"]),
    ]
    comp = [0.5, 1.5, 2.0, 3.0]
    comp_alt = [0.5, 1.5, 2.5, 3.5]
    clave = [[0, 1.5, 3], [1, 2]]
    rnd = random.Random(9)
    for bar, (root, fifth, voicing) in enumerate(chords):
        for beat in (comp if bar % 2 == 0 else comp_alt):
            for offset, name in enumerate(voicing):
                strum = pluck(hz(name), 1.2, 0.3, brightness=0.35, seed=bar * 100 + int(beat * 10) + offset)
                track.add("guitar", release(strum, 0.42 * 2 * track.beat, 0.12), bar, beat + offset * 0.025)
        for beat, name in ((0, root), (1.5, fifth), (2, root), (3.5, fifth)):
            track.add("bass", upright(name, 1.3 if beat in (0, 2) else 0.45, track.beat, 0.8), bar, beat)
            track.add("drums", kick(0.3, 0.4), bar, beat)
        for step in range(8):
            accent = 0.06 if step % 2 else 0.035
            track.add("drums", shaker(accent * rnd.uniform(0.85, 1.15), seed=bar * 8 + step), bar, step * 0.5)
        for beat in clave[bar % 2]:
            track.add("drums", rim(0.12), bar, beat)
    track.balance(guitar=4.5, bass=0.6, drums=2.2)
    return track.render(master_cutoff=7500)


def cyber_neon():
    track = Track(bpm=100, bars=8)
    chords = [("A", ["A3", "C4", "E4", "A4"]), ("F", ["F3", "A3", "C4", "F4"]), ("C", ["C4", "E4", "G4", "C5"]),
              ("G", ["G3", "B3", "D4", "G4"]), ("A", ["A3", "C4", "E4", "A4"]), ("F", ["F3", "A3", "C4", "F4"]),
              ("D", ["D4", "F4", "A4", "D5"]), ("E", ["E3", "G#3", "B3", "E4"])]
    bass_roots = ["A1", "F1", "C2", "G1", "A1", "F1", "D2", "E2"]
    arp = [0, 1, 2, 3, 2, 1, 2, 3, 0, 2, 1, 3, 2, 3, 1, 2]
    for bar, (_, tones) in enumerate(chords):
        for step, index in enumerate(arp):
            velocity = 0.24 if step % 4 == 0 else 0.16
            track.add("arp", saw_lead(tones[index], 0.11, velocity), bar, step * 0.25)
        root = bass_roots[bar]
        octave = root[:-1] + str(int(root[-1]) + 1)
        for step in range(8):
            track.add("bass", synth_bass(octave if step % 2 else root, 0.45, track.beat, 0.5), bar, step * 0.5)
        track.add("pad", pad(tones[:3], 4, track.beat, cutoff=1100, velocity=0.6, rise=0.3), bar, 0)
        for beat in (0, 2):
            track.add("drums", kick(0.85, 1.0), bar, beat)
        for beat in (1, 3):
            track.add("drums", gated_snare(0.32, seed=bar * 2 + beat), bar, beat)
        for step in range(8):
            track.add("drums", hat(0.09 if step % 2 else 0.05, seed=bar * 8 + step), bar, step * 0.5)
        if bar % 2 == 1:
            track.add("drums", hat(0.08, open_=True, seed=bar), bar, 3.5)
    for bus in ("arp", "bass", "pad"):
        track.pump(bus)
    track.balance(arp=2.0, drums=0.8, bass=0.75)
    return track.render(master_cutoff=9000, peak=0.8)


def ruby_velvet():
    track = Track(bpm=66, bars=8)
    swing = 0.62
    chords = [
        [(0, 4, ["Eb3", "G3", "Bb3", "D4"])], [(0, 4, ["Eb3", "G3", "Bb3", "D4"])],
        [(0, 4, ["Ab3", "C4", "Eb4", "G4"])], [(0, 4, ["Ab3", "C4", "Eb4", "G4"])],
        [(0, 4, ["Gb3", "C4", "Eb4"])], [(0, 4, ["F3", "B3", "D4", "Ab4"])],
        [(0, 4, ["Eb3", "G3", "Bb3", "D4"])], [(0, 2, ["F3", "Ab3", "C4"]), (2, 2, ["F3", "B3", "D4", "Ab4"])],
    ]
    bass = [["C2", "G1"], ["C2", "Bb1"], ["F2", "C2"], ["F2", "Eb2"], ["Ab1", "Eb2"], ["G1", "D2"], ["C2", "Eb2"],
            ["D2", "G1"]]
    melody = [[(0, "G4", 1.5), (1 + swing, "F4", 0.38), (2, "Eb4", 2)],
              [(0.5, "D4", 1), (1 + swing, "Eb4", 0.38), (2, "G4", 1), (3, "Bb4", 1)],
              [(0, "C5", 2.5), (2 + swing, "Ab4", 1.2)], [(0, "G4", 1), (1, "F4", 1), (2, "Eb4", 2)],
              [(0, "Eb4", 1.5), (1 + swing, "C4", 0.38), (2, "Gb4", 2)], [(0, "F4", 1), (1, "D4", 1), (2, "B3", 2)],
              [(0, "C4", 3)], [(2, "Ab4", 1), (3, "G4", 1)]]
    for bar in range(8):
        for start, length, voicing in chords[bar]:
            for offset, name in enumerate(voicing):
                track.add("keys", epiano(name, length * 0.92, track.beat, 0.26, dark=True), bar, start + offset * 0.02)
        for index, name in enumerate(bass[bar]):
            track.add("bass", upright(name, 1.9, track.beat, 0.85), bar, index * 2)
        for beat, name, length in melody[bar]:
            track.add("lead", vibes(name, length, track.beat, 0.33), bar, beat)
        for beat in (0, 1, 1 + swing, 2, 3, 3 + swing):
            track.add("drums", ride(0.045, seed=bar * 9 + int(beat * 10)), bar, beat)
        for beat in (1, 3):
            track.add("drums", brush(0.45, 0.05, seed=bar * 5 + beat), bar, beat - 0.12)
        track.add("drums", kick(0.28, 0.4), bar, 0)
    track.balance(bass=0.6, lead=1.4, drums=3.0)
    return track.render(master_cutoff=6000, peak=0.8)


THEMES = {
    "emerald": emerald,
    "royal_navy": royal_navy,
    "amber_gold": amber_gold,
    "cyber_neon": cyber_neon,
    "ruby_velvet": ruby_velvet,
}


def write(path, samples):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, "wb") as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(SR)
        out.writeframes(b"".join(struct.pack("<h", int(max(-1.0, min(1.0, v)) * 32767)) for v in samples))


def main():
    for theme, compose in THEMES.items():
        write(os.path.join(ROOT, f"{theme}.wav"), compose())


if __name__ == "__main__":
    main()
