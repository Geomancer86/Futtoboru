"""Recorded-take helpers for SND-08: decode with ffmpeg only (nothing is executed from the download folder),
find hits, cut, fade. Usage to inspect a take: python -I tools/audio/recordings.py <dir>/<file>.ogg ...
"""
import subprocess
import sys

import numpy as np

SR = 44100


def load(path):
    """Decode any audio file to mono float32 at 44.1 kHz via ffmpeg."""
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(path), "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype="<f4").astype(np.float64)


def onsets(x, frac=0.25, min_gap_s=0.25):
    """Start times (s) where the 10 ms RMS envelope rises through frac * peak."""
    h = SR // 100
    e = np.sqrt(np.convolve(x ** 2, np.ones(h) / h, "same"))[::h]
    thr = frac * e.max()
    out = []
    for i in range(1, len(e)):
        if e[i] > thr >= e[i - 1] and (not out or i - out[-1] > min_gap_s * 100):
            out.append(i)
    return [i * 0.01 for i in out]


def cut(x, start_s, dur_s, pre_s=0.005, fade_s=0.04):
    a = max(0, int((start_s - pre_s) * SR))
    seg = x[a:a + int(dur_s * SR)].copy()
    f = min(int(fade_s * SR), len(seg))
    seg[-f:] *= np.linspace(1, 0, f)
    return seg


if __name__ == "__main__":
    for p in sys.argv[1:]:
        s = load(p)
        print(p, round(len(s) / SR, 2), "s peak", round(float(np.abs(s).max()), 2), [round(o, 2) for o in onsets(s)])
