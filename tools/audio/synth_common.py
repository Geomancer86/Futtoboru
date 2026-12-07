"""Shared helpers for the seeded SFX bakes (numpy only; OGG encode via ffmpeg). SND-08."""
import hashlib
import subprocess
import wave
from pathlib import Path

import numpy as np

SR = 44100


def rng(seed: int, name: str) -> np.random.Generator:
    h = int.from_bytes(hashlib.sha256(f"{seed}:{name}".encode()).digest()[:8], "big")
    return np.random.default_rng(h)


def t_axis(sec: float) -> np.ndarray:
    return np.arange(int(sec * SR)) / SR


def fft_filter(x, lo=None, hi=None):
    """Smooth band limit (lo = highpass Hz, hi = lowpass Hz)."""
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = np.ones_like(f)
    if hi:
        g *= 1 / (1 + (f / hi) ** 4)
    if lo:
        g *= 1 - 1 / (1 + (f / lo) ** 4)
    return np.fft.irfft(spec * g, len(x))


def env_exp(n, decay_s, attack_s=0.002):
    t = np.arange(n) / SR
    e = np.exp(-t / decay_s)
    a = int(attack_s * SR)
    if a:
        e[:a] *= np.linspace(0, 1, a)
    return e


def normalise(x, peak_db=-1.0):
    m = float(np.max(np.abs(x))) or 1.0
    return (x / m * 10 ** (peak_db / 20)).astype(np.float32)


def pcm16(x):
    return (np.clip(x, -1, 1) * 32767).astype("<i2")


def write_wav(path: Path, x):
    with wave.open(str(path), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm16(x).tobytes())


def to_ogg(x, out: Path, quality=3):
    """Encode mono float samples to OGG Vorbis 44.1 kHz. Needs ffmpeg on PATH."""
    out.parent.mkdir(parents=True, exist_ok=True)
    tmp = out.with_suffix(".tmp.wav")
    write_wav(tmp, x)
    try:
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(tmp), "-map_metadata", "-1",
                        "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis",
                        "-q:a", str(quality), "-serial_offset", "1", str(out)], check=True)
    finally:
        tmp.unlink(missing_ok=True)


def pcm_sha(x) -> str:
    return hashlib.sha256(pcm16(x).tobytes()).hexdigest()


def sha256_file(p: Path) -> str:
    return hashlib.sha256(p.read_bytes()).hexdigest()
