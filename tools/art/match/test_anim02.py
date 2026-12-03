"""ANIM-02 frames: keeper appeal and trap, the trainer kneeling by a downed man. Run: python -m pytest tools/art"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import match_art as m  # noqa: E402
import match_doll as doll  # noqa: E402


def test_anim02_frames_are_baked():
    index = json.loads((m.OUT_DIR / "index.json").read_text(encoding="utf-8"))
    anims = {n: a for lay in index["layouts"].values() for n, a in lay["animations"].items()}
    assert anims["keeper/appeal"]["frames"] == 3 and anims["keeper/trap"]["frames"] == 3
    assert anims["trainer/attend"]["frames"] == 3 and anims["trainer/attend"]["dirs"] == 8
    assert anims["umpire-a/flag"]["frames"] == 2 and anims["referee/signal"]["frames"] == 2


def test_kneeling_is_lower_than_standing():
    look = {"role": "trainer"}
    stand = doll.render("idle", 0, 2, 10, look).bbox()
    kneel = doll.render("attend", 1, 2, 10, look).bbox()
    assert (kneel[3] - kneel[1]) < (stand[3] - stand[1])
