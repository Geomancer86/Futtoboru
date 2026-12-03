"""Contact sheet of every doll pose x direction (D-16), one local HTML page, for eyeballing poses.json edits.

    python tools/art/match/poses_sheet.py [out.html]

Default output: G:\\git\\futtoboru-private\\art-prototypes\\poses-contact-sheet.html (outside this repo; not committed).
Each pose is a block: rows = frames, columns = the 8 directions, drawn at 2x with the Preston kit. Standard library only.
"""
import base64
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import match_art as m  # noqa: E402
import match_doll as doll  # noqa: E402

DEFAULT_OUT = Path(r"G:\git\futtoboru-private\art-prototypes\poses-contact-sheet.html")
KIT_SEASON, KIT_CLUB = "1888-89", "preston-north-end"
SCALE = 2


def pose_names() -> list:
    """Every pose in the baker, keyed ones (poses.json) first in file order, then the cyclic formulas."""
    return list(doll.KEYED) + [s for s in doll.FRAMES if s not in doll.KEYED]


def pose_sheet(state: str, kit: dict) -> tuple:
    """(png bytes, width, height): frames down, directions across, one uniform cell."""
    S = m.PPM * SCALE
    geo = [[doll.render(state, f, d, S, {"role": "player"}) for d in range(8)] for f in range(doll.FRAMES[state])]
    rows = [[(f"{state}/{doll.DIRS[d]}/{f}", g) for d, g in enumerate(row)] for f, row in enumerate(geo)]
    lay = m.uniform_layout(f"sheet_{state}", rows)
    cache: dict = {}

    def colour(n, fr, p, x, y):
        c = cache.get(p)
        if c is None:
            c = cache[p] = m.player_colour(p[0], p[1], kit, False, S)
        return c
    return m.png_bytes(lay.w, lay.h, m.paint(lay, colour)), lay.w, lay.h


def build() -> str:
    raw = m.load_kits()[KIT_SEASON][KIT_CLUB]
    kit = m.kit_look(KIT_CLUB, raw)
    blocks = []
    for st in pose_names():
        png, w, h = pose_sheet(st, kit)
        src = "data:image/png;base64," + base64.b64encode(png).decode("ascii")
        src_kind = "keyed (poses.json)" if st in doll.KEYED else "formula (match_doll.py)"
        fps, loop = m.ANIM.get(st, (0, False))
        blocks.append(
            f'<section><h2>{st} <small>{doll.FRAMES[st]} frames, {fps} fps, {"loop" if loop else "once"}; {src_kind}'
            f'</small></h2><div class="dirs">{"".join(f"<span>{d}</span>" for d in doll.DIRS)}</div>'
            f'<img src="{src}" width="{w * 2}" height="{h * 2}" alt="{st}"></section>')
    return ("<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\"><title>Futtoboru doll poses</title><style>"
            "body{background:#e9e2cf;color:#2a2622;font:14px Georgia,serif;margin:16px}"
            "section{display:inline-block;vertical-align:top;background:#f6f1e4;border:1px solid #c9bd9e;"
            "border-radius:6px;padding:8px;margin:0 12px 12px 0}h2{font-size:16px;margin:0 0 4px}"
            "small{font-weight:normal;color:#6b6152}img{image-rendering:pixelated;display:block;background:#5c7842}"
            ".dirs{display:flex;font-size:11px;color:#6b6152}.dirs span{flex:1;text-align:center}"
            "</style></head><body><h1>Doll poses x directions</h1><p>Kit: Preston North End 1888-89, 2x (10 px/m), "
            "shown at 2x again. Rows are frames. Source: tools/art/match/poses.json.</p>"
            + "".join(blocks) + "</body></html>\n")


def main(argv: list) -> int:
    out = Path(argv[0]) if argv else DEFAULT_OUT
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(build(), encoding="utf-8")
    print(f"wrote {out}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
