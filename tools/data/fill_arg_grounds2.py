"""GROUNDS-ARG-DATA2: RES-ARG-GROUNDS-A2 (Primera B grounds, dated crowds) on the 1965 Argentine grounds.

    python tools/data/fill_arg_grounds2.py [--dry-run]     (also run by fill_arg65_people.py, after fill_arg_grounds1)

Staging only; no club is created. (1) Dated crowds of the five big grounds (Monumental, Doble Visera, Cilindro, Hirschi,
Bombonera) go to `proposed/ground_history_GROUNDS-ARG-DATA2.json` as recordGate rows ("match attendance, not a stated record";
neutral venues count for the ground they were played at) and the pack ground is floored at the largest one dated up to 1972
(D67), unless the row is an estimate or in conflict (Racing 120,000 v Celtic is an estimate; Estudiantes carries a
55,000 / 28,000 conflict: nothing floors). A ground whose capacity is already higher keeps it. (2) Primera B grounds of clubs
the pack holds: opening year, a dated period name, dated lights and works, capacity anchors as `capacityHistory` (the anchor in
force at 1965 is the capacity). Undated names, capacities and conflicts stay notes. Re-applied on every run (the spec is the
single source of truth: fields are restored from `proposed/ground_originals_GROUNDS-ARG-DATA2.json`, then set again; a second
run changes nothing). Grounds of clubs not in the pack stay in the research file."""
from __future__ import annotations

import argparse
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_arg65_people as fap  # noqa: E402
import gen_fill  # noqa: E402
import fill_arg_grounds1 as fg1  # noqa: E402
import staging as st  # noqa: E402

TAG = "GROUNDS-ARG-DATA2:"
RESEARCH = "grounds_arg_afa_1965_72_RES-ARG-GROUNDS-A2.json"
HISTORY = "ground_history_GROUNDS-ARG-DATA2.json"
ORIGINALS = "ground_originals_GROUNDS-ARG-DATA2.json"
CLOSE = "(RES-ARG-GROUNDS-A2)."
FLOOR_END = 1972
M, L = "medium", "low"
CAP_YEAR = 1965  # the capacity is the anchor in force at the pack's start year

# the five crowd grounds: floor candidates (the pack ground id is the research id)
CROWD_GROUNDS = ["river-plate-buenos-aires-ground", "club-atletico-independiente-ground", "racing-club-avellaneda-ground",
                 "estudiantes-la-plata-ground", "boca-juniors-ground"]
# a crowd that is not a floor: (ground, date) -> why
ESTIMATE = {("racing-club-avellaneda-ground", "1967-11-01"): "estimate (en Racing page: 'about 120,000'), not a floor",
            ("boca-juniors-ground", "1968-09-25"): "conflict: 65,134 (es Intercontinental 1968) v 35,000 (es Estadio Alberto J. Armando), not a floor",
            ("boca-juniors-ground", "1970-08-25"): "conflict: 50,500 (es Intercontinental 1970) v 60,000 (es Estadio Alberto J. Armando), not a floor"}
CONFLICT_GROUNDS = {"estudiantes-la-plata-ground": "55,000 (21 May 1969) against 'up to 28,000, mostly standing' (en Hirschi): conflict kept, nothing floors"}
CROWD_NOTE = {
    "boca-juniors-ground": "The 65,134 (25 Sep 1968) and 50,500 (25 Aug 1970) crowds are in conflict with the stadium page (35,000 and 60,000): not floors. The 45,000 (22 Oct 1969) is below the capacity, which is 60,000 (RB3-CAP65: two reads agree on the 1953 third tier); the undated infobox 'record 57,395' stays unused.",
    "river-plate-buenos-aires-ground": "Floor is the dated 99,739 (18 May 1966, v Peñarol); the 1965 semi-final crowds at the Monumental were neutral-venue matches.",
    "club-atletico-independiente-ground": "Largest dated crowd 80,000 (12 Aug 1964), already the H03ARG floor; the capacity is higher and stays.",
    "racing-club-avellaneda-ground": "120,000 v Celtic (1 Nov 1967) is an estimate, not a floor; the 99,148 floor of GROUNDS-ARG-DATA1 stands.",
    "estudiantes-la-plata-ground": "Dated crowds up to 45,000 (24 Apr 1968) are staged, but the ground carries the 55,000 / 28,000 conflict: nothing is floored; the 1965 capacity is the low 28,000 of RB3-CAP65.",
}

