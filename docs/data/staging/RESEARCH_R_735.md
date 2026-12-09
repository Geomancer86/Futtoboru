# R-735 research: positions from the men's own Wikipedia articles (D61 G2)

Branch `ws/R-R-735`, 2026-12-04. Output: `proposed/positions_R-735.json` (R-723 row shape, 109 rows).

## Method
- Missing men by script (pack_gate member clubs, staged 1892-93 and 1893-94 squads, core + staging people, certain dedupe drops removed, no `position` in any `proposed/positions_*.json` or on the person): 428 men-seasons, ordered Ardwick, Lincoln, Newton Heath, Small Heath, Burnley first.
- Fetched the man's own en.wikipedia article for the ~175 whose staged sources hold one (the staged URL, when it is his article). A row only where the infobox or lead prints a position, the article holds the staged club with years covering the season, the name ties, and the birth agrees (or the staged birth is the 1865 placeholder; 11 rows, noted). A single printed year (Arsenal 1893, Walsall 1893, Bootle 1892, Villa 1892) was read as that season's start year and is noted where used.
- Mapping: full-back/left back/right back to full-back; centre/wing/left half, half back to half-back; winger, outside right/left, inside forward, centre forward, striker, forward to forward; goalkeeper. defender, midfielder, centre-back not written. Where infobox and lead differ the lead wording decides (Crabtree wing-half, Staley and R. S. Jones full-back, Howell the infobox centre half). Confidence low (career-long).

## Left out (examples)
- Two positions in the infobox with no lead choice: Walton, Wharton, Wigmore, Bob Brown, Longden, Boyle.
- Defender/midfielder only: Weir, Dyer, Leach, Drummond, Gardiner, Grewer, Groves, Jeffrey, Crawford, Hill (SU), P. Gordon.
- Years missing or not the staged season: Lambie, Gresham, Mathieson, Henrys, Kinloch, Cassidy, Tannahill, McAvoy, Hughes (Ironopolis), Roberts (Crewe, birth 1865 v staged 1866-08-06), Maxwell (birth 1869 v 1870), Thickett (1872 v 1873), Hendry, McLintock, Porteous (R-723), Campbell and Skea (Villa), Darroch, Glen, Pennington, Gamble.
- Same-name pair: Fred Davies / Frederick H. Davies (Sheffield United).
- Articles read with a position only in the body (J. Henderson at Arsenal, Bryan) were not used.
- About 250 men have no own article in staging; not searched in this time box.

## Dead
None hit; en.wikipedia.org answered every fetch (disambiguation pages for Hollis and D. McLean were followed to the footballer's article or left out).

## Result (scratch copy, pack_gate.measure)
G2 positions 1892-93: 52.5% to 66.8%; 1893-94: 56.5% to 65.8% (L1 needs 60).

## Fold (R-735, 2026-12-04)
- `incoming/R-735/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-735.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
