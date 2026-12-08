"""ECON-01: economy_build on a tiny fixture staging/core, never the real data."""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import economy_build as eb  # noqa: E402


def _w(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data), encoding="utf-8")


def _fixture(tmp_path: Path, rows=None):
    staging, core = tmp_path / "staging", tmp_path / "gamedata"
    base = core / "core" / "seasons" / "1888-89"
    _w(base / "economy.json", [{"standing": "league", "leagueAdmissionPence": 4, "cupAdmissionPence": 4, "confidence": "placeholder", "sources": ["s"]},
                               {"standing": "other", "leagueAdmissionPence": 3}])
    _w(base / "contracts.json", [{"standing": "league", "seasonWageMin": 20, "seasonWageMax": 50, "summerWageMin": 10}])
    _w(staging / "proposed" / "era_money_R-411.json", {"proposedEvents": [
        {"id": "min6", "param": "economy.minAdmissionPence", "value": 6, "effective": "1890-09-01", "confidence": "unverified", "sources": ["http://a"]}]})
    if rows is not None:
        _w(staging / "proposed" / "economy_R-704.json", rows)
    return staging, core


def _league(b, season, f):
    return next(r for r in b[season][f] if r["standing"] == "league")


def test_parse_lsd():
    assert eb.parse_lsd("£4 5s 3d") == 4 * 240 + 60 + 3
    assert eb.parse_lsd("2s 6d") == 30 and eb.parse_lsd("6d") == 6 and eb.parse_lsd("10s.") == 120
    assert eb.parse_lsd("2 guineas") == 504 and eb.parse_lsd("1/6") == 18 and eb.parse_lsd("nothing") is None


def test_base_sourced_then_inherited_and_rule_event(tmp_path):
    staging, core = _fixture(tmp_path)
    b = eb.build_all(staging, core)
    assert _league(b, "1888-89", "economy")["provenance"]["leagueAdmissionPence"]["status"] == "sourced"
    inh = _league(b, "1889-90", "economy")["provenance"]["leagueAdmissionPence"]
    assert inh["status"] == "inherit-sourced" and inh["value"] == 4 and inh["inheritedFrom"] == "1888-89"
    assert _league(b, "1890-91", "economy")["provenance"]["leagueAdmissionPence"]["status"] == "sourced"
    rec = _league(b, "1891-92", "economy")
    assert rec["leagueAdmissionPence"] == 6 and rec["provenance"]["leagueAdmissionPence"]["status"] == "rule-in-force"
    assert rec["provenance"]["prizeMoneyPence"]["status"] == "generated"
    other = next(r for r in b["1888-89"]["economy"] if r["standing"] == "other")
    assert other["provenance"]["leagueAdmissionPence"]["status"] == "inherited"


def test_r704_rows_fill_items_and_gate_status(tmp_path):
    rows = [{"season": "1892-93", "club": "league", "item": "wage-max", "amount": "£3", "source": "http://w"},
            {"season": "1892-93", "club": "league", "item": "wage-min", "amount": "10s", "source": "http://w"},
            {"season": "1892-93", "club": "league", "item": "prize-money", "amount": "£50", "source": "http://p"},
            {"season": "1892-93", "club": "league", "item": "admission", "amount": "6d", "source": "http://a"},
            {"season": "1892-93", "club": "league", "item": "wage-max", "amount": "£9", "source": ""},
            {"season": "1892-93", "club": "everton", "item": "gate-receipts", "amount": "£8815", "source": "http://g"}]
    staging, core = _fixture(tmp_path, rows)
    b = eb.build_all(staging, core)
    assert eb.league_status(b["1892-93"]) == {"seasonWageMin": "sourced", "seasonWageMax": "sourced",
                                              "leagueAdmissionPence": "sourced", "prizeMoneyPence": "sourced"}
    c = _league(b, "1892-93", "contracts")
    assert c["seasonWageMax"] == 60 and c["provenance"]["seasonWageMax"]["pence"] == 720
    assert c["provenance"]["seasonWageMax"]["printed"] == "£3"
    assert _league(b, "1892-93", "economy")["prizeMoneyPence"] == 12000
    assert any(e.get("club") == "everton" for e in b["1892-93"]["evidence"])
    assert eb.league_status(b["1893-94"])["prizeMoneyPence"] == "inherit-sourced"


def test_main_writes_files_and_report(tmp_path):
    staging, core = _fixture(tmp_path)
    assert eb.main(["--all", "--staging", str(staging), "--core-root", str(core)]) == 0
    assert (staging / "seasons" / "1899-1900" / "contracts.json").exists()
    assert not (staging / "seasons" / "1888-89" / "economy.json").exists()  # core already holds 1888-89
    side = json.loads((staging / "seasons" / "1890-91" / "economy_provenance.json").read_text(encoding="utf-8"))
    assert side["economy"]["league"]["leagueAdmissionPence"]["status"] == "sourced"
    rec = json.loads((staging / "seasons" / "1890-91" / "economy.json").read_text(encoding="utf-8"))
    assert all("provenance" not in r and "prizeMoneyPence" not in r for r in rec)
    assert "| 1890-91 |" in (staging / "ECON-01_REPORT.md").read_text(encoding="utf-8")
    assert eb.main(["1895-96", "--staging", str(staging), "--core-root", str(core)]) == 0
    assert eb.main(["1700-01"]) == 2


def _prov(b, season, f, field):
    return _league(b, season, f)["provenance"][field]


