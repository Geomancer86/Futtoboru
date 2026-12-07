"""Ball / body / wood / net SFX bake (SND-08), numpy, seeded. Usage: python tools/audio/bake_sfx.py [recordings_dir]

Built from damped sweeps, band-limited noise and modal resonators; nothing is sampled.
"""
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
import recordings  # noqa: E402
from synth_common import SR, env_exp, fft_filter, normalise, rng, t_axis, to_ogg  # noqa: E402

SEED = 1888


def thud(sec, f_hi, f_lo, decay):
    t = t_axis(sec)
    f = f_lo + (f_hi - f_lo) * np.exp(-t / 0.025)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * env_exp(len(t), decay)


def slap(sec, lo, hi, decay, name, seed=SEED):
    n = rng(seed, name).normal(0, 1, int(sec * SR))
    return fft_filter(n, lo=lo, hi=hi) * env_exp(len(n), decay, 0.0008)


def mix(*parts):
    out = np.zeros(max(len(p) for p in parts))
    for p in parts:
        out[:len(p)] += p
    return out


def modes(sec, freqs, decays, amps):
    t = t_axis(sec)
    return sum(a * np.sin(2 * np.pi * f * t) * np.exp(-t / d) for f, d, a in zip(freqs, decays, amps))


def kick(level, seed=SEED):
    sec, fh, fl, dec, sl, top = {"soft": (0.18, 140, 70, 0.05, 0.5, 2200), "firm": (0.24, 170, 62, 0.07, 0.8, 3200),
                                 "hard": (0.32, 210, 55, 0.10, 1.1, 4800)}[level]
    return mix(thud(sec, fh, fl, dec), slap(sec, 600, top, dec * 0.35, "kick" + level, seed) * sl * 0.8,
               thud(sec, fh * 2.2, fl * 2, dec * 0.4) * 0.2)


def header(seed=SEED):
    return mix(thud(0.16, 200, 95, 0.04), slap(0.16, 300, 1800, 0.018, "header", seed) * 0.7)


def catch(seed=SEED):
    return mix(slap(0.14, 500, 3500, 0.025, "catch", seed), thud(0.14, 150, 80, 0.035) * 0.7)


def parry(seed=SEED):
    return mix(slap(0.18, 900, 6500, 0.03, "parry", seed), thud(0.18, 260, 120, 0.04) * 0.5)


def punch(seed=SEED):
    return mix(thud(0.24, 180, 70, 0.07), slap(0.24, 250, 2500, 0.04, "punch", seed) * 0.9)


def bounce(wet, seed=SEED):
    if wet:
        return fft_filter(mix(thud(0.2, 130, 60, 0.05), slap(0.2, 150, 900, 0.03, "bw", seed) * 0.5), hi=1500)
    return mix(thud(0.18, 190, 85, 0.045), slap(0.18, 500, 3000, 0.012, "bd", seed) * 0.5)


def wood(seed=SEED):
    f = np.array([430.0, 1020.0, 1760.0, 2650.0]) * (1 + rng(seed, "wood").normal(0, 0.01, 4))
    return mix(modes(0.5, f, [0.13, 0.08, 0.05, 0.03], [1.0, 0.7, 0.4, 0.2]),
               slap(0.5, 1000, 6000, 0.004, "wood", seed) * 0.9)


def charge(seed=SEED):
    return mix(thud(0.35, 120, 55, 0.09) * 1.2, slap(0.35, 120, 1500, 0.09, "charge", seed) * 0.9,
               slap(0.35, 1200, 4000, 0.02, "chargeh", seed) * 0.3)


def net(seed=SEED):
    r = rng(seed, "net")
    n = int(0.7 * SR)
    t = np.arange(n) / SR
    noise = fft_filter(r.normal(0, 1, n), lo=1500, hi=7000)
    swell = np.minimum(t / 0.05, 1) * np.exp(-t / 0.22)
    return noise * swell * (0.6 + 0.4 * np.sin(2 * np.pi * 23 * t + r.uniform(0, 6.28)))


CUES = {
    "kick_soft": lambda s: kick("soft", s), "kick_firm": lambda s: kick("firm", s), "kick_hard": lambda s: kick("hard", s),
    "header": header, "keeper_catch": catch, "keeper_parry": parry, "keeper_punch": punch,
    "bounce_dry": lambda s: bounce(False, s), "bounce_wet": lambda s: bounce(True, s),
    "woodwork": wood, "charge": charge, "net": net,
}


# Recorded takes (Wikimedia Commons, public domain, author "stephan"): output name -> (file, hit start s, length s, kind).
# Download them into an empty folder outside the repo and pass it as argv[1] / rec_dir (see tools/audio/README in the
# manifest edits). Anything without a take stays synthetic.
RECORDED = {
    "woodwork": ("Hitting_wooden_pole.ogg", 1.30, 0.55, "wood"),
    "woodwork_2": ("Hitting_wooden_pole.ogg", 1.90, 0.55, "wood"),
    "woodwork_3": ("Knocking_on_wood_or_door.ogg", 2.47, 0.55, "wood"),
    "net": ("Hitting_a_wire_cage.ogg", 0.83, 1.00, "net"),
}


def from_recording(name, rec_dir, seed=SEED):
    """Trim the take, then layer the seeded synthetic tail UNDER it."""
    fname, start, dur, kind = RECORDED[name]
    take = recordings.cut(recordings.load(Path(rec_dir) / fname), start, dur)
    take = take / (np.abs(take).max() or 1.0)
    if kind == "wood":  # a low post body thud under the recorded knock
        return mix(take, thud(0.35, 130, 70, 0.07) * 0.25, slap(0.2, 80, 700, 0.03, name + "tail", seed) * 0.2)
    take = fft_filter(take, lo=300, hi=6000) * 0.7  # cage rattle, softened, under a seeded cloth swish
    return mix(take, net(seed) * 0.6)


def samples(name, seed=SEED, rec_dir=None):
    if rec_dir and name in RECORDED:
        return normalise(from_recording(name, rec_dir, seed), -1.0)
    return normalise(CUES[name](seed), -1.0)


def names(rec_dir=None):
    return list(CUES) + ([n for n in RECORDED if n not in CUES] if rec_dir else [])


def bake(outdir: Path, seed=SEED, rec_dir=None):
    files = {}
    for n in names(rec_dir):
        p = outdir / f"{n}.ogg"
        to_ogg(samples(n, seed, rec_dir), p, quality=3 if n in RECORDED else 2)
        files[n] = p
    return files


if __name__ == "__main__":
    rec = sys.argv[1] if len(sys.argv) > 1 else None
    out = Path("futtoboru-core/src/main/resources/audio/sfx")
    for n, p in bake(out, SEED, rec).items():
        print(p)
