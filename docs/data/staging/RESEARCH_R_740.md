# R-740 research: 1898-99 positions from the men's own Wikipedia articles (D61 G2)

Branch `ws/R-R-740`, 2026-12-04. Output: `proposed/positions_R-740.json` (R-735 row shape, season "1898-99").

## Method
- Missing men by script (pack_gate members of 1898-99, staged squads, core + staging people, certain dedupe drops removed, no `position` in any `proposed/positions_*.json` or on the person): 487 men.
- Fetched the man's own en.wikipedia article (the staged URL where it is his article), one at a time, ordered by club gap. A row only where the infobox or lead prints a position, the article holds the staged club with a year RANGE covering 1898-99, the name ties and the birth agrees (or the staged birth is the 1865 placeholder, noted).
- Mapping as R-735: full/left/right back to full-back; half back, wing half, centre half to half-back; winger and inside/outside/centre forward to forward; goalkeeper. defender/midfielder/centre-back not written. Where infobox and lead differ the lead wording decides. Confidence low (career-long).
- Notes on rows: Howard Spencer (lead nickname "Prince of Fullbacks", infobox defender); Dan Allsopp (Forest years from the season table); a few rows read from flattened tables (noted in the row).

## Left out (examples)
- Two positions in the infobox with no lead choice: Rowley, Alf Wood (Stoke), Jackson, Veitch (Newcastle), Jack Taylor.
- Defender / centre-back only: Raisbeck (Liverpool), Wilkie, Pheasant, McAllister, Russell.
- Years not covering 1898-99 or unclear: Perkins, T. Robertson (Liverpool), Joe Murphy, Molyneux (Stoke), Farrell (offset table), Thickett and Johnson (Sheffield United), Morren, Almond, Kingsley, A. Jones, Nock, Cleghorn, Hugh Morgan, Fred Geary, Chambers, Evans.
- Birth disagrees with staged: Muir, Kirwan (Everton), Tait, Sandy Brown (Preston), Ferguson and Raisbeck (Sunderland), Shanks (Derby).
- Two staged men share the name at one club: Staley (Derby), Rab Howell (Liverpool).
- Article gives no position in lead/infobox, or no years: Leigh, Higgins, Fleming, Lorenzo Evans, Montgomery.
- Staged source is a season or championship page (not his article): not searched in this time box.

## Dead
None; en.wikipedia.org answered every fetch.

## Result
- 168 rows (stoke 15, newcastle 13, port vale 13, aston villa 11, liverpool 10, forest 9, ardwick 9 [club later Manchester City, article lists Manchester City], small heath 9, glossop 8, new brighton tower 7, west brom 6, burnley 6, newton heath 6, derby 5, and fewer elsewhere).
- Staged clubs royal-arsenal and ardwick are matched to Woolwich Arsenal and Manchester City article rows (same club, later name); Glossop to Glossop North End.
- Scratch measure (pack_gate.measure, 1898-99): men with a position 0% to 33.1% (168 of 507); L1 needs 60. About 320 men remain: no own article in staging (staged source is a season or championship page), or unfetched in the time box.

## Fold (R-740, 2026-12-04)
- `incoming/R-740/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-740.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
