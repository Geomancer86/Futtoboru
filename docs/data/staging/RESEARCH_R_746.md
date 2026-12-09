# R-746 research: positions from own Wikipedia articles, 1925-26 (D61 G2)

Branch `ws/R-R-746`, 2026-12-04. Output: `proposed/positions_R-746.json` (R-735 row shape). In progress; see the end of this file for the final counts.

## Method
- List by script (pack_gate members of 1925-26, staged squads, core + staging people, certain dedupe drops removed, no `position` on the person or in any `proposed/positions_*.json`): 1426 men; 464 whose staged sources include a Wikipedia page and a full birth; 393 whose source page is a person page that ties the name (cup-final and club pages dropped); names two staged men share at a club removed.
- Worked that list in order, one raw-wikitext article at a time through the fetch tool. Wikidata not used. No site was dead.
- Row only where the infobox or lead prints one position (or several that map to one group), the article holds the staged club with a year RANGE covering 1925-26 (range ending 1926 covers it), the name ties and the birth agrees. Mapping as R-735. Confidence low.

## Result (stopped on the time box after 109 of the 393 articles, list order)
- 89 rows for 1925-26: everton 12, sunderland 11, newcastle-united 11, small-heath 8, bury 7, chelsea 6, blackburn-rovers 5, leicester-fosse 5, derby-county 4, bolton-wanderers 3, leeds-united 3, notts-county 3, west-ham-united 2, sheffield-wednesday 2, and 1 each royal-arsenal, sheffield-united, newton-heath, west-bromwich-albion, tottenham-hotspur, cardiff-city, burnley.
- Read and not written: two positions of different groups (S. Wadsworth, Mann, Dowsey, Dixon, Pratt, Brown (Chelsea, no position field)); defender / central defender only (W. Adams, Reed, Carrigan, Hart, Baker); no years range (Nuttall); birth or infobox/lead birth inconsistent (Kerr, Lucas); no infobox position (Lucas); R-743 skips not retried (Longworth, Chambers, Forshaw, Seddon, Grimsdell).
- Not read (about 285 left): list index 109 onward (wolverhampton-wanderers, swansea-town, oldham-athletic ... to queens-park-rangers). The by-search part was not tried.
- Gate (pack_gate.measure on a scratch copy of staging): 1925-26 men with a position 7.6% -> 13.3%.

## Fold (R-746, 2026-12-04)
- `incoming/R-746/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-746.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
