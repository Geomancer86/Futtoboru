"""START65-06: economy_build.py 1965-66 opening money. Run: python -m pytest tools/data/test_economy_1965.py"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import economy_build as eb  # noqa: E402


def _live():
    return eb.build_1965()


def test_129_clubs_positive_balance_and_wage_in_band():
    rows = _live()
    strength = json.loads((eb.STAGING / "proposed" / "club_strength_1965-66.json").read_text(encoding="utf-8"))["clubs"]
    assert [r["club"] for r in rows] == [c["club"] for c in strength] and len(rows) == 129
    for r in rows:
        assert r["balance"] > 0 and r["wageBill"] > 0
        b = r["contractBand"]
        weekly = r["wageBill"] / eb.PAID_SQUAD / 52 * 240
        assert b["minWeeklyPence"] * 0.9 <= weekly <= b["maxWeeklyPence"] * 1.1


def test_band_monotone():
    rows = _live()
    for f in ("wageBill", "balance"):
        mean = {b: sum(r[f] for r in rows if r["band"] == b) / sum(1 for r in rows if r["band"] == b) for b in (1, 2, 3, 4)}
        assert mean[1] > mean[2] > mean[3] > mean[4], f
    assert min(r["wageBill"] for r in rows if r["band"] == 1) > max(r["wageBill"] for r in rows if r["band"] == 4)


def _fake(tmp_path, rp31=None):
    st, core = tmp_path / "staging", tmp_path / "gamedata"
    (st / "proposed").mkdir(parents=True)
    (core / "core" / "recruitment").mkdir(parents=True)
    (st / "proposed" / "club_strength_1965-66.json").write_text(json.dumps({"clubs": [
        {"club": "aaa", "percentile_world": 90.0}, {"club": "bbb", "percentile_world": 10.0}]}), encoding="utf-8")
    bands = [{"id": f"band-{s}-1961", "type": "band", "from": "1961-01-18", "standing": s, "minWeeklyPence": lo, "maxWeeklyPence": hi}
             for s, lo, hi in (("leading", 6000, 24000), ("middling", 4320, 10800), ("small", 2880, 6000))]
    (core / "core" / "recruitment" / "wages.json").write_text(json.dumps(bands), encoding="utf-8")
    if rp31 is not None:
        (st / "proposed" / eb.RP31).write_text(json.dumps(rp31), encoding="utf-8")
    return st, core


def test_sourced_override_wins_and_idempotent(tmp_path):
    st, core = _fake(tmp_path, [{"club": "aaa", "balance": 12345, "sources": ["RP-31 x"]}])
    rows = eb.build_1965(st, core, write=True)
    a = next(r for r in rows if r["club"] == "aaa")
    assert a["balance"] == 12345 and a["balanceSource"]["kind"] == "sourced" and a["wageBillSource"]["kind"] == "generated"
    first = (st / "proposed" / eb.SETUP65_06).read_text(encoding="utf-8")
    eb.build_1965(st, core, write=True)
    assert (st / "proposed" / eb.SETUP65_06).read_text(encoding="utf-8") == first
    assert rows[0]["wageBill"] > rows[1]["wageBill"]


def test_earlier_season_output_unchanged(tmp_path):
    built = eb.build_all()
    before = json.dumps(built["1893-94"], sort_keys=True)
    eb.build_1965()
    assert json.dumps(eb.build_all()["1893-94"], sort_keys=True) == before


# ---------------------------------------------------------------------------------------------------------------------
# START65-16: the generated 1965-66 money against the RP-31 anchors (Chester Report 1968; every anchor `unverified`).
# Tolerance 25%. Per division: anchor | model before the re-band | model after.
#   wage per player per year (anchor = 1964 all-players average earnings, NOT inflated to 1965-66; model = wage bill / 22):
#     Eng D1 2,000 | 2,569 (+28%, out) | 2,158 (+8%)      Eng D2 1,560 | 1,727 (+11%) | unchanged
#     Eng D3 1,386 | 1,267 (-9%)  | unchanged              Eng D4 1,203 | 959 (-20%) | unchanged
#   balance (anchors are 1963-64..1965-66 sums and the accumulated position at 1966; the model balance is cash, never < 0):
#     Eng D1 accumulated +1.7m | total 1.97m (+16%) | 1.92m (+13%)
#     Eng D2/D3/D4 accumulated -140k/-260k/-518k, so no positive balance matches; set so the mean balance is at most a quarter of
#       a year's income per club (D2 76k, D3 38k, D4 29k): 68.6k/44.7k/26.4k (90%/116%/92% of income, out) -> 17.8k/8.9k/6.6k
#     Scot D1: no accumulated anchor; income 883k over 14 clubs = 63k a club; at most half of it: 68.2k (out) -> 28.6k
#     Scot D2: receipts 179k over 15 clubs = 11.9k a club; at most a quarter: 39.1k (out) -> 2.9k
#   Scotland wages: only an expense anchor (D2 expenses 275k / 15 = 18.3k a club, no wage split): wage bill at most 75% of it
#     (Scot D2 24.6k, out -> 12.3k; Scot D1 has no expense figure, model 37.6k = 60% of its income, kept). Scottish pay "up to 5 pounds
#     a week" is late 1960s and part-time: not used as a 1965 value.
#   Gaps: the model has no gate income, so the attendance and admission anchors (27.2m, average gates, prices) are not checked;
#     anchors dated 1966-67/1967 (pools, break-even gates) are context, not 1965-66 values.
# ---------------------------------------------------------------------------------------------------------------------
TOL = 0.25
ANCH = eb.STAGING / "proposed" / eb.RP31


def _anchors():
    return json.loads(ANCH.read_text(encoding="utf-8"))["anchors"]


def _num(s):
    return float(s.replace(",", ""))


def _pick(country, fact):
    hit = [a for a in _anchors() if a["country"] == country and a["fact"] == fact]
    assert len(hit) == 1, fact
    return hit[0]["value"]


def _by_league():
    lg = {c["club"]: c["league"] for c in json.loads(
        (eb.STAGING / "proposed" / "club_strength_1965-66.json").read_text(encoding="utf-8"))["clubs"]}
    out = {}
    for r in _live():
        out.setdefault(lg[r["club"]], []).append(r)
    return out


# ECO65-ANCHOR (WS PM): Divisions 2-4 are priced per squad like the Everton-anchored Division 1, so their bill / 22 no longer
# reads as Chester's per-man earnings (ECO65-ANCHOR re-pin: D2 36,795 -> 59,809, D3 30,446 -> 49,500, D4 22,921 -> 37,279).
# ECO65-ANCHOR2 (WS PM): Division 4 is anchored on the Chester Report's Fourth Division wage bill 1963-66 (para 164: 2,400,000
# / 3 seasons / 24 clubs = 33,333 a club-year) and Divisions 2-3 keep their log position between Div 1 (Everton) and Div 4.
# Re-pinned old -> new mean bill (the bottom anchor replaces the one-share fit): D2 59,809 -> 57,555, D3 49,500 -> 46,254,
# D4 37,279 -> 33,325 (D1 76,577 unchanged). Chester's 1.28 (Div 1 : Div 2 earnings 2,000 / 1,560, 1964) is now a CHECK
# within 0.15 (actual 1.33), not a target; the D2 : D3 step stays within TOL of Chester's (the D4 step yields to the anchor).
def test_wage_shape_follows_chester_earnings():
    by = _by_league()
    mean = {d: sum(r["wageBill"] for r in by[f"England Division {d}"]) / len(by[f"England Division {d}"]) for d in (1, 2, 3, 4)}
    earn = {d: _num(_pick("England", f"average annual earnings, all League players, Division {d}")) for d in (1, 2, 3, 4)}
    ratio = mean[1] / mean[2]
    assert abs(ratio - earn[1] / earn[2]) <= 0.15, (round(ratio, 3), mean)
    assert abs(mean[4] / eb.CHESTER_D4_MEAN - 1) <= 0.01, mean
    assert abs((mean[3] / mean[2]) / (earn[3] / earn[2]) - 1) <= TOL, mean
    assert mean[1] > mean[2] > mean[3] > mean[4]
    for d in (2, 3, 4):
        # ECO65-PH2: Port Vale's printed 1964-65 wages are sourced, the rest of Division 4 is scaled around them
        assert all("everton accounts" in r["wageBillSource"]["note"] and "33,333" in r["wageBillSource"]["note"]
                   and "1.28" in r["wageBillSource"]["note"]
                   and r["wageBillSource"]["confidence"] == "placeholder" for r in by[f"England Division {d}"]
                   if r["club"] != "burslem-port-vale")


# ECO65-PH2 (D79): Port Vale (Division 4 in 1965-66) printed its accounts (RP-31d): its bill is the 1964-65 players' wages
# 41,092 (sourced, the year before the start like Everton's; was 29,100 generated). The 1965-66 line 54,552 sits above every
# band-1 club (min 46,800), so it is noted, not used. The other 23 Div 4 bills take x0.985 so the mean stays on Chester's 33,333.
def test_port_vale_on_its_printed_accounts():
    rows = _by_league()["England Division 4"]
    pv = next(r for r in rows if r["club"] == "burslem-port-vale")
    assert pv["wageBill"] == 41092 and pv["wageBillSource"]["kind"] == "sourced"
    assert "54,552" in pv["wageBillSource"]["note"]
    assert abs(sum(r["wageBill"] for r in rows) / len(rows) / eb.CHESTER_D4_MEAN - 1) <= 0.01


# ECO65-PH2 (D79): members' money per club (squad `subscriptions`). Everton = its printed 1964-65 season-ticket sales 78,572
# (sourced); Div 1 = 1.025 x the wage bill, Div 4 = Port Vale's 1964-65 gates 24,117 x Everton's season tickets : League gates
# 0.585 / its wages 41,092 = 0.343 x the bill, Divs 2-3 and Scotland between at their log position. Was 500 pounds for every
# League club (the economy.json row, now only a fallback). Exeter adds its printed lottery 23,000 + Supporters Club 461.
def test_members_money_between_two_anchors():
    by = _by_league()
    ev = next(r for r in by["England Division 1"] if r["club"] == "everton")
    assert ev["subscriptions"] == 78572 and ev["subscriptionsSource"]["kind"] == "sourced"
    mean = {d: sum(r["subscriptions"] for r in by[f"England Division {d}"]) / len(by[f"England Division {d}"]) for d in (1, 2, 3, 4)}
    assert mean[1] > mean[2] > mean[3] > mean[4] > 500
    pv = next(r for r in by["England Division 4"] if r["club"] == "burslem-port-vale")
    assert pv["subscriptions"] == 14100 and pv["subscriptionsSource"]["confidence"] == "placeholder"
    ex = next(r for r in by["England Division 3"] if r["club"] == "exeter-city")
    assert "23,000" in ex["subscriptionsSource"]["note"] and ex["subscriptions"] > 23461
    for rows in by.values():
        for r in rows:
            assert r["subscriptions"] > 0 and r["subscriptionsSource"]["note"]


# ECO65-ANCHOR (D79): Division 1 is centred on Everton's 1964-65 accounts (RP-31c, Liverpool Echo 6 Jul 1965): Everton's own
# bill is the printed players' wages line 76,687 (sourced); the other 21 take the share that brings Everton's formula figure to
# it. Re-pinned: Div 1 mean bill 48,168 -> 76,577 (per man over the model's 22: 2,189 -> 3,481, +74% on Chester's all-players
# 2,000, so the Chester check stays for D2-D4 only; over Everton's 27-man squad the line is 2,840 a man, +6% on Chester's
# first-team 2,680). Opening balance: no printed cash, so Everton = 0.25 of its printed income 286,338 = 71,600 (estimate) and the
# division scales with it: Div 1 mean balance 89,250 -> 67,141, total 1.92m -> 1.48m (-13% on the 1.7m accumulated anchor).
def test_division_one_centred_on_everton_accounts():
    rows = _by_league()["England Division 1"]
    ev = next(r for r in rows if r["club"] == "everton")
    assert ev["wageBill"] == 76687 and ev["wageBillSource"]["kind"] == "sourced"
    assert ev["balance"] == 71600 and ev["balanceSource"]["kind"] == "estimate"
    mean = sum(r["wageBill"] for r in rows) / len(rows)
    assert abs(mean / 76687 - 1) <= TOL, mean
    for r in rows:
        if r["club"] != "everton":
            assert r["wageBillSource"]["confidence"] == "placeholder" and "everton accounts" in r["wageBillSource"]["note"]
            assert "everton accounts" in r["balanceSource"]["note"]


def test_anchor_absent_leaves_generated_formula(tmp_path):
    st, core = _fake(tmp_path)
    rows = eb.build_1965(st, core)
    assert all(r["wageBillSource"]["kind"] == "generated" and "note" not in r["wageBillSource"] for r in rows)


def _income_per_club(div, clubs):
    v = _pick("England", f"Football League clubs gross profit/loss, Division {div}")
    return _num(v.split("income ")[1].split(";")[0]) / 3 / clubs


def test_balance_against_accumulated_position_and_income():
    by = _by_league()
    d1 = sum(r["balance"] for r in by["England Division 1"])
    assert abs(d1 / 1_700_000 - 1) <= TOL, d1  # Div 1 accumulated surplus "nearly 1.7 million"
    for d, clubs in ((2, 22), (3, 24), (4, 24)):  # accumulated positions are losses: the game balance is positive and small
        rows = by[f"England Division {d}"]
        assert sum(r["balance"] for r in rows) / len(rows) <= 0.25 * _income_per_club(d, clubs)


def test_scotland_against_receipts_and_expenses():
    by = _by_league()
    d1 = by["Scotland Division 1"]
    income = (638_000 + 84_000 + 161_000) / 14  # match+misc receipts, transfers, supporters' income over the anchor's 14 clubs
    assert sum(r["balance"] for r in d1) / len(d1) <= 0.5 * income
    d2 = by["Scotland Division 2"]
    assert sum(r["balance"] for r in d2) / len(d2) <= 0.25 * 179_000 / 15
    assert sum(r["wageBill"] for r in d2) / len(d2) <= 0.75 * 275_000 / 15


def test_every_league_row_positive_and_build_is_deterministic():
    for rows in _by_league().values():
        assert all(r["balance"] > 0 and r["wageBill"] > 0 for r in rows)
    assert json.dumps(_live(), sort_keys=True) == json.dumps(_live(), sort_keys=True)


# ECO65-PH3 (RP-31e, unverified): Exeter City (Division 3) 'had to guarantee the Czech side' Slovan Bratislava 650 pounds at a
# floodlit friendly (Grecian Archive, report of 6 Dec 1965). Squad `foreignGuarantee` (shillings): Exeter 13,000 (sourced), a Div 3
# club the same, other divisions scaled by their mean wage bill over Division 3's (placeholder estimates).
def test_foreign_guarantee_anchored_on_exeter():
    by = _by_league()
    ex = next(r for r in by["England Division 3"] if r["club"] == "exeter-city")
    assert ex["foreignGuarantee"] == 13000 and ex["foreignGuaranteeSource"]["kind"] == "sourced"
    assert "650" in ex["foreignGuaranteeSource"]["note"] and "Grecian Archive" in ex["foreignGuaranteeSource"]["sources"][0]
    mean = {d: sum(r["foreignGuarantee"] for r in by[f"England Division {d}"]) / len(by[f"England Division {d}"]) for d in (1, 2, 3, 4)}
    assert mean[1] > mean[2] > mean[3] > mean[4] > 0 and mean[3] == 13000
    for rows in by.values():
        for r in rows:
            assert r["foreignGuarantee"] > 0 and r["foreignGuarantee"] % 20 == 0
            if r["club"] != "exeter-city":
                assert r["foreignGuaranteeSource"]["confidence"] == "placeholder" and "D30" in r["foreignGuaranteeSource"]["note"]
