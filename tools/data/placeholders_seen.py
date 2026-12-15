#!/usr/bin/env python3
"""PH65-LIST: which placeholder numbers does a 1965-66 English Div 1 career meet in its first month?

Static mapping, no game code: every unsourced record (confidence placeholder / estimate / low) of gamedata is read
here, kept only if it is in force on the start date, and tagged with how visible it is to the player:

  A  shown on screen (a number the secretary reads)
  B  drives a number that is shown (a rule, a rate, a weight)
  C  hidden (engine, flavour, news-only)

Writes docs/data/PLACEHOLDERS_1965_SEEN.md.  Usage: python tools/data/placeholders_seen.py [--check]
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GD = ROOT / "futtoboru-core/src/main/resources/gamedata"
PACK = GD / "season-1965-66"
OUT = ROOT / "docs/data/PLACEHOLDERS_1965_SEEN.md"
REGISTER = ROOT / "docs/data/PLACEHOLDERS.md"
UNSOURCED = {"placeholder", "estimate", "low"}
START = (1965, 8, 15)  # first month of the career: mid August to mid September 1965
TIERS = {"A": "A shown on screen", "B": "B drives a shown number", "C": "C hidden"}


def load(path):
    return json.loads(Path(path).read_text(encoding="utf-8"))


def ymd(v):
    """'1965-08-01' / '1965' / '1965-66' / 1965 -> (y, m, d) or None."""
    if v is None:
        return None
    m = re.match(r"(\d{4})(?:-(\d{2})(?:-(\d{2}))?)?", str(v))
    if not m:
        return None
    y, mo, d = int(m.group(1)), m.group(2), m.group(3)
    if mo is not None and len(str(v)) == 7 and int(mo) < 100 and int(mo) > 12:
        mo = None  # season '1965-66'
    return (y, int(mo) if mo else 1, int(d) if d else 1)


def in_force(rec, start_keys=("from", "date", "effective"), end_keys=("to", "until")):
    """True when the record covers START (open ends allowed)."""
    a = next((ymd(rec.get(k)) for k in start_keys if rec.get(k) is not None), None)
    b = next((ymd(rec.get(k)) for k in end_keys if rec.get(k) is not None), None)
    if a and a > START:
        return False
    if b and b < START:
        return False
    return True


def latest_before(rows, key=lambda r: r.get("country", "")):
    """For dated series: the last record per key on or before START."""
    best = {}
    for r in rows:
        d = ymd(r.get("date"))
        if d and d <= START and (key(r) not in best or d > ymd(best[key(r)]["date"])):
            best[key(r)] = r
    return list(best.values())


def unsourced(rec):
    return rec.get("confidence") in UNSOURCED


def sourced_fields(rec):
    """ECO65-ANCHOR: the fields a mixed record names as sourced in its notes ('<season>: sourced fields a, b; the rest ...')."""
    m = re.search(r"sourced fields ([^;.]+)[;.]", rec.get("notes") or "")
    return {x.strip() for x in m.group(1).split(",")} if m else set()


def fmt(v):
    s = json.dumps(v, ensure_ascii=False)
    return s if len(s) <= 60 else s[:57] + "..."


def count_unsourced(o):
    """Unsourced records nested anywhere in a JSON value."""
    if isinstance(o, dict):
        return (1 if unsourced(o) else 0) + sum(count_unsourced(v) for v in o.values())
    if isinstance(o, list):
        return sum(count_unsourced(v) for v in o)
    return 0


def row(tier, area, file, field, value, note, count=1):
    return {"tier": tier, "area": area, "file": file, "field": field, "value": value, "note": note, "count": count}


def rules_rows(rows, file, picks, area, default_tier):
    """id/value rule files: `picks` = [(regex, tier, label, note)], first match wins; one row per group."""
    out, used = [], set()
    for rx, tier, label, note in picks:
        hit = [r for r in rows if unsourced(r) and re.match(rx, r["id"]) and r["id"] not in used]
        if hit:
            used.update(r["id"] for r in hit)
            vals = ", ".join("%s=%s" % (r["id"], r.get("value")) for r in hit[:4])
            out.append(row(tier, area, file, label, vals + (" ..." if len(hit) > 4 else ""), note, len(hit)))
    rest = [r for r in rows if unsourced(r) and r["id"] not in used]
    if rest:
        out.append(row(default_tier, area, file, "other rules", ", ".join("%s=%s" % (r["id"], r.get("value")) for r in rest[:3]) + " ...",
                       "the remaining rule numbers of the file", len(rest)))
    return out


def build():
    out = []
    core = GD / "core"
    pack_season = load(PACK / "seasons/1965-66/season.json")
    div1 = next(e for e in pack_season["editions"] if e["id"] == "football-league-1965-66")["participants"]
    squads = {s["club"]: s for s in load(PACK / "seasons/1965-66/squads.json")}

    # ---- economy and contracts of the pack (the club standing "league" = a Division 1 club)
    eco = [r for r in load(PACK / "seasons/1965-66/economy.json") if r["standing"] == "league"][0]
    f = "season-1965-66/seasons/1965-66/economy.json"
    notes = {
        "startingBalance": "only for a squad without its own balance; squads.json balances stand",
        "leagueAdmissionPence": "terrace price in pence (48d = 4s); feeds the start-gate estimate and ground rent (StartingTerms, GroundRent)",
        "cupAdmissionPence": "cup-tie terrace price", "friendlyAdmissionPence": "friendly price (shown on the fixture gate)",
        "admissionSteps": "the prices the secretary may move between in the admission motion",
        "subscriptions": "season-ticket and members' money, a line of the ledger",
        "friendlyGuarantee": "guarantee a visiting club asks for a friendly (shown in the offer)",
        "domesticGuaranteeShare": "share of a foreign visitor's guarantee a home-nations visitor takes (ECO65-PH3)",
        "friendlyGateShare": "split of a friendly's gate", "friendlyCrowd": "crowd as a share of capacity at a friendly",
        "friendlyCrowdMax": "cap on a friendly crowd", "overheads": "ground-and-office overhead factor of the ledger",
        "friendlyChance": "chance a club accepts a friendly offer",
        "leagueCrowdScale": "League crowd curve on members' money: scale (CAL-GATE65b)",
        "leagueCrowdPull": "League crowd curve: power on members' money (CAL-GATE65b)",
        "leagueCrowdLevels": "League crowd curve: factor by division level (CAL-GATE65b)"}
    tier_of = {"startingBalance": "C", "friendlyChance": "B", "overheads": "B", "friendlyGateShare": "B",
               "friendlyCrowd": "B", "friendlyCrowdMax": "B", "domesticGuaranteeShare": "B",
               "leagueCrowdScale": "B", "leagueCrowdPull": "B", "leagueCrowdLevels": "B"}
    for k in ("leagueAdmissionPence", "admissionSteps", "subscriptions", "friendlyGuarantee", "friendlyAdmissionPence",
              "cupAdmissionPence", "friendlyChance", "friendlyGateShare", "friendlyCrowd", "friendlyCrowdMax",
              "overheads", "startingBalance", "domesticGuaranteeShare", "leagueCrowdScale", "leagueCrowdPull",
              "leagueCrowdLevels"):
        if k == "subscriptions" and all(squads[c].get("subscriptions") is not None for c in div1 if c in squads):
            continue  # ECO65-PH2: every Div 1 squad has its own members' money; the per-club row below lists it
        if k == "friendlyGuarantee" and all(squads[c].get("foreignGuarantee") is not None for c in div1 if c in squads):
            continue  # ECO65-PH3: every Div 1 squad has its own foreign-visitor guarantee; the per-club row below lists it
        if k not in sourced_fields(eco):
            out.append(row(tier_of.get(k, "A"), "economy", f, k + " (league)", eco[k], notes[k]))
    others = [r for r in load(PACK / "seasons/1965-66/economy.json") if r["standing"] != "league" and unsourced(r)]
    out.append(row("C", "economy", f, "other, amateur standings", "%d rows" % len(others),
                   "same fields for non-League and amateur opponents (friendly guests, cup draws)", len(others)))

    con = [r for r in load(PACK / "seasons/1965-66/contracts.json") if r["standing"] == "league"][0]
    f = "season-1965-66/seasons/1965-66/contracts.json"
    cn = {"seasonWageMin": "lowest weekly wage in shillings on offer for a League man; contract screen and wage bill",
          "seasonWageMax": "highest weekly wage band (shillings); where the committee vote starts",
          "summerWageMin": "close-season pay floor", "summerWageMax": "close-season pay ceiling",
          "summerPayShare": "share of the season wage paid in summer",
          "amateurExpenses": "weekly expenses of an amateur (shillings)",
          "minimumSquad": "squad count the secretary is warned about", "squadSize": "target squad size for the AI clubs and fill",
          "professionalShare": "share of the squad on professional terms"}
    for k in ("seasonWageMin", "seasonWageMax", "summerWageMin", "summerWageMax", "minimumSquad", "squadSize",
              "amateurExpenses", "summerPayShare", "professionalShare"):
        if k in sourced_fields(con):
            continue
        out.append(row("A" if k.startswith(("season", "summer", "minimum")) else "B", "contracts", f, k + " (league)", con[k], cn[k]))

    # ---- squads: balance and wage bill, posts
    bal = [(c, squads[c]) for c in div1 if c in squads and "balance" in squads[c].get("notes", "")
           and "placeholder" in squads[c].get("notes", "")]
    if bal:
        b = [s["balance"] for _, s in bal if s.get("balance") is not None]
        # ECO65-ANCHOR: a club whose note says its wage bill is sourced (Everton's printed accounts) is not a placeholder
        w = [s["wageBill"] for _, s in bal if s.get("wageBill") is not None
             and "wage bill %s gbp is sourced" % s["wageBill"] not in s.get("notes", "")]
        f = "season-1965-66/seasons/1965-66/squads.json"
        out.append(row("A", "economy", f, "balance (per club)", "%d..%d gbp" % (min(b), max(b)) if b else "n/a",
                       "opening bank balance of %d of the 22 Div 1 clubs is a generated placeholder (D30)" % len(bal), len(bal)))
        out.append(row("A", "economy", f, "wageBill (per club)", "%d..%d gbp" % (min(w), max(w)) if w else "n/a",
                       "yearly wage bill (pounds; Div 1 centred on the Everton 1964-65 accounts); StartingTerms.fitToBill scales every man's wage to it, so it sets all contract figures", len(w)))
    # ECO65-PH2: the clubs' own members' money; a club whose note says it is sourced (Everton) is not a placeholder
    subs = [squads[c]["subscriptions"] for c in div1 if c in squads and squads[c].get("subscriptions") is not None
            and "members money %s gbp is sourced" % squads[c]["subscriptions"] not in squads[c].get("notes", "")]
    if subs:
        out.append(row("A", "economy", "season-1965-66/seasons/1965-66/squads.json", "subscriptions (per club)",
                       "%d..%d gbp" % (min(subs), max(subs)),
                       "season-ticket and members' money a year, a line of the ledger (estimates between the Everton 1964-65 and Port Vale 1965-66 anchors)",
                       len(subs)))
    # ECO65-PH3: what a Div 1 club pays a foreign visitor: Exeter City's printed 650 pounds (Division 3) scaled by the division's mean bill
    fg = [squads[c]["foreignGuarantee"] / 20 for c in div1 if c in squads and squads[c].get("foreignGuarantee") is not None]
    if fg:
        out.append(row("A", "economy", "season-1965-66/seasons/1965-66/squads.json", "foreignGuarantee (per club)",
                       "%d..%d gbp" % (min(fg), max(fg)),
                       "guarantee a foreign visiting side takes for a friendly (shown in the offer); Exeter City's printed 650 pounds (Division 3, 1965) scaled by division, an estimate for every Div 1 club",
                       len(fg)))
    gen_posts = sum(1 for c in div1 if c in squads and "generated" in squads[c].get("notes", "").lower() and "post" in squads[c].get("notes", "").lower())
    if gen_posts:
        out.append(row("A", "contracts", "season-1965-66/seasons/1965-66/squads.json", "manager, president (per club)", "%d clubs" % gen_posts,
                       "the two posts of the club named in the notes are generated where no source says so", gen_posts))

    # ---- people: generated fill in the Div 1 squads
    people = {p["id"]: p for p in load(PACK / "people.json")}
    men = {m for c in div1 if c in squads for m in squads[c]["players"]}
    gen = [m for m in men if people.get(m, {}).get("generated")]
    ph = [m for m in men if m in people and unsourced(people[m]) and not people[m].get("generated")]
    out.append(row("A", "people", "season-1965-66/people.json", "generated fill men", "%d of %d Div 1 men" % (len(gen), len(men)),
                   "names, birth years and ratings of the filler men (D65 rule, labelled generated, not in the register count)", len(gen)))
    if ph:
        out.append(row("A", "people", "season-1965-66/people.json", "placeholder rows", "%d Div 1 men" % len(ph),
                       "sourced men whose birth or attributes are placeholders", len(ph)))

    # ---- grounds of the Div 1 clubs
    grounds = {g["id"]: g for g in load(PACK / "grounds.json") + load(core / "grounds.json")}
    gp = []
    for c in div1:
        g = grounds.get(squads.get(c, {}).get("ground"))
        if g:
            for h in g.get("capacityHistory", []):
                if unsourced(h) and in_force({"from": h.get("from")}):
                    gp.append("%s=%s" % (c, h["capacity"]))
    if gp:
        out.append(row("A", "grounds", "season-1965-66/grounds.json + core/grounds.json", "capacityHistory.capacity (per club)",
                       ", ".join(gp[:3]) + " ...", "capacity shown on the ground card; drives crowds and gate takings", len(gp)))
    out.append(row("A", "grounds", "core/finances/rules.json", "default-ground-capacity, default-ground-value", "10000, 5000 (1888 gbp)",
                   "used when a ground has no figure of its own", 2))

    # ---- finances
    adm = [r for r in latest_before(load(core / "finances/admission.json")) if r["country"] == "england" and unsourced(r)]
    for r in adm:
        out.append(row("A", "economy", "core/finances/admission.json", r["id"], "%s gbp (%d shillings)" % (r["price"], round(r["price"] * 20)),
                       "league terrace price GatePrice reads for the gate; differs from economy.json 48d, so two admission figures meet"))
    gs = [r for r in latest_before(load(core / "finances/gate_shares.json")) if unsourced(r) and r.get("country") == "england"]
    for r in gs:
        out.append(row("B", "economy", "core/finances/gate_shares.json", r["id"], "visitors %s, levy %s" % (r.get("visitorsShare"), r.get("levy")),
                       "split of a league gate between home and visitors (MatchScheduler)"))
    ld = [r for r in load(core / "finances/league_distributions.json") if unsourced(r) and in_force({"from": r.get("season")})]
    if ld:
        out.append(row("B", "economy", "core/finances/league_distributions.json", "total, members", "%d rows" % len(ld),
                       "league pool shared out (pools, TV) at the season's end", len(ld)))
    br = [r for r in latest_before(load(core / "finances/bank_rate.json")) if unsourced(r)]
    for r in br:
        if "country" not in r:
            out.append(row("B", "economy", "core/finances/bank_rate.json", r["id"], "%s%%" % r["rate"],
                           "Bank Rate: overdraft and loan interest on the balance sheet"))
    fr = load(core / "finances/rules.json")
    out += rules_rows(fr, "core/finances/rules.json", [
        (r"secretary-wage$", "A", "secretary-wage", "the secretary's own pay, shown on his contract and the ledger"),
        (r"(kit|trainer|groundsman|medical|insurance|training|entertainment|admin|close-season-admin)-", "A",
         "expense bands (kit, trainer, groundsman, medical, insurance, training, entertainment, admin)",
         "min/max shares and wages of the monthly ledger lines (gbp, scaled by the price index)"),
        (r"overdraft-", "A", "overdraft limits", "how far the bank lets the club go below zero; shown in the finance screen"),
        (r"(ground|pitch)-upkeep|capacity-per", "B", "upkeep shares", "ground and pitch upkeep as share of gate; groundsman count by capacity"),
    ], "economy", "B")

    # ---- staff and roles
    lad = load(core / "roles/ladder.json")[0]
    eng = next(c for c in lad["countries"] if c["country"] == "england")
    posts = [p for p in eng["posts"] + eng["rungs"] if unsourced(p) and in_force({"from": p.get("from")})]
    out.append(row("A", "staff", "core/roles/ladder.json", "england posts/rungs: " + ", ".join(p["of"] for p in posts), "%d placeholder start dates" % len(posts),
                   "which staff posts a 1965 club has (trainer, coach, physio, scouts, youth coach, manager) - who is on the staff screen",
                   len(posts)))
    out.append(row("A", "staff", "core/roles/ladder.json", "secretary powers (sign, fee, staff)", "committee holds the vote",
                   "powers of the secretary in a 1965 club; the manager role from its earliest sourced date is still a placeholder"))

    # ---- committee, advice, morale, discipline, fans, stature
    out += rules_rows(load(core / "committee/rules.json"), "core/committee/rules.json", [
        (r"motion-", "A", "motion limits", "admission step/cap, trainer rise, famous-friendly guarantee: the numbers in the motions the secretary tables"),
        (r"press-", "B", "press rules", "how a statement moves relations, supporters and confidence (reply options show these as words)"),
        (r"(confidence|rate|min-gain|new-)", "B", "confidence and rate", "committee confidence threshold and per-point rates (the confidence stars)"),
        (r"derby-", "B", "derby weights", "how a derby result moves the committee"),
    ], "committee", "B")
    out += rules_rows(load(core / "contracts/advice.json"), "core/contracts/advice.json", [
        (r"w-", "A", "advice weights (w-*)", "each weight decides the 'keep / release / renew' words on the contract advice line"),
        (r".*", "A", "advice thresholds", "form, age, share and wage cut-offs of the contract advice words"),
    ], "contracts", "A")
    out += rules_rows(load(core / "morale/rules.json"), "core/morale/rules.json", [
        (r"(why-|level|min|max|drift)", "A", "morale scale and words", "the spirits number and the 'why' lines on a man's card"),
        (r".*", "B", "morale moves", "spirit change per pick, win, loss, fine, wage short: shown as the dressing-room word"),
    ], "morale", "B")
    out += rules_rows(load(core / "discipline/rules.json"), "core/discipline/rules.json", [
        (r"fa-", "B", "FA commission", "FA commission chance, waits and bans after a violent or abusive act"),
        (r".*", "B", "club discipline", "fines, reply days and kinds of a club disciplinary case"),
    ], "discipline", "B")
    fans = [r for r in load(core / "fans.json") if unsourced(r)]
    out.append(row("A", "fans", "core/fans.json", "appearance, goal, derby-goal, ...", ", ".join("%s=%s" % (r["id"], r["value"]) for r in fans[:3]) + " ...",
                   "what each deed adds to a man's crowd standing (shown as fan favourite words)", len(fans)))
    st = [r for r in load(core / "club/stature.json") if unsourced(r) and in_force(r)]
    out.append(row("A", "stature", "core/club/stature.json", "ceiling-points-1960", ", ".join("%s=%s" % (r["id"], r["value"]) for r in st),
                   "league points that map to the top stature stars of a club (the club's rating words)", len(st)))
    inj = [r for r in load(core / "injuries.json") if unsourced(r)]
    out.append(row("A", "health", "core/injuries.json", "chancePerMatch, minDays, maxDays", "%d kinds" % len(inj),
                   "how often a man is hurt and for how long (the injury list)", len(inj)))

    # ---- era events in force or due in the first month
    ev = [r for r in load(core / "era/events.json") if unsourced(r) and r.get("coded")
          and (ymd(r.get("effective")) or (9999, 1, 1)) <= (1966, 12, 31)
          and (ymd(r.get("effective")) or (0, 1, 1)) >= (1950, 1, 1)
          and r.get("authority") not in ("afa", "fifa", "figc", "dimayor", "concacaf")]
    due = [r for r in ev if ymd(r["effective"]) >= (1965, 8, 1) and ymd(r["effective"]) <= (1965, 9, 30)]
    for r in due:
        out.append(row("A", "laws", "core/era/events.json", r["id"], "effective %s" % r["effective"],
                       "falls in the first month: the news item and the rule change (transfer deadline) the secretary meets"))
    held = [r for r in ev if r not in due and ymd(r["effective"]) < (1965, 8, 1)]
    out.append(row("B", "laws", "core/era/events.json", "coded 1950s events, " + ", ".join(r["id"].split("-", 1)[1] for r in held[:3]) + " ...",
                   "%d events" % len(held), "rules already in force at the start (white ball, valve ball, floodlit ties, wage-cap steps) set the starting laws", len(held)))
    nxt = [r for r in ev if ymd(r["effective"]) > (1965, 9, 30)]
    out.append(row("C", "laws", "core/era/events.json", ", ".join(r["id"] for r in nxt), "%d events" % len(nxt),
                   "due after the first month (loans, the 1966 substitute): not met yet", len(nxt)))
    atm = [r for r in load(core / "era/atmosphere.json")["rows"] if unsourced(r) or r.get("status") in UNSOURCED]
    out.append(row("C", "atmosphere", "core/era/atmosphere.json", "share / rarity of crowd flavour", "%d rows" % len(atm),
                   "handkerchiefs, embers, flares, squibs: a line of match-day colour, 1888-dated rows still on in 1965", len(atm)))

    # ---- competitions and the season pack
    ed = [e for e in pack_season["editions"] if e["id"] != "football-league-1965-66"]
    pe = sum(count_unsourced(e) for e in ed)
    out.append(row("B", "competitions", "season-1965-66/seasons/1965-66/season.json", "editions[].format (cup, Charity Shield, League Cup)",
                   "%d placeholder rules" % pe, "rounds, legs and entry of the cups: the fixture list the secretary sees in the first month", pe))
    comp = [(c["id"], x) for c in load(core / "competitions.json") if c.get("country") == "england" for k in ("format", "ties", "stages", "structure")
            for x in c.get(k, []) if isinstance(x, dict) and unsourced(x) and in_force({"from": x.get("from")}) and in_force({"until": x.get("until")})]
    out.append(row("B", "competitions", "core/competitions.json", "format/ties placeholders in force",
                   ", ".join(sorted({cid for cid, _ in comp})), "cup entry and tie rules (replays, extra time) at 1965", len(comp)))
    q = [r for r in load(core / "qualification.json") if unsourced(r) and in_force(r)]
    out.append(row("B", "competitions", "core/qualification.json", "edges of qualifying cups (FA Cup entry)", "%d rows" % len(q),
                   "who enters which cup and in which round", len(q)))

    # ---- engine, tactics, training, travel, health
    out.append(row("B", "match engine", "core/engine/brains.json", "marking, phases, profiles (1965 factors)", "1 file, 13 numbers",
                   "AI brain: marking and phase numbers behind every ECS match the secretary watches or simulates"))
    out.append(row("C", "match engine", "core/engine/ticks.json, core/engine/trees/*.json", "tick rate, think interval, set-piece trees", "10 files",
                   "ECS timing and the set-piece scripts (corner, free kick, penalty, throw-in, kick-off); not displayed", 11))
    out.append(row("B", "tactics", "core/tactics/options.json", "instantCap, understanding, knobs", "1 file",
                   "caps on the team-sheet instruction numbers and how fast a club learns them"))
    for fn, area, tier, note in (("training/tuning.json", "training", "B", "fitness, skill and injury steps behind the weekly plan (training screen shows the words)"),
                                 ("health/tuning.json", "health", "C", "drink, influenza and rumour numbers: news lines, no visible number"),
                                 ("travel/tuning.json", "travel", "B", "rail/road times, costs and friendly travel: the away-trip cost line")):
        rs = [r for r in load(core / fn) if unsourced(r) and in_force(r)]
        groups = {}
        for r in rs:
            groups.setdefault(r.get("group", "-"), []).append(r)
        for g, items in sorted(groups.items()):
            out.append(row(tier, area, "core/" + fn, "group " + g, ", ".join("%s=%s" % (r["key"], r["value"]) for r in items[:2]) + " ...", note, len(items)))
    for fn, area, tier, note in (("training/rules.json", "training", "B", "load and rest rules of the weekly plan"),
                                 ("training/intensities.json", "training", "A", "light / normal / hard: share trained, condition and injury steps"),
                                 ("training/activities.json", "training", "A", "attribute gains per activity (the plan table)"),
                                 ("training/templates.json", "training", "A", "ready-made weekly plans"),
                                 ("health/influenza.json", "health", "C", "outbreak size and length")):
        rs = [r for r in load(core / fn) if unsourced(r)]
        out.append(row(tier, area, "core/" + fn, "all rows", "%d rows" % len(rs), note, len(rs)))
    # ---- people, language, difficulty, internationals, recruitment
    for fn, area, tier, note in (("career/difficulty.json", "career", "A", "Easy/Normal/Hard modifiers: the difficulty choice on New Game"),
                                 ("career/backgrounds.json", "career", "A", "the secretary's background: starting skill, committee and press numbers"),
                                 ("inbox/delegation.json", "inbox", "B", "which inbox items may be delegated and how the scorer picks"),
                                 ("recruitment/agents.json", "recruitment", "B", "agent fees and reach; the scouting offers"),
                                 ("recruitment/pools.json", "recruitment", "B", "candidate pool sizes and monthly arrivals: the shortlist"),
                                 ("recruitment/origins.json", "recruitment", "B", "where candidates come from; literacy and occupation nudges"),
                                 ("recruitment/newspapers.json", "recruitment", "C", "advert cost and reply days (papers of 1965 are not yet sourced)"),
                                 ("transfers/markets.json", "transfers", "B", "market systems, fee caps, retain rules in force in England 1965"),
                                 ("internationals/selection.json", "internationals", "B", "call-up rules: when a man is released for England"),
                                 ("internationals/sides.json", "internationals", "B", "national side strength and tier"),
                                 ("press/papers.json", "press", "C", "paper tone and palette: the look of the news"),
                                 ("areas.json", "places", "B", "regional weight of a place (catchment for recruitment)")):
        p = core / fn if not fn.startswith("core/") else GD / fn
        rs = [r for r in load(p) if isinstance(r, dict) and unsourced(r)]
        rs = [r for r in rs if in_force(r)] if fn.startswith(("recruitment/pools", "transfers", "internationals/sel")) else rs
        if rs:
            out.append(row(tier, area, fn if fn.startswith("core/") else "core/" + fn, "all rows in force", "%d rows" % len(rs), note, len(rs)))

    # ---- Java constants (the register's second section), by file
    out += java_rows()
    return out


JAVA = {  # file name -> (tier, area, note)
    "CrowdSoundModel.java": ("C", "sound", "crowd roar gains by crowd size and goal/chance moment (D77)"),
    "SoundLevels.java": ("C", "sound", "master / ball / post / whistle / ambience gain levels"),
    "AudioManifest.java": ("C", "sound", "which CC0 clips play and their gains"),
    "AudioSettings.java": ("C", "sound", "default volumes shown in the sound settings"),
    "ContractTerms.java": ("A", "contracts", "contract length, notice, wage step and release terms offered to a man"),
    "ContractManager.java": ("A", "contracts", "renewal and release numbers"),
    "Eastham.java": ("B", "contracts", "retain-and-transfer rules of the 1963 Eastham ruling"),
    "ClubEconomy.java": ("B", "economy", "economy defaults behind the standings"),
    "ClubStature.java": ("A", "stature", "stature stars from points, wealth and size"),
    "ClubRoles.java": ("A", "staff", "which posts a club of this size has and what they cost"),
    "CommitteeManager.java": ("B", "committee", "vote and confidence numbers"),
    "Motions.java": ("A", "committee", "motion thresholds shown in the motions list"),
    "StaffSchool.java": ("A", "staff", "coach / trainer qualification steps"),
    "DressingRoom.java": ("B", "morale", "dressing-room word thresholds"),
    "Honours.java": ("C", "honours", "points for honours"),
}


def java_rows():
    if not REGISTER.exists():
        return []
    text = REGISTER.read_text(encoding="utf-8")
    sect = text.split("## Tuning constants still in Java", 1)[-1]
    seen = {}
    for m in re.finditer(r"^\| `([^`]+)` \| ([^|]+) \|", sect, re.M):
        name = m.group(1).rsplit("/", 1)[-1]
        if name in JAVA:
            seen[name] = m.group(2).strip()
    out = []
    for name, lines in sorted(seen.items(), key=lambda kv: (JAVA[kv[0]][0], kv[0])):
        t, area, note = JAVA[name]
        out.append(row(t, area, name, "lines marked placeholder", "lines " + lines[:30], note, lines.count(",") + 1))
    return out


NOTE_WORDS = {"balance": "balance", "wageBill": "wage bill", "subscriptions": "members money", "foreignGuarantee": "foreign guarantee"}


def club_report(pack, season, club):
    """SEEN-67: the placeholder numbers one club's career meets, read from its pack (data only, no club id in code).

    Returns [(screen, field, how_many, example)] ranked by how many figures the secretary reads; only unsourced ones.
    """
    base = GD / pack
    sq = next(x for x in load(base / "seasons" / season / "squads.json") if x["club"] == club)
    people = {p["id"]: p for p in load(base / "people.json")}
    notes = sq.get("notes", "")
    rows = []
    for fld, screen in (("balance", "Finances: bank balance"), ("wageBill", "Finances: wage bill, every contract wage"),
                        ("subscriptions", "Finances: members' money"), ("foreignGuarantee", "Friendly offers: guarantee")):
        if sq.get(fld) is not None and re.search(r"%s [0-9.]+[^.;]*placeholder" % NOTE_WORDS[fld], notes):
            rows.append((screen, fld, 1, sq[fld]))
    men = [people.get(pid) for pid in sq["players"]]
    gen = sum(1 for m in men if m and m.get("generated"))
    born = sum(1 for m in men if m and m.get("confidence") in UNSOURCED)
    r = sq.get("ratings", {})
    rate = sum(1 for v in r.values() if "placeholder" in v.get("source", "") or "generated" in v.get("source", ""))
    if rate:
        rows.append(("Squad list, player card: rating stars", "ratings", rate, "%d of %d men" % (rate, len(sq["players"]))))
    pos = sum(1 for v in sq.get("positions", {}).values() if v.get("source") == "placeholder")
    if pos:
        rows.append(("Squad list: position", "positions", pos, "%d of %d men" % (pos, len(sq["players"]))))
    if born:
        rows.append(("Player card: birth date, age", "people.born", born, "%d of %d men" % (born, len(men))))
    if gen:
        rows.append(("Player card: whole man generated", "people", gen, "%d men" % gen))
    for post in ("manager", "president"):
        m = people.get(sq.get(post))
        if m and m.get("confidence") in UNSOURCED:
            rows.append(("Staff and committee pages: " + post, post, 1, m["id"]))
    gid = sq.get("ground")
    for gf in (base / "grounds.json", GD / "core/grounds.json", GD / "season-1965/grounds.json"):
        g = next((x for x in load(gf) if x.get("id") == gid), None) if gf.exists() else None
        if g:
            ch = [h for h in g.get("capacityHistory", []) if unsourced(h)]
            if ch or "placeholder" in (g.get("notes") or ""):
                rows.append(("Club page and ground card: capacity", "capacity", 1, (ch[-1] if ch else g)["capacity"] if ch else g.get("capacity")))
            if any(unsourced(t) for t in g.get("tenureHistory", [])):
                rows.append(("Ground card: value, land, rent", "tenureHistory", 1, "owned, value generated"))
            break
    for fname, screen in (("economy.json", "Finances: gates, admission, friendlies"), ("contracts.json", "Contract screen: wage band")):
        row = next((x for x in load(base / "seasons" / season / fname) if x.get("standing") == "league"), None)
        if row and unsourced(row):
            rows.append((screen, fname, 1, "league row is placeholder"))
    return sorted(rows, key=lambda x: -x[2])


AREA_ORDER = ["economy", "contracts", "grounds", "people", "staff", "laws", "stature", "fans", "morale", "training",
              "health", "committee", "competitions", "career"]


def render(rows):
    order = {"A": 0, "B": 1, "C": 2}
    area = {a: i for i, a in enumerate(AREA_ORDER)}
    rows = sorted(rows, key=lambda r: (order[r["tier"]], area.get(r["area"], 99), r["area"]))
    lines = ["# 1965-66 England Div 1: placeholder numbers met in the first month (PH65-LIST)", "",
             "Generated by `python tools/data/placeholders_seen.py` from the gamedata files and the Java section of `PLACEHOLDERS.md`; "
             "do not edit by hand. Static mapping (which code reads which file at a 1965 date), no recording run. Start date used: "
             "15 Aug 1965 to 15 Sep 1965; records out of date range are left out. Sourced rows are not listed, so the GBP price index and "
             "sterling exchange rate (sourced) do not appear.", "",
             "Visibility: **A** the secretary reads the number on screen; **B** a rule or rate that drives a shown number; **C** hidden. "
             "`n` = records in the group.", "",
             "Rows are ranked by visibility, then by area (money first). Research (RP-31) should take the A rows from the top.", ""]
    for t in "ABC":
        sub = [r for r in rows if r["tier"] == t]
        lines += ["## " + TIERS[t] + " (%d rows, %d records)" % (len(sub), sum(r["count"] for r in sub)), "",
                  "| Area | File | Field | Current value | n | Note |", "|---|---|---|---|---:|---|"]
        for r in sub:
            lines.append("| %s | `%s` | %s | %s | %d | %s |" % (r["area"], r["file"], r["field"].replace("|", "/"),
                         str(r["value"]).replace("|", "/")[:70], r["count"], r["note"].replace("|", "/")))
        lines.append("")
    return "\n".join(lines)


def main(argv):
    if "--club" in argv:  # SEEN-67: --club <pack> <season> <club>
        i = argv.index("--club")
        for screen, fld, n, ex in club_report(*argv[i + 1:i + 4]):
            print("%-50s %-16s n=%-3d %s" % (screen, fld, n, ex))
        return 0
    rows = build()
    text = render(rows)
    if "--check" in argv:
        return 0 if OUT.exists() and OUT.read_text(encoding="utf-8") == text else 1
    OUT.write_text(text, encoding="utf-8", newline="\n")
    print("wrote %s: %d rows" % (OUT, len(rows)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
