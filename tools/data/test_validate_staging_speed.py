"""FIX-VSTAGE: validate_staging on the full pack never finished (assign_ids rescanned every number for each new record,
O(n^2) with ~30 000 new records; era_param re-parsed the era events per edition). The fix must not change a result:
the numbering and the errors match the old algorithm on a fixed sample. Run: python -m pytest tools/data/test_validate_staging_speed.py"""
import json
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import assign_ids  # noqa: E402
import staging  # noqa: E402
import validate  # noqa: E402


def _person(i, **k):
    return dict({"id": i, "firstName": "Test", "lastName": "Man", "born": "1860-01-01", "country": "england",
                 "confidence": "unverified", "sources": ["https://example.org/t"]}, **k)


def _sample(tmp: Path) -> Path:
    d = tmp / "staging"
    for f, e in [("clubs.json", []), ("grounds.json", []), ("places.json", []), ("era/events.json", []),
                 ("text/en/history.json", {})]:
        (d / f).parent.mkdir(parents=True, exist_ok=True)
        (d / f).write_text(json.dumps(e), encoding="utf-8")
    (d / "people.json").write_text(json.dumps([_person("test-man-1860"), _person("test-two-1861", born="1861-02-03"),
                                               _person("bad-one-1862", country="nowhere")]), encoding="utf-8")
    return d


def _legacy_numbers(root: Path) -> list[str]:
    """The numbering loop as it was before FIX-VSTAGE (rescans every used number per record)."""
    s = validate.scan(root, ())
    numbers = validate.record_numbers(s)
    out = []
    for pack, kind, low, _where in s.records:
        if (kind, low) in numbers:
            continue
        reg = s.registries[pack][0]
        used = [n for t in reg["ids"].values() for n in t.values()]
        rngs = validate.ranges_of(reg)
        used_last = [u for u in used if rngs[-1][0] <= u <= rngs[-1][1]]
        n = assign_ids.next_number(rngs, max([reg["next"]] + [u + 1 for u in used_last]))
        reg["ids"].setdefault(kind, {})[low] = n
        reg["next"] = n + 1
        numbers[(kind, low)] = n
        out.append(f"{pack} {kind} `{low}` -> {n}")
    return out


def test_numbering_and_errors_match_the_old_algorithm():
    with tempfile.TemporaryDirectory() as t:
        tmp = Path(t)
        errors, plan, root = staging.build(_sample(tmp), validate.DEFAULT_ROOT, tmp / "w")
        assert errors == []
        legacy = _legacy_numbers(root)
        assert len(legacy) == 3
        assert assign_ids.assign(root, write=False, strict=False) == legacy
        errs, _warnings, plan = staging.run(_sample(tmp / "again"))
        assert errs == ["core/people.json[%s] `bad-one-1862`.country: unknown country `nowhere`" % errs[0].split("[")[1].split("]")[0]]
        assert plan["people.json"]["add"] == ["test-man-1860", "test-two-1861", "bad-one-1862"]


def test_staging_may_outgrow_the_core_band_and_shipped_packs_may_not():
    """ARG68-04u: the staged records passed 89 999 numbers; the check's temp copy rolls on, the shipped rule stays."""
    with tempfile.TemporaryDirectory() as t:
        tmp = Path(t)
        errors, _plan, root = staging.build(_sample(tmp), validate.DEFAULT_ROOT, tmp / "w")
        assert errors == []
        path = root / "core" / "ids.json"
        reg = staging.read(path)
        reg["next"] = validate.CORE_BAND[1]  # one number left, three new records
        staging.write(path, reg)
        with staging.staging_numbers(root):
            added = assign_ids.assign(root, write=True, strict=False)
            assert [int(line.rsplit(" ", 1)[1]) for line in added] == [89_999, 90_000, 90_001]
            assert not [e for e in validate.validate(root).errors if "range" in e or "ids.json" in e]
        assert validate.BANDS["core"] == validate.CORE_BAND
        assert any("range" in e for e in validate.validate(root).errors), "outside the block the wide range is an error"
