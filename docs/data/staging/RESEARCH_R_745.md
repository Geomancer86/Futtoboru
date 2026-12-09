# R-745 research: more 1898-99 positions from the men's own Wikipedia articles (D61 G2)

Branch `ws/R-R-745`, 2026-12-04. Output: `proposed/positions_R-745.json` (R-740 row shape, season "1898-99"). Method as `RESEARCH_R_740.md`.

## Method
- Missing men by script (pack_gate members of 1898-99, staged squads, core + staging people, certain dedupe drops removed, no `position` in any `proposed/positions_*.json` or on the person): 319 men after R-740.
- Batch 1: the men whose staged sources include their own en.wikipedia article (R-740's left-out names not refetched). Batch 2: a few of the men without one, tried by exact title.
- One en.wikipedia article at a time. A row only where the infobox or lead prints a position, the article holds the staged club with a year RANGE covering 1898-99 (a range ending in Y covers the season starting Y-1 only), the name ties, and the birth agrees with the staged one (or the staged birth is the 1865 placeholder, noted in the row).
- Mapping as R-740: full/left/right back to full-back; half back, wing half, centre half to half-back; winger, inside/outside/centre forward to forward; goalkeeper. defender/midfielder not written. Where the infobox prints two positions both map to the same line, or the lead picks one, a row is written; otherwise left out.
- Confidence low (career-long). Source = article URL.

## Left out (examples)
- Defender or midfielder only: Wilkes, Bowman, Scott (Blackpool), Stirzaker, Munro.
- Two positions with no lead choice: Goodall (Derby), Bob Brown, Keech, Jimmy Brown (Fosse), Erentz, Spence, Wigmore, McMillan (Lincoln), Hemmingfield, Perry (Burton).
- Club years not covering 1898-99, single year, or not attached to a club in the infobox: Jack Bell, Linacre, Whitehead, Atterbury, Allan (Loughborough), Hunt, Pratt, Dunlop, Layton, Bailey, Leeming, Ross (Bury), Howlett, Scott (Gainsborough), Pyle, Hartley, Cunningham, Lee, Bryant, Somerville, Hedley.
- Birth disagrees with staged: Bill Raisbeck, Boyd, Fitchett, Barlow, Black (day), Perry (WBA), Nidd.
- Wrong or missing page: Layton (Sheffield Wednesday, NASCAR page), McMillan (Leicester, 404), Foulke, Hugh Dunn, Cowan (Villa years missing).

## Dead
None; en.wikipedia.org answered every fetch (404 for guessed titles only).

## Result
- 88 rows (burton-swifts 9, grimsby 6, darwen 6, derby 5, barnsley 5, lincoln 5, small heath 4, gainsborough 4, luton 4, sheffield united 3, new brighton tower 3, walsall 3, and 1-2 at 21 other clubs).
- Scratch measure (pack_gate.measure, 1898-99): men with a position 33.1% to 50.5%; L1 needs 60. About 50 more rows needed.
- Not reached: the ~110 men without their own article in staging (staged source is a season page, club list or a numbered site page); direct-title guesses mostly 404 or hit disambiguation pages, so they need a search step.

## Fold (R-745, 2026-12-04)
- `incoming/R-745/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-745.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
