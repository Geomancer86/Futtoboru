"""FA-QUAL65 (producer D78): the generated non-League entrants of the 1965-66 FA Cup qualifying rounds.

The qualifying rounds Q1-Q4 run in the background on their sourced days (C2-18R: 4 Sep, 18 Sep, 2 Oct, 16 Oct 1965); 32 clubs
come through the fourth qualifying round into the first round proper (80 clubs: the 48 Division 3 and 4 clubs and 32
non-League clubs, as the edition's notes print). The real entrants were several hundred and are not staged, so the field is
generated (D30 placeholder): 128 non-League clubs with plain period names (a town and a common suffix), each with a region,
none of them a real club name the data holds. The non-League clubs the data does hold (the staged clubs of the rounds proper)
enter at the fourth qualifying round; the generated ones at the first (64), second (32) and third (32), so every qualifying
round has 32 ties. Which club enters where is a placeholder (D30); who comes through is simulated (D17), never the real draw.

The list is fixed in this file, so a rebuild makes the same clubs with the same ids (FIX-BUILD-CHURN).
"""
from __future__ import annotations

import re

EDITION = "fa-cup-1965-66"
SOURCE = "docs/data/staging/proposed/formats_C2-18R.json"
WIKI = "https://en.wikipedia.org/wiki/1965%E2%80%9366_FA_Cup"
# C2-18R: the qualifying-round days as printed (https://en.wikipedia.org/wiki/1965%E2%80%9366_FA_Cup)
QUALIFYING_DAYS = ["1965-09-04", "1965-09-18", "1965-10-02", "1965-10-16"]
# generated entrants per round: 64 + 32 + 32, and the data's non-League clubs at Q4 (placeholder, D30)
PER_ROUND = (("Q1", 64), ("Q2", 32), ("Q3", 32))
STAGED_ROUND = "Q4"
ID_PREFIX = "nl65-"
QUALIFIERS = 32

SUFFIXES = ("Town", "United", "Athletic", "Rovers", "Wanderers", "Sports", "Rangers", "Amateurs")

# (town, region): English towns with no Football League club in 1965-66; a suffix is added by position
TOWNS = (
    ("Alnwick", "North East"), ("Morpeth", "North East"), ("Hexham", "North East"), ("Consett", "North East"),
    ("Stanley", "North East"), ("Seaham", "North East"), ("Jarrow", "North East"), ("Blyth", "North East"),
    ("Ashington", "North East"), ("Billingham", "North East"), ("Stockton", "North East"), ("Spennymoor", "North East"),
    ("Penrith", "North West"), ("Kendal", "North West"), ("Whitehaven", "North West"), ("Ulverston", "North West"),
    ("Lancaster", "North West"), ("Morecambe", "North West"), ("Chorley", "North West"), ("Leyland", "North West"),
    ("Darwen", "North West"), ("Nelson", "North West"), ("Colne", "North West"), ("Clitheroe", "North West"),
    ("Bacup", "North West"), ("Radcliffe", "North West"), ("Prescot", "North West"), ("Runcorn", "North West"),
    ("Northwich", "North West"), ("Nantwich", "North West"), ("Macclesfield", "North West"), ("Congleton", "North West"),
    ("Harrogate", "Yorkshire"), ("Ripon", "Yorkshire"), ("Selby", "Yorkshire"), ("Goole", "Yorkshire"),
    ("Thorne", "Yorkshire"), ("Ossett", "Yorkshire"), ("Pontefract", "Yorkshire"), ("Keighley", "Yorkshire"),
    ("Skipton", "Yorkshire"), ("Whitby", "Yorkshire"), ("Bridlington", "Yorkshire"), ("Frickley", "Yorkshire"),
    ("Worksop", "East Midlands"), ("Retford", "East Midlands"), ("Gainsborough", "East Midlands"), ("Ilkeston", "East Midlands"),
    ("Matlock", "East Midlands"), ("Buxton", "East Midlands"), ("Belper", "East Midlands"), ("Loughborough", "East Midlands"),
    ("Hinckley", "East Midlands"), ("Kettering", "East Midlands"), ("Rushden", "East Midlands"), ("Stamford", "East Midlands"),
    ("Boston", "East Midlands"), ("Spalding", "East Midlands"), ("Skegness", "East Midlands"), ("Louth", "East Midlands"),
    ("Tamworth", "West Midlands"), ("Nuneaton", "West Midlands"), ("Atherstone", "West Midlands"), ("Rugby", "West Midlands"),
    ("Lichfield", "West Midlands"), ("Rugeley", "West Midlands"), ("Stafford", "West Midlands"), ("Leek", "West Midlands"),
    ("Bromsgrove", "West Midlands"), ("Redditch", "West Midlands"), ("Stourbridge", "West Midlands"), ("Dudley", "West Midlands"),
    ("Oswestry", "West Midlands"), ("Wellington", "West Midlands"), ("Ludlow", "West Midlands"), ("Evesham", "West Midlands"),
    ("Cambridge", "East"), ("Ely", "East"), ("March", "East"), ("King's Lynn", "East"),
    ("Lowestoft", "East"), ("Bury St Edmunds", "East"), ("Sudbury", "East"), ("Harwich", "East"),
    ("Clacton", "East"), ("Chelmsford", "East"), ("Braintree", "East"), ("Bishop's Stortford", "East"),
    ("Hitchin", "East"), ("Letchworth", "East"), ("Stevenage", "East"), ("St Albans", "East"),
    ("Aylesbury", "South"), ("Chesham", "South"), ("Slough", "South"), ("Maidenhead", "South"),
    ("Banbury", "South"), ("Witney", "South"), ("Newbury", "South"), ("Basingstoke", "South"),
    ("Andover", "South"), ("Salisbury", "South"), ("Winchester", "South"), ("Dorchester", "South"),
    ("Poole", "South"), ("Lymington", "South"), ("Fareham", "South"), ("Havant", "South"),
    ("Tonbridge", "South East"), ("Maidstone", "South East"), ("Margate", "South East"), ("Ramsgate", "South East"),
    ("Dover", "South East"), ("Canterbury", "South East"), ("Ashford", "South East"), ("Sittingbourne", "South East"),
    ("Hastings", "South East"), ("Eastbourne", "South East"), ("Worthing", "South East"), ("Horsham", "South East"),
    ("Crawley", "South East"), ("Redhill", "South East"), ("Dorking", "South East"), ("Woking", "South East"),
    ("Barnstaple", "South West"), ("Bideford", "South West"), ("Minehead", "South West"), ("Bridgwater", "South West"),
    ("Taunton", "South West"), ("Glastonbury", "South West"), ("Frome", "South West"), ("Chippenham", "South West"),
    ("Trowbridge", "South West"), ("Cheltenham", "South West"), ("Gloucester", "South West"), ("Falmouth", "South West"),
    ("Penzance", "South West"), ("St Austell", "South West"), ("Newquay", "South West"), ("Truro", "South West"),
)


