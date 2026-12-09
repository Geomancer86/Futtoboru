"""FIX-WESTON guard: every dated anchor in a built pack must be able to fire.
A transfer anchor needs its man in the FROM club's opening squad; a staff anchor needs
its outgoing man to hold that role at the club at the start (or be the previous anchor's
incoming man for the same club and role).
Run: python -m pytest tools/data/test_anchors_fire.py"""
import json
from pathlib import Path

GAMEDATA = Path(__file__).resolve().parents[2] / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"


def load(path):
    return json.loads(path.read_text(encoding="utf-8"))


def opening_squads(pack, seasons):
    out = {}
    for s in seasons:
        f = GAMEDATA / pack / "seasons" / s / "squads.json"
        if f.exists():
            for sq in load(f):
                out[sq["club"]] = sq
    return out


def aliases(pack):
    f = GAMEDATA / pack / "aliases.json"
    return load(f) if f.exists() else {}


def resolve(al, pid):
    seen = set()
    while pid in al and pid not in seen:
        seen.add(pid)
        pid = al[pid]
    return pid


def transfer_failures(pack, seasons):
    f = GAMEDATA / pack / "transfers" / "anchors.json"
    if not f.exists():
        return [], 0
    squads, al = opening_squads(pack, seasons), aliases(pack)
    rows = load(f)
    bad = []
    for r in rows:
        sq = squads.get(r["from"])
        if sq is None:
            bad.append(f"{r['id']}: from club {r['from']} has no opening squad")
        elif resolve(al, r["person"]) not in {resolve(al, p) for p in sq["players"]}:
            bad.append(f"{r['id']}: {r['person']} is not in {r['from']}'s opening squad")
    return bad, len(rows)


# the squad record names the top post "manager"; the 1965 profession is the secretary (manager)
SQUAD_FIELD = {"secretary": "manager", "manager": "manager", "president": "president"}


def staff_failures(pack, seasons):
    f = GAMEDATA / pack / "staff" / "anchors.json"
    if not f.exists():
        return [], 0
    squads, al = opening_squads(pack, seasons), aliases(pack)
    rows = sorted(load(f), key=lambda r: r["date"])
    holder = {}
    bad = []
    for r in rows:
        sq = squads.get(r["club"], {})
        key = (r["club"], r["role"])
        cur = holder.get(key, sq.get(SQUAD_FIELD.get(r["role"], r["role"])))
        if r.get("outgoing") is not None and cur is not None and resolve(al, r["outgoing"]) != resolve(al, cur):
            bad.append(f"{r['id']}: outgoing {r['outgoing']} is not the {r['role']} of {r['club']} ({cur})")
        elif r.get("outgoing") is not None and cur is None:
            bad.append(f"{r['id']}: {r['club']} has no {r['role']} at the start, outgoing {r['outgoing']}")
        holder[key] = r["incoming"]
    return bad, len(rows)


def test_england_scotland_transfer_anchors_fire():
    bad, n = transfer_failures("season-1965-66", ["1965-66"])
    assert n > 0
    assert not bad, "\n".join(bad)


def test_argentina_transfer_anchors_fire():
    bad, _ = transfer_failures("season-1965", ["1965"])
    assert not bad, "\n".join(bad)


def test_argentina_staff_anchors_fire():
    bad, n = staff_failures("season-1965", ["1965"])
    assert n > 0
    assert not bad, "\n".join(bad)


def test_england_scotland_staff_anchors_fire():
    """H06-DATA: Derby's Longson anchor (3 Dec 1965) must find the generated chairman it replaces in the squad row."""
    bad, n = staff_failures("season-1965-66", ["1965-66"])
    assert n > 0
    assert not bad, "\n".join(bad)
