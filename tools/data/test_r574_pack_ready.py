"""R-574: Pack E (1925-39): pack_ready SEASONS to 1938-39, and the 1925-26 reference files reproduce their tables."""
import csv
import json
import shutil
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import pack_ready  # noqa: E402

DATA = HERE.parent.parent / "docs" / "data"
STAGING = DATA / "staging"
CORE_ROOT = HERE.parent.parent / "futtoboru-core" / "src" / "main" / "resources" / "gamedata"
S = "1925-26"
DIVS = [("football-league", "_first"), ("football-league-second", "_second"),
        ("football-league-third-north", "_third_north"), ("football-league-third-south", "_third_south")]


def _rows(name):
    with (DATA / name).open(encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


def _season_dir():
    """The folded top-level folder, or the batch folder until it is folded."""
    top = STAGING / "seasons" / S
    if (top / "season.json").exists():
        return top
    return STAGING / "incoming" / "R-574" / "seasons" / S


def test_seasons_run_on_to_1938_39_without_gaps():
    ss = pack_ready.SEASONS
    assert ss[-1] == "1938-39" and len(ss) == len(set(ss))
    i = ss.index("1924-25")
    want = [f"{y}-{(y + 1) % 100:02d}" for y in range(1925, 1939)]
    assert ss[i + 1:] == want
    assert "1939-40" not in ss


def test_unknown_season_is_still_refused(capsys):
    assert pack_ready.run("1939-40", STAGING, CORE_ROOT) == 0
    assert "`1939-40` is not one of" in capsys.readouterr().out


@pytest.mark.parametrize("comp,suffix", DIVS)
def test_1925_26_results_reproduce_the_printed_table(comp, suffix):
    table = _rows(f"league_table_{S}{suffix}.csv")
    results = _rows(f"results_{S}{suffix}.csv")
    assert pack_ready.table_problems(table) == []
    assert len(table) == 22 and len(results) == 22 * 21
    assert len({(r["home_id"], r["away_id"]) for r in results}) == len(results)
    calc = pack_ready.table_from_results(results)
    for r in table:
        want = [int(r[k]) for k in ("played", "won", "drawn", "lost", "gf", "ga", "points")]
        assert calc[r["club_id"]] == want, r["club_id"]
    assert [int(r["pos"]) for r in table] == list(range(1, 23))
    assert all(r["source"].startswith("SRC:https://") for r in results + table)


def test_1925_26_offside_goal_totals_match_the_printed_infoboxes():
    """The Wikipedia page prints 1,703 / 1,487 / 1,628 / 1,555 goals and 1,192 for the First Division of 1924-25."""
    def total(season, suffix):
        return sum(int(r["home_goals"]) + int(r["away_goals"]) for r in _rows(f"results_{season}{suffix}.csv"))
    assert [total(S, s) for _, s in DIVS] == [1703, 1487, 1628, 1555]
    assert total("1924-25", "_first") == 1192


def test_1925_26_dates_are_only_first_division_and_fall_in_the_season():
    # PACK-25: every other row has a placeholder day by the PACK-92b rule (date_placeholders.py), marked in its source
    for _, suffix in DIVS:
        rows = _rows(f"results_{S}{suffix}.csv")
        assert all(r["date"] for r in rows)
        guessed = [r for r in rows if "date:PLACEHOLDER" in r["source"]]
        assert all("1925-09-01" <= r["date"] <= "1926-04-30" for r in guessed)
        if suffix != "_first":
            assert len(guessed) == len(rows)
    dated = [r for r in _rows(f"results_{S}_first.csv") if "date:https://" in r["source"]]
    assert len(dated) == 156 and all("date:https://" in r["source"] for r in dated)
    assert min(r["date"] for r in dated) == "1925-08-29" and max(r["date"] for r in dated) == "1926-05-01"


def test_1925_26_facup_progression_is_exact():
    rows = _rows(f"facup_{S}.csv")
    order = ["R1", "R2", "R3", "R4", "R5", "R6", "SF", "F"]
    # group each round's rows into ties by the pair of clubs
    winners, clubs = {}, {}
    for rd in order:
        pairs = {}
        for r in rows:
            base = r["round"][:-1] if r["round"].endswith("R") else r["round"]
            if base != rd:
                continue
            pairs.setdefault(frozenset((r["home_id"], r["away_id"])), []).append(r)
        clubs[rd] = {c for p in pairs for c in p}
        ws = []
        for lst in pairs.values():
            last = lst[-1]
            hg, ag = int(last["home_goals"]), int(last["away_goals"])
            assert hg != ag, (rd, last)
            ws.append(last["home_id"] if hg > ag else last["away_id"])
        winners[rd] = set(ws)
    assert [len(clubs[r]) for r in order] == [76, 38, 64, 32, 16, 8, 4, 2]
    for a, b in zip(order, order[1:]):
        assert winners[a] <= clubs[b], (a, b)
    final = [r for r in rows if r["round"] == "F"]
    assert len(final) == 1 and final[0]["attendance"] == "91447"
    assert (final[0]["home_id"], final[0]["away_id"], final[0]["home_goals"], final[0]["away_goals"]) == (
        "bolton-wanderers", "ardwick", "1", "0")


def test_1925_26_season_files_shape():
    d = _season_dir()
    sj = json.loads((d / "season.json").read_text(encoding="utf-8"))
    eds = {e["competition"]: e for e in sj["editions"]}
    # the English five must be there; other countries' leagues of the season (e.g. R-846 Mexico) may share the file
    assert {"football-league", "football-league-second", "football-league-third-north",
            "football-league-third-south", "fa-cup"} <= set(eds)
    for comp, suffix in DIVS:
        assert eds[comp]["participants"] == [r["club_id"] for r in _rows(f"league_table_{S}{suffix}.csv")]
    cup = eds["fa-cup"]
    assert len(cup["participants"]) == 64 == cup["format"]["properClubs"] and cup["format"]["qualifyingRounds"] == 6
    hist = json.loads((d / "history.json").read_text(encoding="utf-8"))
    ids = [h["id"] for h in hist]
    assert len(ids) == len(set(ids))
    assert any(h["kind"] == "re-election" for h in hist)
    assert not any(h["id"].startswith("ifab-") for h in hist)  # the offside law stays the core event, not duplicated


def test_pack_ready_on_1925_26_has_no_table_or_results_blocker(tmp_path):
    """Overlay the season files on a copy of the staging squads and clubs: the report finds both Leagues and the Thirds."""
    st = tmp_path / "data" / "staging"
    (st / "seasons" / S).mkdir(parents=True)
    for f in DATA.glob(f"*_{S}*.csv"):
        shutil.copy(f, tmp_path / "data" / f.name)
    shutil.copy(DATA / "table_exceptions.json", tmp_path / "data" / "table_exceptions.json")
    d = _season_dir()
    for f in ("season.json", "history.json"):
        shutil.copy(d / f, st / "seasons" / S / f)
    rep = pack_ready.season_report(S, st, CORE_ROOT)
    assert len(rep["divisions"]) == 4
    assert all(x["table_rows"] == 22 and x["results"] == 462 and not x["mismatches"] and not x["table_problems"]
               for x in rep["divisions"])
    assert not any("missing or empty" in b or "reproduce" in b or "add up" in b for b in rep["blockers"])
    assert rep["facup_csv"] and rep["season_json"] and rep["history_json"]
