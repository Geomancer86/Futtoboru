# R-743 research: positions from own Wikipedia articles, 1919-20 and 1925-26 (D61 G2)

Branch `ws/R-R-743`, 2026-12-04. Output: `proposed/positions_R-743.json` (R-735 row shape, 159 rows: 140 for 1919-20, 19 for 1925-26).

## Method
- Missing list by script (pack_gate members, staged squads, core + staging people, no `position` in any `proposed/positions_*.json` or on the person): 780 men in 1919-20, 1547 in 1925-26. Men whose staged sources include their own en.wikipedia article and a full birth: 197 (1919-20), 382 (1925-26).
- Worked the 1919-20 list in order (about 195 articles, all read) and then stopped on the time box. No 1925-26-only man was read; the 19 rows for 1925-26 are men whose article spells also cover that season. Men found by search (no staged article) were not tried.
- Article raw wikitext through the fetch tool, one at a time. Wikidata not used. No site was dead.
- Row only where the infobox or lead prints one position (or two that map to the same group), the article holds the staged club with a year RANGE covering the season (range end year Y covers the season starting Y-1, not Y), the title ties the name, and the birth agrees. Mapping as R-735. Confidence low.

## Rows by season/club
1919-20 (140): ardwick 5, aston-villa 4, barnsley 2, blackburn-rovers 2, blackpool 3, bolton-wanderers 1, bradford-park-avenue 5, bristol-city 3, burnley 4, bury 6, chelsea 2, clapton-orient 3, coventry-city 4, derby-county 1, everton 2, fulham 4, grimsby-town 9, huddersfield-town 2, hull-city 2, leicester-fosse 4, lincoln-city 1, liverpool 2, middlesbrough 2, newcastle-united 5, newton-heath 3, nottingham-forest 7, notts-county 5, oldham-athletic 2, preston-north-end 2, rotherham-county 2, royal-arsenal 2, sheffield-united 6, small-heath 5, south-shields 3, stockport-county 2, sunderland 3, tottenham-hotspur 6, west-bromwich-albion 4, west-ham-united 4, wolverhampton-wanderers 6.
1925-26 (19): liverpool 3, nottingham-forest 2, west-ham-united 2, ardwick, barnsley, bristol-city, bury, clapton-orient, hull-city, notts-county, oldham-athletic, sheffield-united, small-heath, tottenham-hotspur, wolverhampton-wanderers 1 each.

## Skipped (read, not written)
- Defender / midfielder / central defender only: McCracken, Maconnachie, Keenan, Slade, Copeland, Baker, Grimsdell (blank).
- Two positions of different groups: Bowser, Halley, Ducat, Bradshaw (Arsenal), Gibson (Notts), Mann, Papworth, Fletcher (Barnsley), Richmond, Heath (Stockport), Atkin, Wynn, J. Jones, Woodward.
- Birth disagrees: Smelt, H. Chambers, Forshaw, H. Wadsworth, Lawrence, Gough, Waddell, Perry, Edelston, Hodges, Mutch, Lamb, Branston, Hugh Richmond.
- Staged club not covered by the article years: Pagnam (Liverpool ended 1919), Sewell (Burnley then), Hayes (Preston ended 1919).
- No infobox or no position/years: Walter Wadsworth, Speakman, Sheldon, Lucas, Longworth, Seddon.
- Name ties only as Jim/James: Macauley. Infobox and lead disagree on position: Soulsby.
- Not read (stopped): Jimmy Mitton, Nick Hendry (staged birth is a year-only fill), Joe Brough, Teddy King, Harry Howell (cricketer page), Jack Tonner dup check done. Everyone in the 1925-26-only list.

## Gate (pack_gate.measure on a scratch copy with the sidecar)
- 1919-20 men with a position: 0% -> 17.8%.
- 1925-26 men with a position: 0% -> 1.2%.

## Fold (R-743, 2026-12-04)
- `incoming/R-743/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-743.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
