"""SND-03 (MATCH_SOUND section 4): checks the audio manifests in futtoboru-core/src/main/resources/audio.

    python tools/audio/check_sources.py [audio_dir]

Fails (exit 1, one line per problem) on: a licence outside the allow list, a sha256 that does not match the file, an
audio file under audio/ without a sources.json entry, an orphan entry (its file is gone), a fetched file without a url,
a generated file that names no script, a sounds.json file without a source entry, a one-shot file without durationMs.
AudioManifestTest runs the same rules (plus the cue-id set) in Java.
"""
import hashlib
import json
import sys
from pathlib import Path

AUDIO_DIR = Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/audio"
LICENCES = {"CC0-1.0", "PD", "own-recording", "generated"}
AUDIO_EXT = {".ogg", ".wav", ".mp3", ".flac"}


def sha256_file(path):
    return hashlib.sha256(Path(path).read_bytes()).hexdigest()


def _load(path, default):
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else default


def problems(audio_dir=AUDIO_DIR):
    audio_dir = Path(audio_dir)
    out = []
    sources = _load(audio_dir / "sources.json", None)
    sounds = _load(audio_dir / "sounds.json", None)
    if not isinstance(sources, list):
        return ["sources.json must be an array of entries"]
    if not isinstance(sounds, dict):
        return ["sounds.json must be an object of cue id to entries"]
    by_file = {}
    for s in sources:
        f = s.get("file")
        if not f:
            out.append("source entry without a file")
            continue
        if f in by_file:
            out.append(f"duplicate source entry: {f}")
        by_file[f] = s
        lic = s.get("licence", "")
        if lic not in LICENCES:
            out.append(f"bad licence: {f} '{lic}'")
        elif lic == "generated":
            if not s.get("tool") and "tools/audio/" not in (s.get("edits") or ""):
                out.append(f"generated file names no script: {f}")
        elif lic != "own-recording" and not s.get("url"):
            out.append(f"no url: {f}")
        if not s.get("author"):
            out.append(f"no author: {f}")
        path = audio_dir / f
        if not path.is_file():
            out.append(f"orphan source entry (no file): {f}")
        elif sha256_file(path).lower() != (s.get("sha256") or "").lower():
            out.append(f"sha256 mismatch: {f}")
    for cue, entries in sounds.items():
        if not isinstance(entries, list):
            out.append(f"cue {cue} must be a list of entries")
            continue
        for e in entries:
            durations = e.get("durationMs") or {}
            for f in list(e.get("files", [])) + list(e.get("wetFiles", [])):
                if f not in by_file:
                    out.append(f"missing source entry: {f} (cue {cue})")
                if not e.get("loop") and not (isinstance(durations.get(f), int) and durations[f] > 0):
                    out.append(f"no durationMs for {f}: {cue}")
    for path in sorted(audio_dir.rglob("*")):
        if path.is_file() and path.suffix.lower() in AUDIO_EXT:
            rel = path.relative_to(audio_dir).as_posix()
            if rel not in by_file:
                out.append(f"missing source entry: {rel}")
    return out


def main(argv):
    found = problems(argv[1] if len(argv) > 1 else AUDIO_DIR)
    for p in found:
        print(p)
    print(f"{len(found)} problem(s)")
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
