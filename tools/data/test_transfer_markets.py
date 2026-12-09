"""TRF-02 (D73, TRANSFERS_ABROAD 2.1): transfers/markets.json, a country's transfer market by date.
Run: python -m pytest tools/data/test_transfer_markets.py"""
import copy
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import validate  # noqa: E402

ROOT = validate.DEFAULT_ROOT
WHERE = "core/transfers/markets.json"


def load(name: str):
    return json.loads((ROOT / "core" / name).read_text(encoding="utf-8"))


def baselines():
    return [(load("era/baseline.json"), "core/era/baseline.json")]


def errors(rows):
    rep = validate.Report()
    for i, r in enumerate(rows):
        validate.check_record(r, "transfer_market", f"{WHERE}[{i}]", rep, [])
    validate.check_transfer_markets(rows, WHERE, rep, baselines())
    return "\n".join(rep.errors)


def shipped():
    return load("transfers/markets.json")


def by_id(rows):
    return {r["id"]: r for r in rows}


def test_shipped_file_is_listed_and_clean():
    assert "transfers/markets.json" in load("pack.json")["files"]
    assert errors(shipped()) == ""
    rows = by_id(shipped())
    england = rows["market-england-1888"]
    # England's market points at the era parameters TransferFees and WageCap read before TRF-02
    assert england["retainParam"] == "league.retainAndTransfer"
    assert england["feeCapParam"] == "league.transferFeeCap"
    assert england["wageCapParam"] == "league.maxWagePerWeek"
    assert england["eraCompetition"] == "football-league"
    assert (england["feeWeeks"], england["feeSpan"]) == (20, 0.5)
    assert rows["market-argentina-1888"]["amateur"] == "STRICT"
    assert rows["market-argentina-1931"]["system"] == "PASE"
    # TRF-08: no signing-on term before the 1901 cap; £10 to 1961, then no limit; the man's share from 1963
    assert "signingOnMax" not in england and "playerShare" not in england
    assert rows["market-england-1901"]["signingOnMax"] == 10
    assert rows["market-england-1961"]["signingOnMax"] == 0
    assert rows["market-england-1963"]["playerShare"] == 0.05
    # TRF-10: exits closed in state football, Yugoslavia's from 28; the DiMayor outside FIFA to the Pact of Lima
    assert rows["market-soviet-union-1936"]["exitAllowed"] == "NONE"
    assert (rows["market-yugoslavia-1946"]["exitAllowed"], rows["market-yugoslavia-1946"]["exitAge"]) == ("AGE", 28)
    assert rows["market-colombia-1949"]["outsideFifa"] is True and "outsideFifa" not in rows["market-colombia-1955"]
    assert "exitAllowed" not in england  # absent = OPEN
    # ARGD-07: the pase 1965-72, the Nacional's closed window from 1967, Ley 20.160 from 15 Feb 1973
    assert rows["market-argentina-1965"]["system"] == "PASE" and "closedDuring" not in rows["market-argentina-1965"]
    assert rows["market-argentina-1967"]["closedDuring"] == ["argentine-nacional"]
    law = rows["market-argentina-1973"]
    assert (law["from"], law["contractYears"], law["libreBy"], law["libreCompensation"]) == ("1973-02-15", 4, "02-01", 3)
    assert (law["playerShare"], law["playerSharePaidBy"], law["loanMaxMonths"]) == (0.1, "SELLER", 12)
    assert not any(k in england for k in ("closedDuring", "libreBy", "loanMaxMonths", "playerSharePaidBy"))


def test_malformed_rows_are_rejected():
    rows = shipped()
    cases = []

    bad = copy.deepcopy(rows)
    bad[1]["from"] = "1880-01-01"  # England's second row before its first
    cases.append((bad, "is not after the row before it"))

    bad = copy.deepcopy(rows)
    bad[0]["wageCapParam"] = "league.noSuchCap"
    cases.append((bad, "unknown era parameter"))

    bad = copy.deepcopy(rows)
    bad[0]["retainParam"] = "league.transferFeeCap"  # a number, not a flag
    cases.append((bad, "wrong pointer"))

    bad = copy.deepcopy(rows)
    del bad[0]["eraCompetition"]
    cases.append((bad, "needs the competition"))

    bad = copy.deepcopy(rows)
    del by_id(bad)["market-england-1931"]["foreignYears"]
    cases.append((bad, "is given with RESIDENCY"))

    bad = copy.deepcopy(rows)
    by_id(bad)["market-italy-1966"]["foreignQuota"] = 3  # CLOSED takes no quota
    cases.append((bad, "is given with QUOTA"))

    bad = copy.deepcopy(rows)
    by_id(bad)["market-argentina-1888"]["system"] = "PASE"
    cases.append((bad, "strictly amateur body holds no one"))

    bad = copy.deepcopy(rows)
    bad[0]["feeWeeks"] = 0
    cases.append((bad, "must be positive"))

    bad = copy.deepcopy(rows)
    bad[0]["deadline"] = "31 March"
    cases.append((bad, "must be MM-DD"))

    bad = copy.deepcopy(rows)
    by_id(bad)["market-england-1963"]["contractYears"] = 9  # TRF-04: 1 to 5 seasons
    cases.append((bad, "must be from 1 to 5"))

    bad = copy.deepcopy(rows)
    by_id(bad)["market-england-1901"]["signingOnMax"] = -1  # TRF-08
    cases.append((bad, "must not be negative"))

    bad = copy.deepcopy(rows)
    by_id(bad)["market-england-1963"]["playerShare"] = 1.5  # TRF-08: a share, 0-1
    cases.append((bad, "must be from 0 to 1"))

    bad = copy.deepcopy(rows)
    del by_id(bad)["market-yugoslavia-1946"]["exitAge"]  # TRF-10: AGE needs its age
    cases.append((bad, "is given with AGE"))

    bad = copy.deepcopy(rows)
    by_id(bad)["market-soviet-union-1936"]["exitAllowed"] = "SOMETIMES"
    cases.append((bad, "exitAllowed"))

    bad = copy.deepcopy(rows)
    bad[0]["foreignImport"] = "SOMETIMES"
    cases.append((bad, "foreignImport"))

    bad = copy.deepcopy(rows)
    bad[2]["id"] = bad[0]["id"]
    cases.append((bad, "is listed twice"))

    bad = [r for r in copy.deepcopy(rows) if r["country"] != "england"]
    cases.append((bad, "the default market"))

    bad = copy.deepcopy(rows)
    by_id(bad)["market-argentina-1973"]["libreBy"] = "1 Feb"  # ARGD-07: MM-DD
    cases.append((bad, "libreBy"))

    bad = copy.deepcopy(rows)
    by_id(bad)["market-argentina-1973"]["playerSharePaidBy"] = "PLAYER"
    cases.append((bad, "must be BUYER or SELLER"))

    bad = copy.deepcopy(rows)
    by_id(bad)["market-argentina-1973"]["loanMaxMonths"] = 0
    cases.append((bad, "must be at least 1"))

    for data, expected in cases:
        assert expected in errors(data), expected