def test_inherit_sourced_names_the_nearest_sourced_season(tmp_path):
    rows = [{"season": "1892-93", "club": "league", "item": "prize-money", "amount": "£50", "source": "http://p"},
            {"season": "1897-98", "club": "league", "item": "prize-money", "amount": "£80", "source": "http://p"}]
    staging, core = _fixture(tmp_path, rows)
    b = eb.build_all(staging, core)
    assert _prov(b, "1892-93", "economy", "prizeMoneyPence")["status"] == "sourced"  # sourced never rewritten
    assert _prov(b, "1892-93", "economy", "prizeMoneyPence")["value"] == 12000
    p = _prov(b, "1893-94", "economy", "prizeMoneyPence")
    assert p["status"] == "inherit-sourced" and p["inheritedFrom"] == "1892-93" and p["value"] == 12000
    assert _prov(b, "1895-96", "economy", "prizeMoneyPence")["inheritedFrom"] == "1897-98"  # nearer than 1892-93
    assert _prov(b, "1895-96", "economy", "prizeMoneyPence")["value"] == 19200
    assert _prov(b, "1889-90", "economy", "prizeMoneyPence")["inheritedFrom"] == "1892-93"
    # wage min is sourced only in 1888-89 (core base): every later season inherits it, naming 1888-89
    w = _prov(b, "1899-1900", "contracts", "seasonWageMin")
    assert w["status"] == "inherit-sourced" and w["inheritedFrom"] == "1888-89"
    assert eb.league_status(b["1893-94"])["prizeMoneyPence"] == "inherit-sourced"
    assert eb.build_all(staging, core) == b  # deterministic


def test_generated_baseline_when_no_season_has_the_item(tmp_path):
    staging, core = _fixture(tmp_path)
    b = eb.build_all(staging, core)
    p = _prov(b, "1893-94", "economy", "prizeMoneyPence")
    assert p["status"] == "generated" and p["value"] == eb.GENERATED_BASELINE["prizeMoneyPence"] and "generated" in p["note"]
    assert p["confidence"] == "placeholder"
    # a sourced base value and a rule-in-force admission are untouched
    assert _prov(b, "1888-89", "contracts", "seasonWageMin")["status"] == "sourced"
    assert _prov(b, "1892-93", "economy", "leagueAdmissionPence")["status"] == "rule-in-force"
    assert _league(b, "1892-93", "economy")["leagueAdmissionPence"] == 6


def test_sidecar_and_report_carry_the_new_statuses(tmp_path):
    staging, core = _fixture(tmp_path)
    assert eb.main(["--all", "--staging", str(staging), "--core-root", str(core)]) == 0
    side = json.loads((staging / "seasons" / "1893-94" / "economy_provenance.json").read_text(encoding="utf-8"))
    assert side["economy"]["league"]["prizeMoneyPence"]["status"] == "generated"
    assert "L1/L2 fill" in (staging / "ECON-01_REPORT.md").read_text(encoding="utf-8")


def test_every_economy_sidecar_is_read(tmp_path):
    """2026-12-04: rows in economy_R-758.json (not only R-704's file) feed the build."""
    staging, core = _fixture(tmp_path)
    _w(staging / "proposed" / "economy_R-758.json", [
        {"season": "1891-92", "club": "league", "item": "wage-max", "amount": "£4", "per": "week", "sources": ["http://w"]}])
    b = eb.build_all(staging, core)
    prov = _league(b, "1891-92", "contracts")["provenance"]["seasonWageMax"]
    assert prov["status"] == "sourced" and prov["value"] == 80 and prov["sources"] == ["http://w"]


def test_start_and_staged_seasons_are_built_and_inherit(tmp_path):
    """2026-12-04: 1905-06, 1919-20, 1925-26 (start seasons) and any staged season folder are built, each inheriting
    from the season before it; a rule-in-force row for 1925-26 is sourced there."""
    staging, core = _fixture(tmp_path)
    (staging / "seasons" / "1910-11").mkdir(parents=True)
    (staging / "seasons" / "1990-91").mkdir(parents=True)  # outside the pack range: not built
    _w(staging / "proposed" / "economy_R-758.json", [
        {"season": "1925-26", "club": "league", "item": "admission", "amount": "6d", "sources": ["http://a"]}])
    s = eb.seasons(staging)
    assert {"1905-06", "1910-11", "1919-20", "1925-26"} <= set(s) and s.index("1899-1900") < s.index("1905-06") < s.index("1910-11")
    assert "1990-91" not in s
    b = eb.build_all(staging, core)
    adm = _league(b, "1919-20", "economy")["provenance"]["leagueAdmissionPence"]
    # the 1890 6d League minimum stays in force (D65, GATE-GEN) through 1910-11 into 1919-20
    assert adm["status"] == "rule-in-force" and adm["value"] == 6
    assert _league(b, "1925-26", "economy")["provenance"]["leagueAdmissionPence"]["status"] == "sourced"


def test_wage_band_follows_the_builds_country(tmp_path):
    """ECO-BUILD-COUNTRY (D80): a fictional country's band rows are picked for that country's build, not England's."""
    core = tmp_path / "gamedata"

    def band(c, lo, i):
        return {"type": "band", "standing": "top", "country": c, "from": "1961-01-18", "minWeeklyPence": lo, "id": i}
    _w(core / "core" / "recruitment" / "wages.json", [band("england", 10, "e"), band("testland", 20, "t"), band(None, 30, "any")])
    _w(core / "core" / "transfers" / "markets.json", [{"id": "m-e", "default": True, "country": "england"}])
    assert eb.default_country(core) == "england"
    assert eb._wage_band65("top", core)["id"] == "e"  # no country given: the data's default market country
    assert eb._wage_band65("top", core, "testland")["id"] == "t"
    assert eb._wage_band65("top", core, "nowhere")["id"] == "any"  # rows with no country still match