# pack gid -> spec (key: research row id). Fields: name, opened (year), desc, lights, works [(date, kind, name, conf)],
# caps [(from, capacity, conf, why)], note.
SPECS = {
    "boca-juniors-ground": dict(key="boca-juniors-ground", sources=[
            "https://www.tiempodesanjuan.com/deportes/2020/5/25/la-bombonera-cumple-80-anos-el-curioso-origen-de-su-apodo-los-grandes-hitos-records-286322.html",
            "https://buenosaires.gob.ar/gcaba_historico/estadio-del-club-atletico-boca-juniors"],
        caps=[(1953, 60000, M, "60,000 after the 1953 third tier, unchanged to 1996 (two reads agree on 1953; 1965-67 inferred; RB3-CAP65). The 1996 boxes (57,000 today) are not 1965 data")],
        note=CROWD_NOTE["boca-juniors-ground"]),
    "estudiantes-la-plata-ground": dict(key="estudiantes-la-plata-ground", sources=[
            "https://www.diariodecuyo.com.ar/noticias/un-gigante-sin-casa-propia-880894.html",
            "https://es.wikipedia.org/wiki/Estadio_Jorge_Luis_Hirschi"],
        caps=[(1965, 28000, L, "old wooden-stand 1 y 57 held about 28,000 (two reads, both undated; es wp later 23,200 after a fence/seating cut, undated; RB3-CAP65). Hosted Estudiantes 2-2 Boca on 2 May 1965 (gate $2,779,660: the ECON-ANCHOR65 anchor)")],
        note=CROWD_NOTE["estudiantes-la-plata-ground"]),
    "argentinos-juniors-ground": dict(key="argentinos-juniors-ground", name="Estadio Asociación Atlética Argentinos Juniors", opened=1940,
        desc="Villa General Mitre (La Paternal).",
        note="Named 'Estadio AA Argentinos Juniors' 1940-1983 (es infobox, read twice); opened 27 Apr 1940 v Barracas Central 2-1 (ground rented in 1939, construction began). No capacity, lights or record printed for the 1960s-70s; the generated capacity stays. The 10,000 of 1925-37 belongs to the earlier ground."),
    "club-deportivo-moron-ground": dict(key="deportivo-moron-ground", name="Estadio Francisco Urbano", opened=1956,
        desc="Almirante Brown y La Roche, Morón.",
        lights=("1968-12-30", M, "artificial-lighting towers inaugurated 30 Dec 1968 (es Estadio Francisco Urbano, read twice)"),
        works=[("1964-05-16", "stand", "popular cement stand behind the goal facing the railway", M),
               ("1967", "pool", "first Olympic pool in the west", L),
               ("1969-05-21", "stand", "cement stand on Almirante Brown street completed", M)],
        caps=[(1956, 1500, L, "first wooden stand, 1,500 (1956-57; es, one read)"),
              (1958, 5000, L, "second stand section raises it to 5,000 (es, one read)"),
              (1961, 10000, M, "cement stands for 10,000, opened 9 Jul 1961 v Atlanta (es, two reads); in force at 1965")],
        note="Used 1956-2013. Infobox '19,000' has no year: unused. The capacity is the 1961 stand figure, a stands anchor not a whole-ground count."),
    "club-atletico-los-andes-ground": dict(key="los-andes-ground", opened=1940, desc="Avenida Santa Fe 159, Lomas de Zamora.",
        note="Estadio Eduardo Gallardón, opened 28 Sep 1940 (es club page, one read); its name in the 1960s-70s is not printed, the generated name stays. Infobox 35,000 undated: unused."),
    "all-boys-ground": dict(key="all-boys-ground", name="Estadio All Boys", opened=1963,
        note="'Estadio All Boys 1963-1982' (es infobox, one read), opened 28 Sep 1963 v Deportivo Riestra; renamed Islas Malvinas after 1982. Lights printed only for 2008: the date stays the placeholder. Infobox 21,000 undated: unused."),
    "arsenal-de-sarandi-ground": dict(key="arsenal-sarandi-ground", name="Estadio del Arsenal Fútbol Club", opened=1964,
        note="First stadium built from 11 Oct 1962 and inaugurated 22 Aug 1964 (es Grondona page, one read); the former-name range '1954-2004' conflicts with the 1964 opening, both printed. 5,900 undated: unused."),
    "club-atletico-temperley-ground": dict(key="temperley-ground", opened=1924,
        note="Estadio Alfredo Beranger, opened 13 Apr 1924 (es, one read); name in the 1960s-70s not printed, generated name stays. Lights: only 2005 printed (after the pack), the date stays the placeholder. 26,500 against 18,000 are both after the window: unused."),
    "talleres-remedios-de-escalada-ground": dict(key="talleres-remedios-de-escalada-ground", opened=1926,
        note="Estadio Pablo Comelli (name date not printed: generated name stays); opened 1926 (infobox, year only). 18,000 undated: unused. Lights exist, no date printed."),
    "sportivo-dock-sud-ground": dict(key="sportivo-dock-sud-ground", opened=1926,
        note="Estadio de los Inmigrantes, opened 12 Dec 1926 (es, one read). Capacity 6,500 (lead/infobox) against 9,500 (stadium section), both undated: conflict, unused."),
    "club-el-porvenir-ground": dict(key="el-porvenir-ground", opened=1942, desc="Ghersinich ground, used until 1968.",
        works=[("1943", "enlargement", "enlarged to host 10,000 spectators", L),
               ("1971-04-24", "new-stadium", "current stadium inaugurated (first match v Defensores de Almagro 1-1)", L)],
        caps=[(1943, 10000, L, "enlarged in 1943 to host 10,000 (en Club El Porvenir, one read; es page 404); the ground was used until 1968, so in force at 1965")],
        note="Estadio Gildo Francisco Ghersinich, opened 4 Apr 1942. Infobox 14,000 undated: unused. Which ground the club used in 1969-70 is not printed."),
    "excursionistas-buenos-aires-ground": dict(key="excursionistas-ground", opened=1912, desc="Pampa y Minones, 'El Coliseo del Bajo Belgrano'.",
        note="Opened 14 Apr 1912 (es, one read); no official name. Capacity 6,218 (infobox) against 'unos 8,000' (text), undated: conflict, unused."),
    "club-atletico-defensores-de-belgrano-ground": dict(key="defensores-de-belgrano-ground", opened=1910, desc="'El nido del Dragón', Villa Ortúzar.",
        note="Estadio Juan Pasquale, opened 25 May 1910 (es, one read); the name's date is not printed, generated name stays. Capacity 10,000 (infobox) against 9,000 (text), undated: conflict, unused."),
    "deportivo-espanol-buenos-aires-ground": dict(key="deportivo-espanol-ground",
        note="No ground of 1965-72 is printed (es club page, first 100,000 chars): the generated ground stays. Estadio España (Parque Avellaneda) opened 11 Feb 1981, after the pack."),
    "club-atletico-san-telmo-ground": dict(key="san-telmo-ground", opened=1929,
        works=[("1957", "stand", "wooden end stands built 1957-58", L), ("1963", "stand", "old main platea (Alberto Iaccarino) with press booths inaugurated", L)],
        caps=[(1957, 15000, L, "wooden end stands for 15,000 (es, one read; paraphrased from the extraction, so a stands anchor that may understate the ground)")],
        note="Estadio Dr. Osvaldo Baletto; opening 16 Nov (infobox) against 24 Nov 1929 (text), same year. The name's date is not printed: generated name stays."),
    "club-atletico-sarmiento-junin-ground": dict(key="sarmiento-junin-ground", opened=1951,
        note="Estadio Eva Perón, opened 9 Jul 1951 (es club page; the ground page was 404). That name need not be the 1965 one (the Perón names ended in 1955): the generated name stays. 17,556 'hasta 2016' undated: unused."),
    "villa-dalmine-ground": dict(key="villa-dalmine-ground", opened=1961, desc="'El Coliseo de Mitre y Puccini', Campana.",
        note="Opened 1961 (infobox, year only). 11,000 undated: unused."),
    "central-cordoba-rosario-ground": dict(key="central-cordoba-rosario-ground", opened=1907,
        works=[("1959", "renovation", "remodelación (infobox, no detail)", L), ("1969-11-07", "rename", "named Estadio Gabino Sosa", M)],
        note="Named Gabino Sosa from 7 Nov 1969 (es history section, one read); the 1965 name is not printed, the generated name stays. 17,025 undated: unused."),
    "argentino-de-quilmes-ground": dict(key="argentino-de-quilmes-ground", opened=1906,
        works=[("1927-04-10", "stand", "main platea in cement with a zinc roof inaugurated", M)],
        note="Dr. Isidoro Iriarte is a 2025 name: unused. Opened 1906 (text). 5,000 undated: unused."),
    "comunicaciones-buenos-aires-1965-ground": dict(key="comunicaciones-ground", opened=1962,
        note="Estadio Alfredo Ramos, opened 29 Sep 1962 (es, one read); the name's date is not printed, generated name stays. 3,500 undated: unused."),
    "deportivo-italiano-buenos-aires-ground": dict(key="deportivo-italiano-ground",
        note="No own stadium for 1965-72 is printed; the research page is matched by the 1978 name only (club = Sportivo Italiano). The República de Italia (2005) is after the pack: nothing applied."),
}


