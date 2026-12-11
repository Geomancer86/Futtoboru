"""ARG67-21 (D85): a regional league whose 1967 first division is printed in full is a full league of the 1967 pack."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import stage_arg67 as s67  # noqa: E402
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT
PACK = ROOT / "season-1967"


def _read(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def test_the_printed_mendoza_table_is_the_1967_edition_in_table_order():
    eds = {e["id"]: e for e in s67.member_editions(write_clubs=False)}
    mza = eds["liga-mendocina-primera-1967"]
    assert len(mza["participants"]) == 12
    assert mza["participants"][:2] == ["club-sportivo-independiente-rivadavia", "club-atletico-san-martin-mendoza"]
    assert "boca-juniors-mendoza" in mza["participants"]  # the research id -ar-unresolved resolved to its club record
    assert not any(c.endswith("-unresolved") for e in eds.values() for c in e["participants"])


def test_every_member_is_a_club_with_a_squad_and_a_ground_in_the_pack():
    season = _read(PACK / "seasons" / "1967" / "season.json")
    mza = next(e for e in season["editions"] if e["id"] == "liga-mendocina-primera-1967")
    squads = {r["club"]: r for r in _read(PACK / "seasons" / "1967" / "squads.json")}
    clubs = set()
    for f in ROOT.glob("*/clubs.json"):
        clubs |= {c["id"] for c in _read(f)}
    grounds = set()
    for f in ROOT.glob("*/grounds.json"):
        grounds |= {g["id"] for g in _read(f)}
    for c in mza["participants"]:
        assert c in clubs, c
        assert len(squads[c]["players"]) >= 20, c  # in the world, so the league is played in full (RegionalLeagues)
        assert squads[c].get("ground") in grounds, c


def test_a_second_run_changes_nothing():
    before = (s67.STAGING / "seasons" / "1967" / "season.json").read_bytes()
    doc = s67.build(write=False)
    assert s67.st.dump(doc) == before.decode("utf-8")


def test_champion_rows_do_not_shrink_a_names_only_edition():
    """ARG67-23 (D31): the Liga Cordobesa rows are a champions list (no played or points), not a club list: no full
    edition is built from them, and the 1967 edition keeps its names-only participants."""
    assert not s67._full_table([{"position": "1", "played": "", "points": ""},
                                {"position": "2", "played": "", "points": ""}])
    eds = {e["id"]: e for e in s67.member_editions(write_clubs=False)}
    assert "liga-cordobesa-primera-1967" not in eds
    season = _read(s67.STAGING / "seasons" / "1967" / "season.json")
    cba = next(e for e in season["editions"] if e["id"] == "liga-cordobesa-primera-1967")
    for c in ("racing-cordoba-1965", "instituto-atletico-central-cordoba", "talleres-cordoba", "club-atletico-belgrano"):
        assert c in cba["participants"], c
    assert "played in full" not in cba["notes"]