def slug(text: str) -> str:
    return re.sub(r"[^a-z0-9]+", "-", text.lower().replace("'", "")).strip("-")


def candidates() -> list:
    """Every (name, region) the list makes, in order: town i takes suffix i (mod the suffixes) and the next ones as spares."""
    out = []
    for i, (town, region) in enumerate(TOWNS):
        for k in range(len(SUFFIXES)):
            out.append((i, f"{town} {SUFFIXES[(i + k) % len(SUFFIXES)]}", region))
    return out


def generated_clubs(taken_names: set, count: int | None = None) -> list:
    """The generated club records: one per town (its id from the town, so a renamed club keeps it), the first suffix whose
    full name no data club has (case-insensitive)."""
    count = count if count is not None else sum(n for _r, n in PER_ROUND)
    taken = {n.strip().lower() for n in taken_names if n}
    out, used = [], set()
    for i, name, region in candidates():
        if i in used or name.lower() in taken or len(out) >= count:
            continue
        used.add(i)
        out.append({"id": f"nl65-{slug(TOWNS[i][0])}", "name": name, "country": "england", "sources": [WIKI, SOURCE],
                    "generated": True,  # FILLER-FLAG: the game reads this, not the note text
                    "notes": (f"FA-QUAL65: a generated non-League club of the {region} for the 1965-66 FA Cup qualifying "
                              f"rounds (placeholder, D30): the real entrants are not staged; a plain period name, no "
                              f"real club the data holds.")})
    if len(out) < count:
        raise SystemExit(f"FA-QUAL65: only {len(out)} generated non-League clubs, {count} needed")
    return out


def entry(generated: list, staged: list) -> list:
    """The format's `qualifyingEntry`: the round each club enters at (the rest enter by the cup's structure)."""
    out = []
    at = len(generated) - sum(n for r, n in PER_ROUND if r != "Q1")  # the first round is the short one (PROMO-CAMB-HER)
    for rnd, n in PER_ROUND:
        if rnd != "Q1":
            out.append({"round": rnd, "clubs": [c["id"] for c in generated[at:at + n]], "confidence": "placeholder",
                        "notes": f"FA-QUAL65: {n} generated clubs enter at {rnd} (placeholder, D30)."})
            at += n
    out.append({"round": STAGED_ROUND, "clubs": list(staged), "confidence": "placeholder",
                "notes": ("FA-QUAL65: the non-League clubs the data holds for this edition enter at the fourth qualifying "
                          "round (placeholder, D30); the 32 who come through it are simulated, never the real list (D17).")})
    return out


def apply(season_rec: dict, league: set, taken_names: set) -> list:
    """Adds the generated clubs to the FA Cup edition of `season_rec` (participants, format); returns their club records."""
    ed = next((e for e in season_rec.get("editions", []) if e.get("id") == EDITION), None)
    if ed is None or not isinstance(ed.get("format"), dict):
        return []
    # PROMO-CAMB-HER: the fourth qualifying round takes the first 32 staged non-League clubs; one more (a club the data
    # needs outside the League, such as Cambridge United for the 1970 re-election) enters at the first round instead and
    # takes the place of the last generated club, so every round keeps its 32 ties and the field its size
    prior = [c for c in ed.get("participants") or [] if c not in league and not c.startswith(ID_PREFIX)]
    extra = max(0, len(prior) - QUALIFIERS)
    clubs = generated_clubs(taken_names, sum(n for _r, n in PER_ROUND) - extra)
    ids = {c["id"] for c in clubs}
    staged = prior[:QUALIFIERS]
    ed["participants"] = ([c for c in ed.get("participants") or [] if not c.startswith(ID_PREFIX)]
                          + [c["id"] for c in clubs])
    fmt = ed["format"]
    fmt["qualifyingRounds"] = len(QUALIFYING_DAYS)
    fmt["qualifyingDays"] = list(QUALIFYING_DAYS)
    fmt["qualifyingEntry"] = entry(clubs, staged)
    return clubs