def _crowds(rows: dict, gid: str) -> list:
    return list((rows.get(gid) or {}).get("crowds_1965_72") or [])


def _history_rows(rows: dict) -> list:
    out = []
    for gid in CROWD_GROUNDS:
        entries = []
        for c in sorted(_crowds(rows, gid), key=lambda c: c["date"]):
            e = {"crowd": c["crowd"], "date": c["date"], "match": c["match"], "quote": c["quote"], "notes": "match attendance, not a stated record"}
            if (gid, c["date"]) in ESTIMATE:
                e["estimate"] = True
                e["conflict"] = True  # gen_fill.record_attendance ignores a flagged entry: an estimate is never a floor
                e["notes"] = ESTIMATE[(gid, c["date"])]
            elif gid in CONFLICT_GROUNDS:
                e["conflict"] = True
            entries.append(e)
        row = {"ground": gid, "season": "1965", "capacity": None, "recordGate": entries,
               "sources": sorted({c["source"] for c in _crowds(rows, gid)}), "confidence": M,
               "notes": f"GROUNDS-ARG-DATA2 (RES-ARG-GROUNDS-A2, each crowd read twice): match attendance at this ground, a lower bound, not a stated record "
                        f"and not a capacity. {CROWD_NOTE[gid]}"}
        if gid in CONFLICT_GROUNDS:
            row["conflict"] = True
            row["notes"] += " " + CONFLICT_GROUNDS[gid] + "."
        out.append(row)
    return out


