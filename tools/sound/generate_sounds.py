"""Synthesizes every game sound effect into core composeResources.

Run with: python3 tools/sound/generate_sounds.py
"""

import math
import os
import random
import struct
import wave

SR = 32000
ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "core", "src", "commonMain", "composeResources", "files", "sfx")
PACKS = ["classic", "soft", "tech", "modern", "retro"]

NOTE_INDEX = {"C": -9, "C#": -8, "Db": -8, "D": -7, "D#": -6, "Eb": -6, "E": -5, "F": -4, "F#": -3, "Gb": -3,
              "G": -2, "G#": -1, "Ab": -1, "A": 0, "A#": 1, "Bb": 1, "B": 2}


def hz(name):
    pitch, octave = name[:-1], int(name[-1])
    return 440.0 * 2 ** ((NOTE_INDEX[pitch] + (octave - 4) * 12) / 12)


def silence(seconds):
    return [0.0] * int(seconds * SR)


def mix(target, source, at=0.0, gain=1.0):
    start = int(at * SR)
    needed = start + len(source)
    if needed > len(target):
        target.extend([0.0] * (needed - len(target)))
    for i, value in enumerate(source):
        target[start + i] += value * gain
    return target


def fade(samples, attack=0.002, release=0.006):
    attack_n = max(1, int(attack * SR))
    release_n = max(1, int(release * SR))
    n = len(samples)
    for i in range(min(attack_n, n)):
        samples[i] *= i / attack_n
    for i in range(min(release_n, n)):
        samples[n - 1 - i] *= i / release_n
    return samples


def normalize(samples, peak):
    loudest = max((abs(v) for v in samples), default=0.0)
    if loudest == 0:
        return samples
    scale = peak / loudest
    return [v * scale for v in samples]


def partials(freq, seconds, spectrum, attack=0.003, seed=0):
    rnd = random.Random(seed)
    n = int(seconds * SR)
    out = [0.0] * n
    for ratio, amp, decay in spectrum:
        f = freq * ratio
        if f >= SR * 0.45 or amp == 0:
            continue
        w = 2 * math.pi * f / SR
        k = math.exp(-1.0 / (max(decay, 0.001) * SR))
        phase = rnd.uniform(0, 0.3)
        e = amp
        for i in range(n):
            out[i] += e * math.sin(w * i + phase)
            e *= k
    return fade(out, attack, 0.008)


def pulse(freq, seconds, duty=0.25, decay=0.25, steps=15, frame=1 / 60):
    n = int(seconds * SR)
    out = [0.0] * n
    period = SR / freq
    k = math.exp(-frame / max(decay, 0.001))
    level = 1.0
    frame_n = int(frame * SR)
    for i in range(n):
        if i and i % frame_n == 0:
            level *= k
        stepped = round(level * steps) / steps
        out[i] = (1.0 if (i % period) < period * duty else -1.0) * stepped
    return fade(out, 0.001, 0.004)


def note(pack, name_or_freq, seconds, velocity=1.0):
    freq = hz(name_or_freq) if isinstance(name_or_freq, str) else name_or_freq
    if pack == "classic":
        tone = partials(freq, seconds, [(1, 1.0, seconds * 0.42), (2, 0.16, seconds * 0.2), (4.02, 0.2, seconds * 0.07),
                                        (9.9, 0.04, 0.015)], attack=0.0015)
    elif pack == "soft":
        tone = partials(freq * 0.5 if freq > 1400 else freq, seconds,
                        [(1, 1.0, seconds * 0.55), (2, 0.07, seconds * 0.3)], attack=0.018)
    elif pack == "modern":
        tone = partials(freq, seconds, [(1, 1.0, seconds * 0.5), (2.0, 0.22, seconds * 0.3), (2.004, 0.12, seconds * 0.3),
                                        (3.01, 0.1, seconds * 0.15), (5.43, 0.05, seconds * 0.06)], attack=0.003)
    elif pack == "tech":
        tone = partials(freq, seconds, [(1, 1.0, seconds * 0.28), (3, 0.33, seconds * 0.2), (5, 0.2, seconds * 0.14),
                                        (7, 0.13, seconds * 0.1), (9, 0.1, seconds * 0.07)], attack=0.001)
        mix(tone, partials(freq * 2, 0.012, [(1, 0.5, 0.006)], attack=0.0005))
    else:
        tone = pulse(freq, seconds, duty=0.25, decay=seconds * 0.45)
        tone = [v * 0.55 for v in tone]
    return [v * velocity for v in tone]


