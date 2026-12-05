# R-748 research: 1898-99 positions via Wikipedia search for men without an own staged article (D61 G2)

Branch `ws/R-R-748`, 2026-12-04. Output: `proposed/positions_R-748.json` (R-740 row shape, season "1898-99"). Method as `RESEARCH_R_740.md` / R-745.

## Method
- Missing men by script (pack_gate members of 1898-99, staged squads, core + staging people, certain dedupe drops removed, no `position` in any `proposed/positions_*.json` incl. R-745 or on the person): 231; 113 of them have no own en.wikipedia article in their staged sources (the search step R-745 did not run).
- For each tried man: en.wikipedia search API (name + footballer, then name + club), then his article. A row only where infobox or lead prints a position, the article holds the staged club with a year RANGE covering 1898-99, the name ties, and the birth agrees (or the staged one is the 1865 placeholder, noted). Mapping as R-740. Confidence low, source = article URL.
- Staged duplicates skipped: Jock Peddie (jack-peddie-1865 is the same man, already has a position), Teddy Parsons (edward-parsons-1865 same).

## Left out (examples)
- Name does not tie: Herrod/Herod Ruddlesdin, Jim/James Iremonger, Johnny/John Harvey, Billy/William Thomson.
- Birth disagrees: Archie Ritchie (1868 vs 1872), Willie Wood (1878 vs 1880), Andrew Gara (other man, Wigan County).
- Defender only, or two positions with no lead choice: Harry Stafford, John Matthias, Don Lees.
- Years not covering 1898-99 or unclear / single year: Ben Hulse, Bob Haworth ("1898?"), Albert Kaye (garbled), Colin McLatchie (debut only), Harry Davis.
- No own article found by search (about 70 men, mostly club-level names: Blackpool 10, Burslem Port Vale 5, Royal Arsenal, Bolton, Wolves, Newcastle, Burnley, Bury, Lincoln, Luton, Barnsley): not found or only a season page / other man.

## Dead
None; en.wikipedia.org answered every fetch.

## Result
- 19 rows (preston 3, notts county 3, everton 3, forest 2, derby 2, newcastle 1, luton 1, burnley 1, wolves 1, sunderland 1, blackburn 1).
- Scratch measure (pack_gate.measure, 1898-99): see the report line below; L1 needs 60. The remaining men mostly have no own article.

## Fold (R-748, 2026-12-04)
- `incoming/R-748/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-748.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
