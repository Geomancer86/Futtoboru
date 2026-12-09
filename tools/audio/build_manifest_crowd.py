"""Writes the SND-09 entries of audio/sources.json and audio/sounds.json (crowd set). Usage:
python tools/audio/build_manifest_crowd.py   (run after bake_crowd.py)

Merges by key like build_manifest_sfx.py: other lanes' entries are kept, fields merge onto SND-03's cue entry
(keeps duck, loop, protected), no cue is added or dropped. Seasons are start years.
"""
import json
import subprocess
from pathlib import Path

from synth_common import sha256_file

ROOT = Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/audio"
FETCHED = "2026-12-07"
PAGE = "https://commons.wikimedia.org/wiki/File:"
SEED = 1888
TAKES = {"Applause_i.ogg": ("thore", "Applause_i.ogg"), "Applause_ii.ogg": ("thore", "Applause_ii.ogg")}
GRAIN = ("granular bed: seeded grains (Hann window, seeded gain and resample pitch) cut from both PD takes, "
         "wrapped around the loop end, FFT band-limited, soft-flattened, stereo (two clouds), ffmpeg libvorbis q2 "
         "44.1 kHz; script tools/audio/bake_crowd.py seed %d")
SHOT = ("one-shot built from seeded grains of both PD takes under an attack/hold/decay envelope, band-limited, "
        "normalised -1 dBFS, ffmpeg libvorbis q3 mono 44.1 kHz; script tools/audio/bake_crowd.py seed %d")
EDITS = {
    **{f"crowd/{n}.ogg": GRAIN % SEED for n in ("bed_murmur", "bed_excite", "bed_jeer")},
    **{f"crowd/{n}.ogg": SHOT % SEED for n in ("roar", "groan", "away_cheer", "ooh", "boo")},
    "crowd/chant_clap.ogg": "wordless rhythmic clapping: 8-beat pattern at 112 BPM, each clap a cloud of 40 jittered "
                            "short grains from both PD takes, circular, band 500-6000 Hz, ffmpeg libvorbis q2 mono; "
                            "script tools/audio/bake_crowd.py seed %d" % SEED,
    "crowd/chant_swell.ogg": "wordless low terrace swell: slow grains pitched down 0.45-0.65 from both PD takes, "
                             "band 90-700 Hz, circular loop; script tools/audio/bake_crowd.py seed %d" % SEED,
    "crowd/applause_full.ogg": "recorded: Applause_i.ogg cut 0.5 s + 6.0 s, 0.25 s fade in, 2.0 s fade out, "
                               "normalised -1 dBFS, ffmpeg libvorbis q3 mono; script tools/audio/bake_crowd.py",
    "crowd/applause_polite.ogg": "recorded: Applause_ii.ogg cut 0.3 s + 4.5 s, 0.2 s fade in, 1.5 s fade out, "
                                 "normalised -1 dBFS, ffmpeg libvorbis q3 mono; script tools/audio/bake_crowd.py",
}


def cue(files, gain, pitch, **extra):
    d = {"files": [f"crowd/{f}.ogg" for f in files], "gain": gain, "pitch": pitch}
    d.update(extra)
    return d


# placeholder numbers (D30). 1888 rows: polite applause, cheers, groans, no chant; 1965 rows add chant + full applause.
CUES = {
    "bed_murmur": [cue(["bed_murmur"], 0.8, [1.0, 1.0])],
    "bed_excite": [cue(["bed_excite"], 0.9, [1.0, 1.0])],
    "bed_jeer": [cue(["bed_jeer"], 0.8, [1.0, 1.0])],
    "roar": [cue(["roar"], 1.0, [0.95, 1.05])],
    "groan": [cue(["groan"], 0.9, [0.93, 1.07])],
    "away_cheer": [cue(["away_cheer"], 0.6, [0.95, 1.08])],
    "ooh": [cue(["ooh"], 0.8, [0.93, 1.07])],
    "boo": [cue(["boo"], 0.8, [0.93, 1.05])],
    "applause": [cue(["applause_polite"], 0.7, [0.97, 1.03], **{"until": 1964}),
                 cue(["applause_full"], 0.9, [0.97, 1.03], **{"from": 1965})],
    "chant": [cue(["chant_clap", "chant_swell"], 0.7, [1.0, 1.0], **{"from": 1965})],
}


def duration_ms(rel):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0",
                          str(ROOT / rel)], capture_output=True, text=True, check=True).stdout.strip()
    return round(float(out) * 1000)


def load(p, default):
    return json.loads(p.read_text(encoding="utf-8")) if p.exists() else default


def main():
    src_p, snd_p = ROOT / "sources.json", ROOT / "sounds.json"
    sources = [s for s in load(src_p, []) if not s["file"].startswith("crowd/")]
    for f, note in sorted(EDITS.items()):
        recorded = "recorded:" in note
        sources.append({
            "file": f, "sha256": sha256_file(ROOT / f), "author": "futtoboru contributors (grains: thore)",
            "url": PAGE + "Applause_i.ogg" if "applause_full" in f else PAGE + "Applause_ii.ogg" if "polite" in f
            else PAGE + "Applause_i.ogg ; " + PAGE + "Applause_ii.ogg",
            "licence": "PD", "fetched": FETCHED,
            "edits": note + "; takes are PD-author (PDSounds.org item on Commons), file pages state Public domain"})
    sources.sort(key=lambda s: s["file"])
    sounds = load(snd_p, {})
    for cid, entries in CUES.items():
        base = (sounds.get(cid) or [{}])[0]
        merged = []
        for e in entries:
            m = {**base, **e}
            m["durationMs"] = {f: duration_ms(f) for f in m["files"]}
            merged.append(m)
        sounds[cid] = merged
    src_p.write_text(json.dumps(sources, indent=2) + "\n", encoding="utf-8")
    snd_p.write_text(json.dumps(dict(sorted(sounds.items())), indent=2) + "\n", encoding="utf-8")
    print(len(sources), "sources,", len(sounds), "cues")


if __name__ == "__main__":
    main()