def sequence(pack, notes):
    out = []
    for at, name, seconds, velocity in notes:
        mix(out, note(pack, name, seconds, velocity), at)
    return out


def glide(pack, start, end, seconds, velocity=1.0, decay=None):
    n = int(seconds * SR)
    out = [0.0] * n
    phase = 0.0
    decay = decay or seconds * 0.5
    k = math.exp(-1.0 / (decay * SR))
    e = 1.0
    for i in range(n):
        t = i / n
        f = start * (end / start) ** t
        phase += 2 * math.pi * f / SR
        if pack == "retro":
            v = 0.55 if math.sin(phase) > 0.4 else -0.55
        elif pack == "tech":
            v = math.sin(phase) + math.sin(phase * 3) / 3 + math.sin(phase * 5) / 5
        else:
            v = math.sin(phase) + 0.15 * math.sin(phase * 2)
        out[i] = v * e * velocity
        e *= k
    return fade(out, 0.004 if pack != "soft" else 0.015, 0.01)


def noise(seconds, seed):
    rnd = random.Random(seed)
    return [rnd.uniform(-1, 1) for _ in range(int(seconds * SR))]


def biquad(samples, kind, f0, q=0.707):
    w0 = 2 * math.pi * f0 / SR
    cw, sw = math.cos(w0), math.sin(w0)
    alpha = sw / (2 * q)
    if kind == "lp":
        b0, b1, b2 = (1 - cw) / 2, 1 - cw, (1 - cw) / 2
    elif kind == "hp":
        b0, b1, b2 = (1 + cw) / 2, -(1 + cw), (1 + cw) / 2
    else:
        b0, b1, b2 = alpha, 0.0, -alpha
    a0, a1, a2 = 1 + alpha, -2 * cw, 1 - alpha
    b0, b1, b2, a1, a2 = b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0
    x1 = x2 = y1 = y2 = 0.0
    out = []
    for x in samples:
        y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2, x1, y2, y1 = x1, x, y1, y
        out.append(y)
    return out


def swept_band(samples, cutoff_at, damping=0.6):
    low = band = 0.0
    out = []
    n = len(samples)
    for i, x in enumerate(samples):
        f = 2 * math.sin(math.pi * min(cutoff_at(i / n), SR / 6.5) / SR)
        low += f * band
        high = x - low - damping * band
        band += f * high
        out.append(band)
    return out


def envelope(samples, shape):
    n = len(samples)
    return [v * shape(i / n) for i, v in enumerate(samples)]


def click(seconds=0.004, center=3800, seed=1):
    burst = biquad(noise(seconds, seed), "bp", center, q=1.2)
    return envelope(burst, lambda t: math.exp(-t * 6))


def modal_knock(modes, seed, brightness=1.0):
    rnd = random.Random(seed)
    longest = max(decay for _, _, decay in modes) * 5
    out = partials(1.0, longest, [(f * rnd.uniform(0.985, 1.015), amp, decay) for f, amp, decay in modes],
                   attack=0.0004, seed=seed)
    mix(out, click(0.005, 3000 + 2500 * brightness, seed), gain=0.35 * brightness)
    return out


def dice_contact(strength, seed):
    rnd = random.Random(seed)
    board = [(150, 0.9, 0.045), (310, 0.45, 0.03), (590, 0.25, 0.02)]
    body = [(2150, 0.35, 0.03), (3420, 0.28, 0.022), (5150, 0.16, 0.014), (7300, 0.08, 0.008)]
    hit = modal_knock(board, seed, brightness=0.4)
    mix(hit, modal_knock(body, seed + 7, brightness=strength), gain=0.4 + 0.6 * strength)
    if strength > 0.3:
        mix(hit, modal_knock(body, seed + 13, brightness=strength * 0.7), at=rnd.uniform(0.007, 0.013), gain=0.45 * strength)
    return [v * strength for v in hit]


def tumbling_whoosh(seconds, seed, speed, spin_hz=11.0, loudness=0.22):
    air = noise(seconds, seed)
    air = swept_band(air, lambda t: 500 + 1400 * speed(t), damping=0.9)
    air = envelope(air, lambda t: speed(t) * (0.65 + 0.35 * abs(math.sin(math.pi * spin_hz * t * seconds))))
    return normalize(air, loudness)


def dice_throw():
    out = dice_contact(0.22, 101)
    mix(out, tumbling_whoosh(0.95, 102, lambda t: abs(math.cos(math.pi * t)) ** 1.4))
    return fade(normalize(out, 0.55), 0.0005, 0.08)


