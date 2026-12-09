"""SND-09: bakes the crowd set by layering grains cut from recorded public-domain group takes (never one synthesised
noise). Seeded: the same seed and takes give the same samples.

    python tools/audio/bake_crowd.py <takes_dir> [out_dir] [seed]

<takes_dir> holds Applause_i.ogg and Applause_ii.ogg (Wikimedia Commons, PD, see build_manifest_crowd.py).
Beds are circular: grains wrap around the end and filters run on the FFT, so the loop seam is continuous.
Beds are stereo (two independent grain clouds), one-shots mono. Needs ffmpeg on PATH.
"""
import subprocess
import sys
import wave
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from recordings import load  # noqa: E402
from synth_common import SR, fft_filter, rng  # noqa: E402

SEED = 1888
TAKES = ["Applause_i.ogg", "Applause_ii.ogg"]

# name -> params. dur s, grains per second, grain length range s, pitch range (resample factor), band (hp, lp Hz),
# lfo = (cycles per loop, depth) for circular beds, rms = target rms (beds)
BEDS = {
    "bed_murmur": dict(dur=12.0, rate=70, glen=(0.25, 0.5), pitch=(0.55, 0.85), band=(120, 900), lfo=(3, 0.15), rms=0.06),
    "bed_excite": dict(dur=10.0, rate=140, glen=(0.15, 0.35), pitch=(0.75, 1.2), band=(250, 3800), lfo=(2, 0.25), rms=0.10),
    "bed_jeer": dict(dur=10.0, rate=60, glen=(0.3, 0.6), pitch=(0.5, 0.75), band=(150, 1100), lfo=(5, 0.3), rms=0.09),
}


def _wrap_add(buf, seg, pos):
    idx = (pos + np.arange(len(seg))) % len(buf)
    np.add.at(buf, idx, seg)


def _grain(take, r, glen, pitch):
    """One windowed grain: loud-ish region of a take, resampled by a pitch factor."""
    n_src = int(r.uniform(*glen) * SR * pitch)
    for _ in range(20):  # skip near-silent starts
        a = int(r.integers(0, max(1, len(take) - n_src - 1)))
        seg = take[a:a + n_src]
        if len(seg) == n_src and np.sqrt(np.mean(seg ** 2)) > 0.35 * np.sqrt(np.mean(take ** 2)):
            break
    n_out = max(8, int(n_src / pitch))
    g = np.interp(np.linspace(0, len(seg) - 1, n_out), np.arange(len(seg)), seg)
    return g * np.hanning(n_out)


def bed(name, takes, seed=SEED, channel=0):
    p = BEDS[name]
    r = rng(seed, f"{name}:{channel}")
    n = int(p["dur"] * SR)
    out = np.zeros(n)
    for _ in range(int(p["dur"] * p["rate"])):
        t = takes[int(r.integers(0, len(takes)))]
        g = _grain(t, r, p["glen"], r.uniform(*p["pitch"]))
        _wrap_add(out, g * np.exp(r.normal(0, 0.4)), int(r.integers(0, n)))
    out = fft_filter(out, *p["band"])
    cycles, depth = p["lfo"]
    out *= 1 + depth * np.sin(2 * np.pi * cycles * np.arange(n) / n + r.uniform(0, 6.28))
    out = np.tanh(out / (3 * np.std(out)))  # flatten the loudest claps so the bed stays a bed
    out *= p["rms"] / np.sqrt(np.mean(out ** 2))
    return out.astype(np.float32)


def bed_stereo(name, takes, seed=SEED):
    return np.stack([bed(name, takes, seed, 0), bed(name, takes, seed, 1)], axis=1)


# one-shots: dur, grains, glen, pitch, band, envelope (attack s, hold s, decay s), peak dBFS
SHOTS = {
    "roar": dict(dur=3.4, n=260, glen=(0.15, 0.4), pitch=(0.8, 1.25), band=(200, 4500), env=(0.45, 0.9, 1.8)),
    "groan": dict(dur=2.4, n=120, glen=(0.3, 0.6), pitch=(0.5, 0.75), band=(100, 1100), env=(0.25, 0.5, 1.4)),
    "away_cheer": dict(dur=2.6, n=90, glen=(0.12, 0.3), pitch=(1.0, 1.4), band=(400, 5000), env=(0.2, 0.6, 1.5)),
    "ooh": dict(dur=1.6, n=70, glen=(0.2, 0.4), pitch=(0.6, 0.85), band=(250, 1900), env=(0.3, 0.3, 0.8)),
    "boo": dict(dur=2.2, n=100, glen=(0.3, 0.6), pitch=(0.5, 0.7), band=(120, 800), env=(0.3, 0.8, 1.0)),
}


