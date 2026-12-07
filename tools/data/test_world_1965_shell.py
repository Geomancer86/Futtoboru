"""W65-11: the 1965 world pack shell (docs/design/WORLD_1965.md section 2-3): every T1-T3 country in the staged
1965-66 season with a tier and a calendar, the calendar-year ones in the 1965 shell (inverted), and every T3 league
in a manifest at L0 (the runtime foreign/leagues.json or the staged shell docs/data/staging/world/foreign_leagues_1965.json)."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SEASONS = ROOT / "docs" / "data" / "staging" / "seasons"
RUNTIME = ROOT / "futtoboru-core" / "src" / "main" / "resources" / "foreign" / "leagues.json"

T1 = {"england", "scotland", "argentina"}
T2 = {"italy", "spain", "west-germany", "france", "netherlands", "portugal"}
T3 = {"wales", "ireland", "republic-of-ireland", "belgium", "austria", "switzerland", "sweden", "norway", "denmark",
      "finland", "iceland", "soviet-union", "poland", "czechoslovakia", "hungary", "romania", "bulgaria",
      "east-germany", "albania", "yugoslavia", "greece", "turkey", "cyprus", "malta", "luxembourg",
      "brazil", "uruguay", "chile", "paraguay", "peru", "colombia", "ecuador", "bolivia", "venezuela", "mexico"}
NO_LEAGUE = {"wales"}  # no national league: the Welsh Cup runs with the English pyramid (WORLD_1965 3.1)


def _load(p):
    return json.loads(Path(p).read_text(encoding="utf-8"))


def _calendar_code(block):
    return "CY" if block.get("inverted") else "AM-or-SJ"


def test_every_t1_t3_country_has_a_tier_and_a_calendar_in_1965_66():
    s = _load(SEASONS / "1965-66" / "season.json")
    tiers = s["countryTiers"]
    for want, tier in ((T1, "T1"), (T2, "T2"), (T3, "T3")):
        for c in want:
            assert tiers.get(c) == tier, c
            assert c in s["countries"], c
    calendars = {b["country"] for b in s["countryCalendars"]}
    if s.get("calendar"):  # START65-14: England, the home country, runs on the season's own calendar
        calendars.add("england")
    assert (T1 | T2 | T3) <= calendars
    assert "england" in s["countries"] and s["editions"], "the existing England content stays"


def test_historical_states_use_their_1965_ids():
    s = _load(SEASONS / "1965-66" / "season.json")
    for c in ("soviet-union", "yugoslavia", "east-germany", "west-germany", "czechoslovakia"):
        assert c in s["countries"]
    for c in ("russia", "germany", "serbia", "czech-republic", "slovakia", "ukraine"):
        assert c not in s["countries"]


def test_the_1965_shell_holds_the_calendar_year_countries_inverted():
    y = _load(SEASONS / "1965" / "season.json")
    s = _load(SEASONS / "1965-66" / "season.json")
    cy = {b["country"] for b in s["countryCalendars"] if b.get("inverted")}
    assert {"argentina", "brazil", "uruguay", "chile", "sweden", "soviet-union"} <= cy
    assert set(y["countries"]) == cy
    assert {b["country"] for b in y["countryCalendars"]} == cy
    assert all(b["inverted"] is True and b["rollover"] == "01-01" for b in y["countryCalendars"])
    assert y["countryTiers"] == {c: s["countryTiers"][c] for c in y["countries"]}


def test_every_t3_league_is_in_a_manifest_at_l0():
    runtime = _load(RUNTIME)
    shell = _load(ROOT / "docs" / "data" / "staging" / "world" / "foreign_leagues_1965.json")
    entries = runtime + shell
    ids = [e["id"] for e in entries]
    assert len(ids) == len(set(ids))
    by_country = {}
    for e in entries:
        by_country.setdefault(e["country"], []).append(e)
    for c in T3 - NO_LEAGUE:
        assert by_country.get(c), f"{c}: no league in a manifest"
        for e in by_country[c]:
            assert e.get("detail", "scores") == "scores", e["id"]  # L0 until researched
    for e in shell:
        assert e["tier"] == "T3" and e["level"] == 0 and e["detail"] == "scores", e["id"]
        assert e["country"] in T3