def dice_hit_hard():
    out = dice_contact(1.0, 201)
    mix(out, tumbling_whoosh(0.62, 202, lambda t: 0.6 * abs(math.cos(math.pi * t)) ** 1.6, loudness=0.12), at=0.04)
    return fade(normalize(out, 0.92), 0.0003, 0.05)


def dice_hit_medium():
    return fade(normalize(dice_contact(0.65, 301), 0.7), 0.0003, 0.02)


def dice_hit_soft():
    return fade(normalize(dice_contact(0.4, 401), 0.5), 0.0003, 0.02)


def dice_settle():
    out = dice_contact(0.28, 501)
    for at, strength, seed in [(0.075, 0.16, 502), (0.13, 0.11, 503), (0.17, 0.08, 504), (0.195, 0.05, 505)]:
        mix(out, dice_contact(strength, seed), at=at)
    return fade(normalize(out, 0.36), 0.0003, 0.03)


def ui_tap(pack):
    out = note(pack, "E6", 0.06, 0.5)
    if pack != "retro":
        mix(out, click(0.003, 4200, 11), gain=0.25)
    return normalize(out, 0.42)


def coin(pack):
    out = sequence(pack, [(0, "B5", 0.14, 0.75), (0.075, "E6", 0.5, 1.0)])
    if pack in ("classic", "modern"):
        mix(out, partials(hz("E6") * 2.76, 0.3, [(1, 0.12, 0.08)]), at=0.075)
    return normalize(out, 0.8)


def token_step(pack):
    if pack == "retro":
        out = pulse(hz("A4"), 0.09, duty=0.5, decay=0.03)
    else:
        out = modal_knock([(hz("G4"), 0.8, 0.05), (hz("G4") * 2.9, 0.25, 0.02)], 21, brightness=0.5)
        if pack == "soft":
            out = biquad(out, "lp", 1800)
    return normalize(fade(out[:int(0.14 * SR)]), 0.55)


def place_service(pack):
    return normalize(sequence(pack, [(0, "E5", 0.4, 0.85), (0.16, "C5", 0.55, 0.75)]), 0.75)


def place_card(pack):
    swish = swept_band(noise(0.22, 31), lambda t: 3200 - 2300 * t, damping=0.8)
    swish = envelope(swish, lambda t: min(1.0, t * 12) * (1 - t) ** 1.5)
    out = normalize(swish, 0.5)
    mix(out, click(0.004, 2600, 32), at=0.19, gain=0.6)
    if pack == "retro":
        out = [round(v * 8) / 8 for v in out]
    elif pack == "tech":
        out = biquad(out, "hp", 900)
    elif pack == "soft":
        out = biquad(out, "lp", 2600)
    mix(out, note(pack, "A5", 0.18, 0.25), at=0.18)
    return normalize(out, 0.6)


def place_loss(pack):
    return normalize(sequence(pack, [(0, "G4", 0.32, 0.8), (0.14, "Eb4", 0.36, 0.75), (0.28, "C4", 0.6, 0.7)]), 0.72)


def place_asset(pack):
    return normalize(sequence(pack, [(0, "C5", 0.3, 0.7), (0.07, "E5", 0.3, 0.75), (0.14, "G5", 0.3, 0.8),
                                     (0.21, "C6", 0.7, 0.9)]), 0.8)


def place_life(pack):
    chord = [(0, "F4", 1.1, 0.55), (0.035, "A4", 1.05, 0.6), (0.07, "C5", 1.0, 0.65), (0.105, "F5", 0.95, 0.7)]
    return normalize(sequence(pack, chord), 0.72)


def turn_start(pack):
    out = sequence(pack, [(0, "A4", 0.45, 0.8), (0.12, "E5", 0.75, 1.0)])
    mix(out, note(pack, "E6", 0.5, 0.18), at=0.12)
    return normalize(out, 0.75)


def trade_offer(pack):
    return normalize(sequence(pack, [(0, "D5", 0.28, 0.8), (0.11, "A5", 0.45, 0.9), (0.22, "D6", 0.35, 0.4)]), 0.72)


def victory(pack):
    fanfare = [(0, "C5", 0.32, 0.75), (0.11, "E5", 0.32, 0.8), (0.22, "G5", 0.32, 0.85), (0.36, "C6", 1.3, 1.0),
               (0.36, "G5", 1.25, 0.45), (0.36, "E5", 1.2, 0.4), (0.36, "C5", 1.2, 0.4)]
    return normalize(sequence(pack, fanfare), 0.85)


