"""SND-09 tests: seeded bake is deterministic, beds loop seamlessly, manifest covers every crowd file and cue."""
import json
import os
import sys
from pathlib import Path

import numpy as np
import pytest

sys.path.insert(0, str(Path(__file__).parent))
import bake_crowd  # noqa: E402
from synth_common import SR, sha256_file  # noqa: E402

RES = Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/audio"
LICENCES = {"CC0-1.0", "PD", "own-recording", "generated"}
CROWD_CUES = ["bed_murmur", "bed_excite", "bed_jeer", "roar", "groan", "away_cheer", "ooh", "boo", "applause", "chant"]


def fake_takes():
    """Two noisy 'applause' takes so the bake tests need no download."""
    r = np.random.default_rng(3)
    out = {}
    for name in bake_crowd.TAKES:
        x = r.normal(0, 0.1, 6 * SR) * (1 + (r.random(6 * SR) > 0.999) * 8)
        out[name] = x
    return out


def sha(x):
    import hashlib
    return hashlib.sha256(np.asarray(x, dtype="<f4").tobytes()).hexdigest()


def test_bake_deterministic_per_seed():
    t = fake_takes()
    a = bake_crowd.shot("roar", list(t.values()), 7)
    assert sha(a) == sha(bake_crowd.shot("roar", list(t.values()), 7))
    assert sha(a) != sha(bake_crowd.shot("roar", list(t.values()), 8))
    b = bake_crowd.bed("bed_murmur", list(t.values()), 7, 0)
    assert sha(b) == sha(bake_crowd.bed("bed_murmur", list(t.values()), 7, 0))
    assert sha(b) != sha(bake_crowd.bed("bed_murmur", list(t.values()), 7, 1))


def test_beds_loop_seamlessly():
    t = list(fake_takes().values())
    for n in bake_crowd.BEDS:
        x = bake_crowd.bed(n, t, 7)
        step = np.abs(np.diff(x))
        seam = abs(float(x[0]) - float(x[-1]))
        # the end-to-start step must look like any other step of the bed (circular grains + FFT filter)
        assert seam < 6 * step.mean() and seam < 0.1 * np.abs(x).max(), (n, seam, step.mean())
    for x in (bake_crowd.chant(t, 7)[0], bake_crowd.swell(t, 7)):
        assert abs(float(x[0]) - float(x[-1])) < 6 * np.abs(np.diff(x)).mean()


def test_shipped_beds_loop_seamlessly():
    from recordings import load
    for n in ("bed_murmur", "bed_excite", "bed_jeer", "chant_clap", "chant_swell"):
        x = load(RES / "crowd" / f"{n}.ogg")
        seam = abs(float(x[0]) - float(x[-1]))
        assert seam < 6 * np.abs(np.diff(x)).mean() + 0.01, (n, seam)


def test_real_takes_bake_deterministic_when_present():
    rec = os.environ.get("SND09_REC")
    if not rec:
        pytest.skip("set SND09_REC to the folder holding Applause_i.ogg and Applause_ii.ogg")
    t = list(bake_crowd.load_takes(rec).values())
    assert sha(bake_crowd.shot("boo", t, 7)) == sha(bake_crowd.shot("boo", t, 7))


def test_manifest_covers_every_crowd_file_and_cue():
    sources = {s["file"]: s for s in json.loads((RES / "sources.json").read_text(encoding="utf-8"))}
    files = sorted((RES / "crowd").glob("*.ogg"))
    assert files
    for f in files:
        e = sources[f"crowd/{f.name}"]
        assert e["sha256"] == sha256_file(f) and e["licence"] in LICENCES and e["url"] and e["edits"]
    sounds = json.loads((RES / "sounds.json").read_text(encoding="utf-8"))
    used = set()
    for cid in CROWD_CUES:
        assert sounds[cid], cid
        for c in sounds[cid]:
            assert c["bus"] == "crowd" and c["files"] and c["status"] == "placeholder", cid
            for f in c["files"]:
                used.add(f)
                assert c["durationMs"][f] > 0
    assert used == {f"crowd/{f.name}" for f in files}
    assert all(c.get("from", 0) >= 1965 for c in sounds["chant"])
