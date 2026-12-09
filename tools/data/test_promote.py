"""Tests for promote_staging.py --dry-run (D44, T-02). Run: python -m pytest tools/data"""
import hashlib
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import promote_staging as ps  # noqa: E402
import validate  # noqa: E402

PERSON = {"id": "tiny-man-1865", "firstName": "Tiny", "lastName": "Man", "born": "1865", "country": "england",
          "confidence": "placeholder", "sources": ["https://example.org/p"]}
RESEARCH = """# R-99: tiny research

## Formats and tables
### Tiny League (founded 1889; 2 points a win)
1889-90 (4 clubs): 1 Preston North End 6-0-0 20-2 12 (champions); 2 Tinytown Rovers 3-1-2 9-9 7;
3 Everton 1-2-3 5-10 4; 4 Bolton Wanderers 0-1-5 3-16 1.
Division Two (champions Nobody): 1 Nobody 5-0-0 10-1 10; 2 Somebody 8; 3 Anybody 6

### 1890 Tiny Cup League (champion Burnley)
| Pos | Club | P | W | D | L | GF | GA | Pts |
|---|---|---|---|---|---|---|---|---|
| 1 | Burnley | 6 | 5 | 1 | 0 | 18 | 4 | 11 |
| 2 | Accrington | 6 | 3 | 1 | 2 | 9 | 8 | 7 |
| 3 | Stoke | 6 | 0 | 0 | 6 | 2 | 17 | 0 |
"""


def put(root, rel, data):
    p = root / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(data if isinstance(data, str) else json.dumps(data, indent=2), encoding="utf-8")


@pytest.fixture
def staging(tmp_path):
    d = tmp_path / "staging"
    for f, empty in [("clubs.json", []), ("grounds.json", []), ("places.json", []), ("era/events.json", []),
                     ("text/en/history.json", {})]:
        put(d, f, empty)
    put(d, "people.json", [PERSON])
    put(d, "seasons/1889-90/squads.json", [{"club": "preston-north-end", "players": ["tiny-man-1865"]}])
    put(d, "seasons/1893/squads.json", [])
    put(d, "proposed/officials.json", [{"id": "o1", "person": "tiny-man-1865", "club": "fa", "role": "committee man",
                                        "from": "1890"}])
    put(d, "RESEARCH_R_99.md", RESEARCH)
    return d


def core_digest():
    h = hashlib.sha256()
    for p in sorted((validate.DEFAULT_ROOT / "core").rglob("*")):
        if p.is_file():
            h.update(p.as_posix().encode() + p.read_bytes())
    return h.hexdigest()


def test_dry_run_writes_only_the_report(staging, tmp_path):
    before = core_digest()
    out = tmp_path / "report.md"
    assert ps.main(["--dry-run", "--staging", str(staging), "--out", str(out)]) == 0
    assert core_digest() == before
    text = out.read_text(encoding="utf-8")
    nxt = json.loads((validate.DEFAULT_ROOT / "core" / "ids.json").read_text(encoding="utf-8"))["next"]
    assert f"| person | 1 | {nxt}-{nxt} |" in text
    assert "| `people.json` | 1 | 0 |" in text
    assert "| 1889-90 | 1 | 1 | 1 | 1 | no |" in text  # one squad, under 11, no positions, no ground
    assert "1 name a body in `club`, 1 have a free-text role" in text
    assert "ids ending in `-1865`: 1" in text and "calendar-year seasons (proposal 6): 1 (1893)" in text


def test_competitions_drafted_from_both_table_formats(staging):
    a = ps.analyse(staging, validate.DEFAULT_ROOT)
    drafts = {d["id"]: d for d in a["competitions"]["drafts"]}
    tiny = drafts["tiny-league"]["seasons"]["1889-90"]
    assert tiny["clubs"] == 4 and tiny["champion"] == "preston-north-end"
    assert tiny["unmatched"] == ["Tinytown Rovers"]
    cup = drafts["tiny-cup-league"]["seasons"]["1890"]
    assert cup["champion"] == "burnley" and cup["members"] == ["burnley", "accrington", "stoke"]
    assert any("partial table" in s for s in a["competitions"]["skipped"])  # points-only rows are not parsed
    assert "1889" not in drafts["tiny-league"]["seasons"]  # "(founded 1889...)" is not a season


def test_entry_regex_reads_the_research_row_shapes():
    rows = ["1 Millwall Athletic 16 12 4 0 68-19 28", "2 Derby Midland 19, 11-3-5 41-30 25",
            "Celtic 14-1-3 54-25 29 (champions)", "1 Aston Villa 30 21 5 4 73 38 1.921 47 (champions)",
            "3 1st Scots Guards 16 8 5 3 37-22 21"]
    got = [(m.group("club"), int(m.group("pts"))) for m in map(ps.ENTRY.match, rows)]
    assert got == [("Millwall Athletic", 28), ("Derby Midland", 25), ("Celtic", 29), ("Aston Villa", 47),
                   ("1st Scots Guards", 21)]


def test_refuses_without_dry_run_or_inside_core(staging, tmp_path):
    assert ps.main(["--staging", str(staging), "--out", str(tmp_path / "r.md")]) == 2
    inside = validate.DEFAULT_ROOT / "core" / "report.md"
    assert ps.main(["--dry-run", "--staging", str(staging), "--out", str(inside)]) == 2
    assert not inside.exists()
