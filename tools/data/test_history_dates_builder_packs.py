"""FIX-ARG67R-C: the builder-built packs (season-1965-66, season-1965, season-1967) date every club paragraph and hook,
so a 1965/1967 career shows no later history (the REV88-02 rule: date = the latest year the text mentions)."""
import json
import sys
from pathlib import Path

import pytest

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import build_start_pack as bsp  # noqa: E402
import validate  # noqa: E402


def test_text_date_is_the_latest_year_mentioned():
    assert bsp.text_date("Founded in 1912, champions in 1953 and 1989-90.") == "1990-06-30"
    assert bsp.text_date("The 1923-26 run, then 1932.") == "1932-12-31"
    assert bsp.text_date("A railway club of Caballito.") == "1888-01-01"


@pytest.mark.parametrize("pack", ["season-1965-66", "season-1965", "season-1967"])
@pytest.mark.parametrize("lang", ["en", "es"])
def test_every_club_paragraph_and_hook_has_a_date(pack, lang):
    path = validate.DEFAULT_ROOT / pack / "text" / lang / "history.json"
    clubs = json.loads(path.read_text(encoding="utf-8")).get("club", {})
    assert clubs
    for rid, e in clubs.items():
        assert len(e.get("historyFrom", [])) == len(e["history"]), f"{pack}/{lang} {rid}: a paragraph has no date"
        assert e.get("hookFrom"), f"{pack}/{lang} {rid}: the hook has no date"
    late = clubs.get("club-deportivo-maipu")
    if late:  # the 2021 hook shows from 2021, never in 1967
        assert late["hookFrom"] > "1967-12-31"
