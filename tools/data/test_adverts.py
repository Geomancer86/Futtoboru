"""VIEW-ADVERTS: gfx/adverts.json keeps every made-up brand inside its era window. Run: python -m pytest tools/data/test_adverts.py"""
import copy
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

FILE = validate.DEFAULT_ROOT.parent / "gfx" / "adverts.json"
ATMO = [(json.loads((validate.DEFAULT_ROOT / "core" / "era" / "atmosphere.json").read_text(encoding="utf-8")),
         "core/era/atmosphere.json")]


def run(data):
    rep = validate.Report()
    validate.check_adverts(data, "gfx/adverts.json", ATMO, rep)
    return rep.errors


def shipped():
    return json.loads(FILE.read_text(encoding="utf-8"))


def test_the_shipped_file_is_clean():
    assert run(shipped()) == []


def test_no_advert_before_1900():
    d = shipped()
    d["brands"][0]["from"] = 1888
    assert any("before the first advert year" in e for e in run(d))


def test_a_brand_outside_its_product_window_is_an_error():
    d = shipped()
    b = next(x for x in d["brands"] if x["product"] == "razor-blades")
    b["from"] = 1910
    assert any("before the product's window" in e for e in run(d))


def test_enamel_before_1925_is_an_error():
    d = shipped()
    b = next(x for x in d["brands"] if x["style"] == "painted")
    b["style"] = "enamel"
    assert any("enamel signs start" in e for e in run(d))


def test_a_real_company_name_is_an_error():
    d = copy.deepcopy(shipped())
    d["brands"][0]["name"] = "BOVRIL"
    assert any("real company" in e for e in run(d))


def test_the_atmosphere_row_must_start_in_the_first_year():
    d = shipped()
    d["firstYear"] = 1905
    assert any("firstYear" in e for e in run(d))


def _atmo_with_boards(**changes):
    atmo = copy.deepcopy(ATMO)
    row = next(r for r in atmo[0][0]["rows"] if r.get("effect") == "adverts-boards")
    row.update(changes)
    return atmo


def _run_atmo(atmo):
    rep = validate.Report()
    validate.check_adverts(shipped(), "gfx/adverts.json", atmo, rep)
    return rep.errors


def test_the_boards_row_is_in_the_catalogue_and_clean():
    assert any(r.get("effect") == "adverts-boards" for r in ATMO[0][0]["rows"])
    assert _run_atmo(ATMO) == []


def test_boards_before_the_first_advert_year_are_an_error():
    assert any("before the first advert year" in e for e in _run_atmo(_atmo_with_boards(**{"from": "1890"})))


def test_a_boards_row_must_stay_placeholder():
    assert any("placeholder" in e for e in _run_atmo(_atmo_with_boards(confidence="sourced")))
