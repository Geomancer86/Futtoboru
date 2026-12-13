"""FIX-ASMR-03 (D89): every Argentine club in the packs has a province (a slug of mods/states/argentina.txt) and the staged
input is what the deriver makes of its notes. Run: python -m pytest tools/data/test_arg_provinces.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import derive_arg_provinces as d  # noqa: E402
import validate  # noqa: E402


def staged():
    return [c for c in json.loads(d.CLUBS.read_text(encoding="utf-8")) if c.get("country") == "argentina"]


def test_every_staged_province_is_a_province_of_the_states_file():
    assert all(c["province"] in d.PROVINCES for c in staged() if "province" in c)


def test_the_staged_input_is_what_the_deriver_makes_of_the_notes():
    for c in staged():
        p, _ = d.derive(c)
        assert c.get("province") == p, c["id"]


def test_every_argentine_club_of_a_pack_has_its_province_and_the_interior_is_there():
    found = {}
    for f in validate.DEFAULT_ROOT.glob("season-*/clubs.json"):
        for c in json.loads(f.read_text(encoding="utf-8")):
            if c.get("country") == "argentina":
                found[c["id"]] = c.get("province")
    assert len(found) > 180 and all(found.values()), [i for i, p in found.items() if not p]
    assert found["talleres-cordoba"] == "cordoba" and found["club-atletico-belgrano"] == "cordoba"
    assert found["club-atletico-san-martin-tucuman"] == "tucuman" and found["boca-juniors"] == "ciudad-de-buenos-aires"
    assert found["estudiantes-la-plata"] == "buenos-aires"
