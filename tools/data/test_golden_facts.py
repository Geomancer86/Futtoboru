"""H-16a (Council FUT-05): golden facts, checks a fan of 1965-66 football would spot at once, about the game's data
(never match results, D17). Facts live in golden_facts_1965.json; those that fail today are listed in
golden_facts_gaps.txt with the reason. A ratchet: a gap that now passes must be removed from the file, a new failure
must be listed, and the file may only shrink. This lane only reports: it never fixes data by name + year.
Run: python -m pytest tools/data/test_golden_facts.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT
FACTS = HERE / "golden_facts_1965.json"
GAPS = HERE / "golden_facts_gaps.txt"
START = 1965
SQUAD_FILES = ["season-1965-66/seasons/1965-66/squads.json",
               "season-1965/seasons/1965/squads.json"]  # H-16b: Argentina 1965


def _read(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


class Data:
    """Core + every pack of index.txt, merged by id in load order (as the game does)."""

    def __init__(self):
        packs = [l.strip() for l in (ROOT / "index.txt").read_text(encoding="utf-8").splitlines()
                 if l.strip() and not l.startswith("#")]
        self.grounds, self.people, self.clubs = {}, {}, {}
        for p in packs:
            for name, into in (("grounds.json", self.grounds), ("people.json", self.people), ("clubs.json", self.clubs)):
                f = ROOT / p / name
                if f.is_file():
                    for rec in _read(f):
                        into.setdefault(rec["id"], rec)
        self.anchors = []
        for p in packs:
            f = ROOT / p / "staff" / "anchors.json"
            if f.is_file():
                self.anchors += _read(f)
        self.squads = {}
        for f in SQUAD_FILES:
            for sq in _read(ROOT / f):
                self.squads[sq["club"]] = sq
        self.editions = {}
        for f in (ROOT / "season-1965-66" / "seasons" / "1965-66" / "season.json",
                  ROOT / "season-1965" / "seasons" / "1965" / "season.json"):
            for e in _read(f)["editions"]:
                self.editions[e["id"]] = e

    def capacity(self, ground_id: str):
        g = self.grounds.get(ground_id)
        if g is None:
            return None
        cap = g.get("capacity")
        best = -1
        for h in g.get("capacityHistory", []):
            if h["from"] <= START and h["from"] > best:
                best, cap = h["from"], h["capacity"]
        return cap


def _club_ids(c: dict):
    for v in c.values():
        yield from (v if isinstance(v, list) else [v])


def check_reference(d: Data, f: dict):
    """H16-DATA: outcomes after the start date. Shape, club ids and edition participation only, never a result (D17)."""
    if f.get("verified") != "verified":
        return f"not verified ({f.get('verified')}): needs another read"
    if not f.get("quote") or not f.get("ref_kind") or not f.get("value"):
        return "reference fact lacks quote, ref_kind or value"
    ids = [i for i in _club_ids(f.get("clubs", {})) if isinstance(i, str)]
    missing = [i for i in ids if i not in d.clubs]
    if missing:
        return f"club ids not in the pack: {missing}"
    ed = d.editions.get(f.get("competition"))
    if ed and f["ref_kind"] in ("edition_champion", "edition_runner_up", "relegated", "promoted", "top_scorer"):
        out = [i for i in ids if i not in ed["participants"]]
        if out:
            return f"{out} not in {f['competition']}"
    return None


def check(d: Data, f: dict):
    """None when the fact holds, else the reason it does not."""
    k = f["kind"]
    if k == "reference":
        return check_reference(d, f)
    sq = d.squads.get(f.get("club"))
    if k == "club_in_edition":
        ed = d.editions.get(f["edition"])
        if ed is None:
            return f"edition {f['edition']} not found"
        return None if f["club"] in ed["participants"] else f"{f['club']} is not in {f['edition']}"
    if k == "person_not_manager":
        who = [c for c, s in d.squads.items() if s.get("manager") == f["person"]]
        return None if not who else f"{f['person']} is listed as manager of {who}"
    if sq is None:
        return f"no 1965-66 squad for club {f.get('club')}"
    if k in ("ground_name", "ground_capacity"):
        gid = sq.get("ground")
        if k == "ground_name":
            if gid != f["ground"]:
                return f"{f['club']} plays at `{gid}`, expected `{f['ground']}`"
            name = d.grounds.get(gid, {}).get("name", "")
            return None if f["name_contains"] in name else f"ground name `{name}` lacks `{f['name_contains']}`"
        cap = d.capacity(gid)
        if cap is None:
            return f"ground `{gid}` has no capacity"
        return None if f["min"] <= cap <= f["max"] else f"capacity {cap} of `{gid}` is outside {f['min']}-{f['max']}"
    if k == "person_club":
        return None if f["person"] in sq["players"] else f"{f['person']} is not in the {f['club']} squad"
    if k == "person_position":
        if f["person"] not in sq["players"]:
            return f"{f['person']} is not in the {f['club']} squad"
        pos = sq.get("positions", {}).get(f["person"])
        if not pos:
            return f"{f['person']} has no position in the {f['club']} squad"
        return None if pos["position"] in f["any_of"] else (
            f"position `{pos['position']}` ({pos.get('source', '?')[:40]}), expected one of {f['any_of']}")
    if k == "club_manager":
        if sq.get("manager") != f["person"]:
            return f"manager is `{sq.get('manager')}`, expected `{f['person']}`"
        nxt = f.get("takes_over")  # ARG65-SQ-LINK: the dated change is read from the pack's staff/anchors.json
        if nxt:
            hit = [a for a in d.anchors if a.get("club") == f["club"] and a.get("outgoing") == f["person"]
                   and a.get("incoming") == nxt["person"] and a.get("date") == nxt["date"]]
            if not hit:
                return f"no staff anchor {f['person']} -> {nxt['person']} on {nxt['date']}"
        return None
    if k == "staff_anchor":  # MGR65-DATA2: a dated manager change in staff/anchors.json whose incoming man has this name
        for a in d.anchors:
            if a.get("club") == f["club"] and a.get("date") == f["date"]:
                p = d.people.get(a.get("incoming"), {})
                if p.get("lastName") == f["last"] and p.get("firstName") == f["first"]:
                    return None
                return f"the {f['date']} anchor brings in {p.get('firstName')} {p.get('lastName')}"
        return f"no staff anchor of {f['club']} on {f['date']}"
    return f"unknown fact kind {k}"


def read_gaps() -> dict:
    out = {}
    if GAPS.is_file():
        for line in GAPS.read_text(encoding="utf-8").splitlines():
            if line.strip() and not line.startswith("#"):
                fid, _, reason = line.partition("|")
                out[fid.strip()] = reason.strip()
    return out


def test_facts_are_well_formed():
    facts = _read(FACTS)["facts"]
    ids = [f["id"] for f in facts]
    assert len(ids) == len(set(ids))
    for f in facts:
        assert f["source"].startswith("https://"), f["id"]
        assert f["what"] and f["kind"], f["id"]


def test_golden_facts_ratchet():
    d = Data()
    facts = _read(FACTS)["facts"]
    gaps = read_gaps()
    failing = {f["id"]: check(d, f) for f in facts}
    failing = {i: r for i, r in failing.items() if r}
    unknown = sorted(set(gaps) - {f["id"] for f in facts})
    assert not unknown, f"gaps file names unknown facts: {unknown}"
    fixed = sorted(set(gaps) - set(failing))
    assert not fixed, f"these gaps now pass: remove them from golden_facts_gaps.txt: {fixed}"
    new = {i: r for i, r in failing.items() if i not in gaps}
    assert not new, f"new golden-fact failures (list them in golden_facts_gaps.txt or fix the data): {new}"
