"""Writes the SND-08 entries of audio/sources.json and audio/sounds.json (section 4.3 shapes). Usage:
python tools/audio/build_manifest_sfx.py   (run after bake_sfx.py + bake_whistle.py)

Merges by key: other lanes' entries (crowd, SND-09) are kept; this lane's files and cues are replaced.
Seasons are start years ("until": 1890 = the 1890-91 season is the last one).
"""
import json
import subprocess
from pathlib import Path

from synth_common import sha256_file

ROOT = Path(__file__).resolve().parents[2] / "futtoboru-core/src/main/resources/audio"
FETCHED = "2026-12-07"

FILES = {
    **{f"sfx/{n}.ogg": ("tools/audio/bake_sfx.py", f"seed 1888; {n} built from damped sweeps + band-limited noise, "
                         "normalised -1 dBFS, ffmpeg libvorbis q2 mono 44.1 kHz")
       for n in ["kick_soft", "kick_firm", "kick_hard", "header", "keeper_catch", "keeper_parry", "keeper_punch",
                 "bounce_dry", "bounce_wet", "charge"]},
    **{f"sfx/whistle_{n}.ogg": ("tools/audio/bake_whistle.py", f"seed 1888; pea whistle '{n}': FM tone + pea trill "
                                "+ breath noise, normalised -3 dBFS, ffmpeg libvorbis q3 mono 44.1 kHz")
       for n in ["short", "long", "goal", "full", "touchline"]},
}


PAGE = "https://commons.wikimedia.org/wiki/File:"
RECORDED = {  # file -> (take file name, edits)
    "sfx/woodwork.ogg": ("Hitting_wooden_pole.ogg", "hit at 1.30 s, 0.55 s cut, 40 ms fade"),
    "sfx/woodwork_2.ogg": ("Hitting_wooden_pole.ogg", "hit at 1.90 s, 0.55 s cut, 40 ms fade"),
    "sfx/woodwork_3.ogg": ("Knocking_on_wood_or_door.ogg", "knock at 2.47 s, 0.55 s cut, 40 ms fade"),
    "sfx/net.ogg": ("Hitting_a_wire_cage.ogg", "cage rattle at 0.83 s, 1.0 s cut, band 300-6000 Hz, x0.7"),
}
TAIL = {"sfx/net.ogg": "layered over the seeded synthetic cloth swish (net())",
        "default": "seeded synthetic thud/slap tail layered under it"}


def cue(files, bus, gain, pitch, voices, cooldown, prio, **extra):
    d = {"files": [f"sfx/{f}.ogg" for f in files], "bus": bus, "gain": gain, "pitch": pitch, "maxVoices": voices,
         "cooldownMs": cooldown, "priority": prio, "status": "placeholder"}
    d.update(extra)
    return d


