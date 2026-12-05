"""START-89: the start-season pack builder (tools/data/build_start_pack.py) and the shipped season-1889-90 pack."""
import datetime
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import build_start_pack as bsp  # noqa: E402
import validate  # noqa: E402

PACK = validate.DEFAULT_ROOT / "season-1889-90"


def test_a_sourced_move_counts_the_man_where_he_is_on_the_start_day():
    squads = [{"club": "a", "players": ["x", "y"], "moves": [{"person": "x", "from": "b", "to": "a", "date": "1889-05"}]},
              {"club": "b", "players": ["z"]}]
    on = bsp.registered(squads, datetime.date(1889, 4, 1))
    assert on == {"a": ["y"], "b": ["z"]}
    on = bsp.registered(squads, datetime.date(1889, 6, 1))
    assert on["a"] == ["x", "y"]


def test_the_shipped_pack_is_a_start_season_with_elevens_and_grounds():
    manifest = json.loads((PACK / "pack.json").read_text(encoding="utf-8"))
    assert manifest["startSeasons"] == ["1889-90"] and manifest["seasons"] == ["1889-90"]
    assert "season-1889-90" in (validate.DEFAULT_ROOT / "index.txt").read_text(encoding="utf-8").split()
    season = json.loads((PACK / "seasons/1889-90/season.json").read_text(encoding="utf-8"))
    squads = json.loads((PACK / "seasons/1889-90/squads.json").read_text(encoding="utf-8"))
    on = bsp.registered(squads, datetime.date.fromisoformat(season["start"][:10]))
    assert all(len(men) >= 11 for men in on.values()), {c: len(m) for c, m in on.items() if len(m) < 11}
    assert all(sq.get("ground") for sq in squads)
    assert all(set(sq["positions"]) >= set(sq["players"]) for sq in squads)
    league = next(e for e in season["editions"] if e["competition"] == "football-league")
    assert len(league["participants"]) == 12
    people = json.loads((PACK / "people.json").read_text(encoding="utf-8"))
    assert any(p.get("generated") for p in people), "short squads are topped up with generated men (D65)"
    ids = json.loads((PACK / "ids.json").read_text(encoding="utf-8"))
    assert ids["range"] == [800000, 899999], "the top block: mods made against core keep 100 000 up"
