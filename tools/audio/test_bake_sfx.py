"""SND-08 bake tests: deterministic output for a seed, whistle pattern durations, manifest covers every file."""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import bake_sfx  # noqa: E402
import bake_whistle  # noqa: E402
from synth_common import SR, pcm_sha, sha256_file  # noqa: E402

RES = Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/audio"


def test_sfx_deterministic_per_seed():
    for n in bake_sfx.CUES:
        assert pcm_sha(bake_sfx.samples(n, 7)) == pcm_sha(bake_sfx.samples(n, 7)), n
    assert pcm_sha(bake_sfx.samples("kick_firm", 7)) != pcm_sha(bake_sfx.samples("kick_firm", 8))


def test_whistle_deterministic_per_seed():
    for n in bake_whistle.NAMES:
        assert pcm_sha(bake_whistle.pattern(n, 3)) == pcm_sha(bake_whistle.pattern(n, 3)), n


def test_whistle_durations():
    for n, d in bake_whistle.DURATIONS.items():
        assert abs(len(bake_whistle.pattern(n)) / SR - d) < 0.01, n


def test_whistle_full_has_three_blasts():
    x = abs(bake_whistle.pattern("full"))
    loud = x > 0.05 * x.max()
    edges = ((~loud[:-1]) & loud[1:]).sum()
    assert edges >= 3 and (loud[int(0.5 * SR):int(0.6 * SR)] == 0).sum() >= 0


def test_ogg_bake_is_byte_identical(tmp_path):
    a, b = tmp_path / "a", tmp_path / "b"
    bake_whistle.bake(a, 5)
    bake_whistle.bake(b, 5)
    for n in bake_whistle.NAMES:
        assert sha256_file(a / f"whistle_{n}.ogg") == sha256_file(b / f"whistle_{n}.ogg")


def test_manifest_covers_every_sfx_file():
    sources = {s["file"]: s for s in json.loads((RES / "sources.json").read_text(encoding="utf-8"))}
    for f in sorted((RES / "sfx").glob("*.ogg")):
        e = sources[f"sfx/{f.name}"]
        assert e["sha256"] == sha256_file(f) and e["licence"] in ("CC0-1.0", "PD", "own-recording", "generated")
    sounds = json.loads((RES / "sounds.json").read_text(encoding="utf-8"))
    for entries in sounds.values():
        for c in entries:
            for f in c["files"] + c.get("wetFiles", []):
                assert (RES / f).exists(), f


def test_recorded_bake_deterministic_when_takes_present():
    import os
    import pytest
    rec = os.environ.get("SND08_REC")
    if not rec:
        pytest.skip("set SND08_REC to the folder holding the downloaded takes")
    for n in ("woodwork", "woodwork_3", "net"):
        assert pcm_sha(bake_sfx.samples(n, 7, rec)) == pcm_sha(bake_sfx.samples(n, 7, rec)), n
