# R-750 research: positions for 1919-20 men without a staged article (D61 G2)

Branch `ws/R-R-750`, 2026-12-04. Output: `proposed/positions_R-750.json` (51 rows, season 1919-20, R-743 row shape).

## Method
- Missing list by script: 1919-20 staged squad men (core + staging people), certain dedupe drops removed, no `position` in any `proposed/positions_*.json` or on the person, no shared name at one club, no own en.wikipedia article staged (those were R-743's list): 465 men, 287 with a full staged birth.
- Search by the en.wikipedia search API (name + club + footballer), the lead section wikitext of the top two hits read in the same request (fetch tool, one request at a time). Disambiguation hits followed to the entry naming the staged club. Wikidata not used. No site dead.
- Row only where the infobox prints a position (or two that map to one group), the article holds the staged club with a year RANGE covering 1919-20 (range end Y covers season Y-1 only), the title ties the name and the birth agrees. Mapping as R-743. Confidence low.

## Rows by club (51)
west-ham-united 1, ardwick 1, aston-villa 2, royal-arsenal 3, coventry-city 1, rotherham-county 1, nottingham-forest 2, south-shields 1, derby-county 3, preston-north-end 1, blackburn-rovers 1, sheffield-wednesday 1, newton-heath 2, blackpool 2, small-heath 1, fulham 1, bristol-city 2, stoke 1, bolton-wanderers 1, burnley 2, chelsea 4, sunderland 2, west-bromwich-albion 1, everton 4, bury 3, grimsby-town 3, tottenham-hotspur 3, clapton-orient 1.
Notes: Fred Howe's article gives birth year 1895 only (staged 1895-01-01 fill); Billy Clarkson's Burnley range has a blank start and ends 1920.

## Read, not written
- Two position groups: Storer, M. O'Brien, McIntyre, Flint, Barrass.
- Defender only: J. Blair, Bagshaw, Kissock, Fairhurst.
- Birth disagrees: Whittingham (1888), Dawson (1889-12-04), Pocock (1894 v staged 1884), Holford (22 Feb v 28 Jan).
- No years for the club: F. Morris (WBA). Name only as Joseph: Hodkinson. No infobox position: Owen Marshall. No own article found by search: Cragg, Jaques.

## Where I stopped
About 70 searches in the time box, 51 rows. Order was famous names first, so the rest of the list (about 410 men, 230 with a full birth) has a lower hit rate and is untried: continue from the list rebuilt by script (same filter, minus `positions_R-750.json`), clubs not yet touched: Leicester Fosse, Lincoln City, Port Vale, Hull City, Stockport, Huddersfield, Oldham, Middlesbrough, Bradford City, Bradford PA, Newcastle, Liverpool, Barnsley, West Ham beyond Puddefoot, Wolves, and the men without a full birth.

## Gate (pack_gate.measure on a scratch copy with the sidecar)
- 1919-20 men with a position: 19.9% -> 26.4% (origin/research at fetch time already read 19.9%).

## Fold (R-750, 2026-12-04)
- `incoming/R-750/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-750.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