def floor_candidate(entries: list):
    """The largest dated crowd up to FLOOR_END that is neither an estimate nor in conflict: (crowd, date) or None."""
    best = None
    for e in entries:
        if e.get("estimate") or e.get("conflict"):
            continue
        y = int(str(e["date"])[:4])
        if y <= FLOOR_END and (best is None or e["crowd"] > best[0]):
            best = (e["crowd"], e["date"])
    return best


def apply(staging: Path = fap.STAGING, write: bool = True, pack_grounds: dict | None = None) -> dict:
    """Returns {done, floors: [(gid, old, new)], unfloored: [(gid, why)], skipped}."""
    proposed = staging / "proposed"
    rows = {r["ground"]: r for r in fap._read(proposed / RESEARCH)["rows"]}
    grounds = fap._read(staging / "grounds.json")
    by_id = {g["id"]: g for g in grounds}
    setup_path = proposed / fap.SETUP
    setup = fap._read(setup_path)
    if pack_grounds is None:
        pack_grounds = {r["id"]: r for r in fap._read(fap.GAME_DATA / "season-1965" / "grounds.json") or []}
    hist_rows = _history_rows(rows)
    led = fg1.Originals(proposed / ORIGINALS)
    led.drop_orphans(set(SPECS) | set(CROWD_GROUNDS), by_id, setup, TAG, CLOSE)
    res = {"done": [], "floors": [], "unfloored": [], "skipped": []}

    def staged(gid):
        g = by_id.get(gid)
        if g is None:
            p = pack_grounds[gid]
            g = {"id": gid, "name": p["name"], "sources": list(p.get("sources") or []), "notes": p.get("notes", "")}
            grounds.append(g)
            by_id[gid] = g
        return g

    # (1) crowds and floors
    for hr in hist_rows:
        gid = hr["ground"]
        if gid not in pack_grounds:
            res["skipped"].append(gid)
            continue
        g = staged(gid)
        led.restore(gid, g, setup)
        note = f" {TAG} {CROWD_NOTE[gid]}"
        cand = floor_candidate(hr["recordGate"])
        cur = g["capacity"] if isinstance(g.get("capacity"), int) else pack_grounds[gid].get("capacity")
        if cand and isinstance(cur, int):
            rec, day = cand
            if cur < rec:
                cap, _ = gen_fill.capacity_for(gid, fap.SEASON, rec)
                led.touch(gid, g, "capacity")
                led.touch_setup(gid, setup)
                g["capacity"] = cap
                for s in setup:
                    if s.get("ground") == gid:
                        s["capacity"] = cap
                note += f" D67 floor: capacity floored from {cur} to {cap} (staged match attendance {rec} on {day}, not a stated record)."
                res["floors"].append((gid, cur, cap))
            else:
                res["unfloored"].append((gid, f"capacity {cur} already above the largest dated crowd {rec}"))
        else:
            res["unfloored"].append((gid, "no floor: " + (CONFLICT_GROUNDS.get(gid) or "no unflagged crowd")))
        g["notes"] = fg1.put_note(g.get("notes", ""), TAG, CLOSE, note + f" Source: {RESEARCH} {CLOSE}")
        led.touch(gid, g, "sources")
        for s in sorted({c["source"] for c in _crowds(rows, gid)}):
            if s not in g["sources"]:
                g["sources"].append(s)
        res["done"].append(gid)

    # (2) Primera B grounds of clubs in the pack
    for gid, spec in SPECS.items():
        if gid not in pack_grounds:
            res["skipped"].append(gid)
            continue
        g = staged(gid)
        led.restore(gid, g, setup)
        row = rows[spec["key"]]
        srcs = list(row.get("sources") or [])
        led.touch(gid, g, "sources")
        srcs += [u for u in spec.get("sources", []) if u not in srcs]
        for s in srcs:
            if s not in g["sources"]:
                g["sources"].append(s)
        if spec.get("name"):
            led.touch(gid, g, "name")
            g["name"] = spec["name"]
        if spec.get("opened") and g.get("opened") != spec["opened"]:
            led.touch(gid, g, "opened")
            g["opened"] = spec["opened"]
        if spec.get("desc") and not g.get("description"):
            led.touch(gid, g, "description")
            g["description"] = spec["desc"]
        if spec.get("lights") and (g.get("floodlights") or {}).get("confidence") in (None, "placeholder"):
            d, conf, why = spec["lights"]
            led.touch(gid, g, "floodlights")
            g["floodlights"] = {"date": d, "confidence": conf, "sources": srcs, "notes": why}
        if spec.get("works"):
            led.touch(gid, g, "works")
            have = {(w["date"], w.get("name")) for w in g.get("works", [])}
            works = list(g.get("works", []))
            for d, kind, name, conf in spec["works"]:
                if (d, name) not in have:
                    works.append({"date": d, "kind": kind, "name": name, "confidence": conf, "sources": srcs})
            g["works"] = sorted(works, key=lambda w: w["date"])
        note = f" {TAG} {spec.get('note', '').strip()}"
        if spec.get("caps"):
            for f in ("capacityHistory", "capacity"):
                led.touch(gid, g, f)
            led.touch_setup(gid, setup)
            g["capacityHistory"] = [{"from": f, "capacity": c, "confidence": conf, "sources": srcs, "notes": why}
                                    for f, c, conf, why in spec["caps"]]
            force = [c for c in g["capacityHistory"] if c["from"] <= CAP_YEAR][-1]
            old = g["capacity"] if isinstance(g.get("capacity"), int) else pack_grounds[gid].get("capacity")
            g["capacity"] = force["capacity"]
            for s in setup:
                if s.get("ground") == gid:
                    s["capacity"] = force["capacity"]
            note += (f" Capacity {force['capacity']} (anchor of {force['from']}, {force['confidence']}) replaces the generated {old}.")
        g["notes"] = fg1.put_note(g.get("notes", ""), TAG, CLOSE, note + f" Source: {RESEARCH} {CLOSE}")
        res["done"].append(gid)

    if write:
        st.write(staging / "grounds.json", grounds)
        st.write(setup_path, setup)
        led.write("GROUNDS-ARG-DATA2: the value each ground held before fill_arg_grounds2 set a field (None = no such field); "
                  "the module restores these and re-applies its spec on every run, so a spec change or removal propagates.")
        hp = proposed / HISTORY
        st.write(hp, {"_comment": "GROUNDS-ARG-DATA2: dated crowds 1964-72 at the five big Argentine grounds (RES-ARG-GROUNDS-A2, each read twice) as "
                      "ground-history rows (shape of ground_history_RP-H03.json). recordGate rows are match attendance, not a stated record; "
                      "neutral venues count for the ground they were played at. An entry or row flagged `conflict` is ignored by "
                      "gen_fill.record_attendance (Racing 120,000 v Celtic is an estimate; Estudiantes holds a 55,000 / 28,000 conflict). "
                      "fill_arg_grounds2 floors a pack ground at the largest unflagged crowd dated up to 1972.", "rows": hist_rows})
    return res


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--dry-run", action="store_true")
    a = ap.parse_args(argv)
    r = apply(write=not a.dry_run)
    print(f"GROUNDS-ARG-DATA2: {len(r['done'])} grounds, floors {r['floors']}, unfloored {r['unfloored']}, not in the pack: {r['skipped']}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
