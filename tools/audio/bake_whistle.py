"""Pea whistle bake (SND-08): FM tone + pea trill noise, seeded. Usage: python tools/audio/bake_whistle.py [outdir]

Patterns (seconds): short 0.30, long 1.20, goal 0.70, full = three blasts (0.45 + 0.18 + 0.45 + 0.18 + 0.90),
touchline (1888, Q8) 0.55, lower and breathier.
"""
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from synth_common import SR, fft_filter, normalise, rng, t_axis, to_ogg  # noqa: E402

SEED = 1888


def blast(sec, f0, name, breath=0.25, trill_hz=34.0, bend=1.0, seed=SEED):
    r = rng(seed, name)
    t = t_axis(sec)
    f = f0 * (1 + 0.025 * bend * np.exp(-t / 0.05) - 0.012 * (t / sec))  # blown-in overshoot, slight sag
    ph = 2 * np.pi * np.cumsum(f) / SR
    mod = np.sin(2 * np.pi * f0 * 1.5 * t) * 1.6  # FM brightness
    tone = np.sin(ph + mod * 0.5)
    jitter = 1 + 0.08 * np.cumsum(r.normal(0, 0.002, len(t)))
    trill = 0.72 + 0.28 * np.sin(2 * np.pi * np.cumsum(trill_hz * jitter) / SR)  # the pea
    noise = fft_filter(r.normal(0, 1, len(t)), lo=2000, hi=6500) * breath
    x = (tone + noise) * trill
    n = len(t)
    a, rel = int(0.012 * SR), int(0.03 * SR)
    e = np.ones(n)
    e[:a] = np.linspace(0, 1, a)
    e[-rel:] = np.linspace(1, 0, rel)
    return x * e


def silence(sec):
    return np.zeros(int(sec * SR))


def pattern(name, seed=SEED):
    if name == "short":
        return blast(0.30, 2850, "short", seed=seed)
    if name == "long":
        return blast(1.20, 2800, "long", seed=seed)
    if name == "goal":
        return blast(0.70, 2900, "goal", breath=0.3, seed=seed)
    if name == "full":
        return np.concatenate([blast(0.45, 2850, "full1", seed=seed), silence(0.18),
                               blast(0.45, 2850, "full2", seed=seed), silence(0.18),
                               blast(0.90, 2800, "full3", seed=seed)])
    if name == "touchline":
        x = blast(0.55, 2350, "touchline", breath=0.55, trill_hz=28.0, bend=0.6, seed=seed)
        return fft_filter(x, hi=3800) * 0.8
    raise KeyError(name)


NAMES = ["short", "long", "goal", "full", "touchline"]
DURATIONS = {"short": 0.30, "long": 1.20, "goal": 0.70, "full": 2.16, "touchline": 0.55}


def bake(outdir: Path, seed=SEED):
    files = {}
    for n in NAMES:
        x = normalise(pattern(n, seed), -3.0)
        p = outdir / f"whistle_{n}.ogg"
        to_ogg(x, p, quality=3)
        files[n] = p
    return files


if __name__ == "__main__":
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("futtoboru-core/src/main/resources/audio/sfx")
    for n, p in bake(out).items():
        print(p)
