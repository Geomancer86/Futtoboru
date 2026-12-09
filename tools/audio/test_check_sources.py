"""SND-03: tests for tools/audio/check_sources.py."""
import hashlib
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import check_sources  # noqa: E402

DATA = b"fake ogg"
SHA = hashlib.sha256(DATA).hexdigest()


def _write(tmp_path, sources, sounds, files=("sfx/kick.ogg",)):
    for f in files:
        p = tmp_path / f
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_bytes(DATA)
    (tmp_path / "sources.json").write_text(json.dumps(sources), encoding="utf-8")
    (tmp_path / "sounds.json").write_text(json.dumps(sounds), encoding="utf-8")
    return tmp_path


def _src(**over):
    s = {"file": "sfx/kick.ogg", "sha256": SHA, "author": "futtoboru contributors", "url": "",
         "licence": "generated", "fetched": "2026-12-07", "edits": "seed 1888; script tools/audio/bake_sfx.py"}
    s.update(over)
    return s


def _snd(**over):
    e = {"files": ["sfx/kick.ogg"], "bus": "effects", "maxVoices": 3, "durationMs": {"sfx/kick.ogg": 180}}
    e.update(over)
    return {"kick": [e]}


def test_shipped_manifests_pass():
    assert check_sources.problems() == []


def test_good_manifest_passes(tmp_path):
    assert check_sources.problems(_write(tmp_path, [_src()], _snd())) == []


def test_bad_licence(tmp_path):
    p = check_sources.problems(_write(tmp_path, [_src(licence="CC-BY-4.0", url="https://x")], _snd()))
    assert p == ["bad licence: sfx/kick.ogg 'CC-BY-4.0'"]


def test_sha_mismatch(tmp_path):
    p = check_sources.problems(_write(tmp_path, [_src(sha256="00")], _snd()))
    assert p == ["sha256 mismatch: sfx/kick.ogg"]


def test_unlisted_file_on_disk(tmp_path):
    p = check_sources.problems(_write(tmp_path, [_src()], _snd(), files=("sfx/kick.ogg", "candidates/whistle.ogg")))
    assert p == ["missing source entry: candidates/whistle.ogg"]


def test_orphan_entry(tmp_path):
    p = check_sources.problems(_write(tmp_path, [_src(), _src(file="sfx/gone.ogg")], _snd()))
    assert p == ["orphan source entry (no file): sfx/gone.ogg"]


def test_cue_file_without_entry_and_duration(tmp_path):
    p = check_sources.problems(_write(tmp_path, [], _snd(durationMs={})))
    assert "missing source entry: sfx/kick.ogg (cue kick)" in p
    assert "no durationMs for sfx/kick.ogg: kick" in p
    assert "missing source entry: sfx/kick.ogg" in p


def test_origin_rules(tmp_path):
    p = check_sources.problems(_write(tmp_path, [_src(edits="seed 1888")], _snd()))
    assert p == ["generated file names no script: sfx/kick.ogg"]
    p = check_sources.problems(_write(tmp_path, [_src(licence="CC0-1.0")], _snd()))
    assert p == ["no url: sfx/kick.ogg"]
    assert check_sources.problems(_write(tmp_path, [_src(licence="own-recording")], _snd())) == []


def test_main_exit_code(tmp_path, capsys):
    assert check_sources.main(["x", str(_write(tmp_path, [_src(sha256="00")], _snd()))]) == 1
    assert "sha256 mismatch" in capsys.readouterr().out