def shot(name, takes, seed=SEED):
    p = SHOTS[name]
    r = rng(seed, name)
    n = int(p["dur"] * SR)
    out = np.zeros(n + SR)
    for _ in range(p["n"]):
        g = _grain(takes[int(r.integers(0, len(takes)))], r, p["glen"], r.uniform(*p["pitch"]))
        pos = int(r.integers(0, max(1, n - len(g))))
        out[pos:pos + len(g)] += g * np.exp(r.normal(0, 0.4))
    out = fft_filter(out[:n], *p["band"])
    a, h, d = p["env"]
    t = np.arange(n) / SR
    env = np.clip(t / a, 0, 1) ** 1.5 * np.where(t < a + h, 1.0, np.exp(-(t - a - h) / (d / 3)))
    env *= np.clip((p["dur"] - t) / 0.08, 0, 1)
    out = np.tanh(out * env / (2.5 * np.std(out)))
    return (out / np.abs(out).max() * 10 ** (-1 / 20)).astype(np.float32)


def applause(takes_by_name, seed=SEED):
    """The two recorded applause cuts: 'polite' (Applause_ii, quieter, shorter) and 'full' (Applause_i)."""
    def cut(x, start, dur, fi, fo):
        s = x[int(start * SR):int((start + dur) * SR)].copy()
        s[:int(fi * SR)] *= np.linspace(0, 1, int(fi * SR))
        s[-int(fo * SR):] *= np.linspace(1, 0, int(fo * SR))
        return (s / np.abs(s).max() * 10 ** (-1 / 20)).astype(np.float32)
    return {"applause_full": cut(takes_by_name["Applause_i.ogg"], 0.5, 6.0, 0.25, 2.0),
            "applause_polite": cut(takes_by_name["Applause_ii.ogg"], 0.3, 4.5, 0.2, 1.5)}


def chant(takes, seed=SEED, bpm=112, beats=8):
    """Wordless 1960s terrace sound: rhythmic clapping (clap clap clap-clap-clap) from many short grains, circular."""
    r = rng(seed, "chant_clap")
    beat = 60 / bpm
    n = int(beats * beat * SR)
    out = np.zeros(n)
    pattern = [1.0, 0.7, 0.7, 0.55, 0.55, 0.55, 1.0, 0.0]  # 8 beats, last is a rest
    for i, w in enumerate(pattern[:beats]):
        if not w:
            continue
        for _ in range(40):  # a terrace of men: each clap is a cloud of jittered grains
            g = _grain(takes[int(r.integers(0, len(takes)))], r, (0.06, 0.12), r.uniform(0.9, 1.3))
            _wrap_add(out, g * w * np.exp(r.normal(0, 0.4)), int((i * beat + r.normal(0, 0.012)) * SR) % n)
    out = fft_filter(out, 500, 6000)
    out = np.tanh(out / (3 * np.std(out)))
    out *= 0.10 / np.sqrt(np.mean(out ** 2))
    return out.astype(np.float32), n / SR


def swell(takes, seed=SEED):
    """Wordless humming terrace swell (low, slow grains) as a circular loop."""
    r = rng(seed, "chant_swell")
    dur = 10.0
    n = int(dur * SR)
    out = np.zeros(n)
    for _ in range(int(dur * 50)):
        g = _grain(takes[int(r.integers(0, len(takes)))], r, (0.4, 0.8), r.uniform(0.45, 0.65))
        _wrap_add(out, g * np.exp(r.normal(0, 0.4)), int(r.integers(0, n)))
    out = fft_filter(out, 90, 700)
    out *= 1 + 0.35 * np.sin(2 * np.pi * 2 * np.arange(n) / n)
    out = np.tanh(out / (3 * np.std(out)))
    out *= 0.08 / np.sqrt(np.mean(out ** 2))
    return out.astype(np.float32)


def load_takes(takes_dir):
    return {t: load(Path(takes_dir) / t) for t in TAKES}


def all_clips(takes_by_name, seed=SEED):
    """name -> float array (n,) or (n, 2) for every file of the set."""
    takes = list(takes_by_name.values())
    clips = {n: bed_stereo(n, takes, seed) for n in BEDS}
    clips.update({n: shot(n, takes, seed) for n in SHOTS})
    clips.update(applause(takes_by_name, seed))
    clips["chant_clap"] = chant(takes, seed)[0]
    clips["chant_swell"] = swell(takes, seed)
    return clips


def to_ogg(x, out: Path, quality=3):
    """Mono or stereo float -> OGG Vorbis 44.1 kHz via ffmpeg, bit-exact flags like synth_common.to_ogg."""
    x = np.asarray(x)
    ch = 1 if x.ndim == 1 else x.shape[1]
    tmp = out.with_suffix(".tmp.wav")
    out.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(tmp), "wb") as w:
        w.setnchannels(ch)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
    try:
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(tmp), "-map_metadata", "-1",
                        "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis",
                        "-q:a", str(quality), "-serial_offset", "1", str(out)], check=True)
    finally:
        tmp.unlink(missing_ok=True)


def bake(takes_dir, out_dir, seed=SEED):
    for name, x in all_clips(load_takes(takes_dir), seed).items():
        to_ogg(x, Path(out_dir) / f"{name}.ogg", quality=2 if name.startswith("bed") or name.startswith("chant") else 3)


if __name__ == "__main__":
    default_out = Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/audio/crowd"
    bake(sys.argv[1], Path(sys.argv[2]) if len(sys.argv) > 2 else default_out,
         int(sys.argv[3]) if len(sys.argv) > 3 else SEED)