# cue id -> list of entries (era variants carry from/until). Placeholder numbers (D30).
CUES = {
    "kick": [cue(["kick_soft", "kick_firm", "kick_hard"], "effects", 0.9, [0.94, 1.06], 3, 60, 5, layers="by-strength")],
    "pass": [cue(["kick_soft", "kick_firm"], "effects", 0.8, [0.96, 1.08], 3, 60, 5, layers="by-strength")],
    "shot": [cue(["kick_hard"], "effects", 1.0, [0.95, 1.05], 2, 80, 7)],
    "header": [cue(["header"], "effects", 0.85, [0.93, 1.07], 2, 80, 5)],
    "touch": [cue(["kick_soft"], "effects", 0.45, [1.05, 1.2], 2, 90, 3)],
    "keeper_catch": [cue(["keeper_catch"], "effects", 0.9, [0.95, 1.05], 2, 100, 6)],
    "keeper_parry": [cue(["keeper_parry"], "effects", 0.95, [0.95, 1.05], 2, 100, 6)],
    "keeper_punch": [cue(["keeper_punch"], "effects", 1.0, [0.95, 1.05], 2, 100, 6)],
    "bounce": [cue(["bounce_dry"], "effects", 0.7, [0.92, 1.08], 3, 70, 3, wetFiles=["sfx/bounce_wet.ogg"],
                   wetPitchFactor=0.92)],
    "woodwork": [cue(["woodwork", "woodwork_2", "woodwork_3"], "effects", 1.0, [0.96, 1.04], 2, 120, 8)],
    "net": [cue(["net"], "effects", 0.8, [0.97, 1.03], 1, 400, 6, **{"from": 1891})],
    "charge": [cue(["charge"], "effects", 0.9, [0.93, 1.05], 2, 120, 5)],
    "whistle_short": [
        cue(["whistle_touchline"], "whistle", 0.8, [0.98, 1.02], 1, 300, 10, protected=True, pan="touchline",
            **{"until": 1890}),
        cue(["whistle_short"], "whistle", 1.0, [0.98, 1.02], 1, 300, 10, protected=True, **{"from": 1891}),
    ],
    "whistle_goal": [
        cue(["whistle_touchline"], "whistle", 0.9, [0.98, 1.02], 1, 500, 10, protected=True, pan="touchline",
            **{"until": 1890}),
        cue(["whistle_goal"], "whistle", 1.0, [0.99, 1.01], 1, 500, 10, protected=True, **{"from": 1891}),
    ],
    "whistle_half": [
        cue(["whistle_touchline"], "whistle", 1.0, [0.94, 0.96], 1, 500, 10, protected=True, pan="touchline",
            **{"until": 1890}),
        cue(["whistle_long"], "whistle", 1.0, [0.99, 1.01], 1, 500, 10, protected=True, **{"from": 1891}),
    ],
    "whistle_full": [
        cue(["whistle_touchline"], "whistle", 1.0, [0.92, 0.94], 1, 500, 10, protected=True, pan="touchline",
            **{"until": 1890}),
        cue(["whistle_full"], "whistle", 1.0, [0.99, 1.01], 1, 500, 10, protected=True, **{"from": 1891}),
    ],
}


# SND-03 cues with no ball file of their own: borrow from the ball/body set (placeholder, D30).
CUES["fall"] = [cue(["charge"], "effects", 0.7, [0.8, 0.9], 2, 150, 4)]
CUES["block"] = [cue(["kick_firm"], "effects", 0.6, [1.1, 1.25], 2, 60, 4)]


def duration_ms(rel):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0",
                          str(ROOT / rel)], capture_output=True, text=True, check=True).stdout.strip()
    return round(float(out) * 1000)


def load(p, default):
    return json.loads(p.read_text(encoding="utf-8")) if p.exists() else default


def main():
    src_p, snd_p = ROOT / "sources.json", ROOT / "sounds.json"
    sources = [s for s in load(src_p, []) if s["file"] not in FILES and s["file"] not in RECORDED]
    for f, (take, edit) in RECORDED.items():
        sources.append({"file": f, "sha256": sha256_file(ROOT / f), "author": "stephan",
                        "url": PAGE + take, "licence": "PD", "fetched": FETCHED,
                        "edits": f"{edit}; {TAIL.get(f, TAIL['default'])}; normalised -1 dBFS, ffmpeg libvorbis q3 mono "
                                 "44.1 kHz; script tools/audio/bake_sfx.py seed 1888"})
    for f, (script, note) in sorted(FILES.items()):
        if f in RECORDED:
            continue
        sources.append({"file": f, "sha256": sha256_file(ROOT / f), "author": "futtoboru contributors",
                        "url": "", "licence": "generated", "fetched": FETCHED, "edits": f"{note}; script {script}"})
    sources.sort(key=lambda s: s["file"])
    sounds = load(snd_p, {})
    for cid, entries in CUES.items():  # merge fields onto SND-03's entry (keeps duck, loop...), never drop a cue
        base = (sounds.get(cid) or [{}])[0]
        merged = []
        for e in entries:
            m = {**base, **e}
            m["durationMs"] = {f: duration_ms(f) for f in m["files"] + m.get("wetFiles", [])}
            merged.append(m)
        sounds[cid] = merged
    src_p.write_text(json.dumps(sources, indent=2) + "\n", encoding="utf-8")
    snd_p.write_text(json.dumps(dict(sorted(sounds.items())), indent=2) + "\n", encoding="utf-8")
    print(len(sources), "sources,", len(sounds), "cues")


if __name__ == "__main__":
    main()