def market_crash(pack):
    out = glide(pack, 620, 140, 0.95, 0.8, decay=0.5)
    rumble = envelope(biquad(noise(1.0, 41), "lp", 220), lambda t: math.exp(-t * 3) * min(1.0, t * 30))
    mix(out, normalize(rumble, 0.6))
    mix(out, sequence(pack, [(0, "E4", 0.3, 0.4), (0.12, "C4", 0.5, 0.4)]))
    return normalize(out, 0.8)


def economy_shift(pack):
    air = swept_band(noise(0.7, 51), lambda t: 400 + 2600 * t, damping=0.7)
    air = normalize(envelope(air, lambda t: math.sin(math.pi * t) ** 1.5), 0.35)
    mix(air, sequence(pack, [(0.3, "D5", 0.4, 0.6), (0.42, "G5", 0.55, 0.75)]))
    return normalize(air, 0.72)


def auction_gavel(pack):
    out = []
    for at, gain, seed in [(0, 0.7, 61), (0.17, 1.0, 62)]:
        if pack == "retro":
            knock = pulse(hz("C3"), 0.12, duty=0.5, decay=0.04)
            mix(knock, [v * 0.4 for v in noise(0.03, seed)])
        else:
            knock = modal_knock([(220, 0.9, 0.08), (610, 0.45, 0.04), (1150, 0.25, 0.02)], seed, brightness=0.7)
        mix(out, knock, at=at, gain=gain)
    return normalize(out, 0.85)


def bid_tick(pack):
    if pack in ("tech", "retro"):
        out = note(pack, "E6", 0.06, 1.0)
    else:
        out = modal_knock([(1250, 0.8, 0.03), (2650, 0.35, 0.015)], 71, brightness=0.6)
    return normalize(fade(out[:int(0.09 * SR)]), 0.5)


def tax_alert(pack):
    bright = "tech" if pack == "classic" else pack
    return normalize(sequence(bright, [(0, "E5", 0.13, 0.9), (0.15, "E5", 0.22, 1.0)]), 0.65)


def dream_shimmer(pack):
    out = sequence(pack, [(i * 0.065, name, 0.7, 0.55 + i * 0.07)
                          for i, name in enumerate(["C5", "E5", "G5", "B5", "D6", "G6"])])
    rnd = random.Random(81)
    for _ in range(14):
        sparkle = partials(rnd.uniform(3000, 6500), 0.12, [(1, 0.12, 0.03)], attack=0.001)
        mix(out, sparkle, at=rnd.uniform(0.05, 0.9))
    return normalize(out, 0.75)


def chat_pop(pack):
    return normalize(glide(pack, 380, 920, 0.11, 1.0, decay=0.05), 0.5)


def risk_win(pack):
    out = sequence(pack, [(0, "G5", 0.22, 0.7), (0.06, "B5", 0.22, 0.75), (0.12, "D6", 0.22, 0.8),
                          (0.18, "G6", 0.6, 0.95)])
    mix(out, coin(pack), at=0.2, gain=0.35)
    return normalize(out, 0.8)


PACKED = {
    "ui_tap": ui_tap, "coin": coin, "token_step": token_step, "place_service": place_service,
    "place_card": place_card, "place_loss": place_loss, "place_asset": place_asset, "place_life": place_life,
    "turn_start": turn_start, "trade_offer": trade_offer, "victory": victory, "market_crash": market_crash,
    "economy_shift": economy_shift, "auction_gavel": auction_gavel, "bid_tick": bid_tick, "tax_alert": tax_alert,
    "dream_shimmer": dream_shimmer, "chat_pop": chat_pop, "risk_win": risk_win,
}

SHARED = {
    "dice_throw": dice_throw, "dice_hit_hard": dice_hit_hard, "dice_hit_medium": dice_hit_medium,
    "dice_hit_soft": dice_hit_soft, "dice_settle": dice_settle,
}

PACK_LEVEL = {"classic": 1.0, "soft": 0.82, "tech": 0.92, "modern": 0.95, "retro": 0.8}


def write(path, samples):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, "wb") as out:
        out.setnchannels(1)
        out.setsampwidth(2)
        out.setframerate(SR)
        out.writeframes(b"".join(struct.pack("<h", int(max(-1.0, min(1.0, v)) * 32767)) for v in samples))


def main():
    for name, build in SHARED.items():
        write(os.path.join(ROOT, f"{name}.wav"), build())
    for pack in PACKS:
        for name, build in PACKED.items():
            samples = [v * PACK_LEVEL[pack] for v in build(pack)]
            write(os.path.join(ROOT, pack, f"{name}.wav"), samples)


if __name__ == "__main__":
    main()
