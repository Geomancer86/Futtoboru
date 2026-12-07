"""FIX-START65-PEOPLE: the START65 fill tools converge in any order, and a generated chairman depends on his club alone."""
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fill_start65_people as fp  # noqa: E402
import fill_start65_squads as fs  # noqa: E402
import staging as st  # noqa: E402

STG = fp.STAGING


def _copy(tmp: Path) -> Path:
    dst = tmp / "staging"
    for rel in ("people.json", "clubs.json", "seasons/1965-66/season.json", "seasons/1965-66/squads.json"):
        (dst / rel).parent.mkdir(parents=True, exist_ok=True)
        shutil.copy(STG / rel, dst / rel)
    shutil.copytree(STG / "proposed", dst / "proposed")
    return dst


def _state(dst: Path):
    return tuple((dst / r).read_bytes() for r in ("people.json", "proposed/" + fp.SETUP, "seasons/1965-66/squads.json"))


def _squads(dst):
    fs.fill(staging=dst)


def _people(dst):
    fp.build(staging=dst)


def _converge(tmp, order):
    dst = _copy(tmp)
    for step in order:
        step(dst)
    first = _state(dst)
    for step in order:
        step(dst)
    assert _state(dst) == first, "a second round changed something"
    return first


def test_canonical_writer_sorted_lf_trailing_newline(tmp_path):
    p = tmp_path / "people.json"
    st.write_people(p, [{"id": "b"}, {"id": "a"}])
    raw = p.read_bytes()
    assert raw.endswith(b"}\n]\n") and b"\r" not in raw and raw.index(b'"a"') < raw.index(b'"b"')


def test_either_order_converges_and_people_tool_is_stable(tmp_path):
    a = _converge(tmp_path / "a", (_squads, _people))
    b = _converge(tmp_path / "b", (_people, _squads))
    # the chairmen/managers do not depend on which tool ran first
    assert a[1] == b[1]
    dst = _copy(tmp_path / "c")
    _people(dst)
    once = _state(dst)
    _people(dst)
    assert _state(dst) == once


def test_generated_chairman_depends_on_club_only(tmp_path):
    dst = _copy(tmp_path)
    before = fp.build(staging=dst, write=False)
    # reverse the people file and drop half the unrelated people: the setup must not move
    import json
    people = json.loads((dst / "people.json").read_text(encoding="utf-8"))
    keep = [p for i, p in enumerate(reversed(people)) if i % 2 == 0 or fp.TAG in str(p.get("notes", ""))]
    (dst / "people.json").write_text(json.dumps(keep), encoding="utf-8")
    after = fp.build(staging=dst, write=False)
    for c, r in before.items():
        if r["chairmanSource"]["kind"] == "generated":
            assert after[c]["chairman"] == r["chairman"], c
