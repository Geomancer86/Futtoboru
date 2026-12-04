# R-753 research: 1919-20 positions by search, untried clubs first (D61 G2)

Branch `ws/R-R-753`, 2026-12-04. Output: `proposed/positions_R-753.json` (44 rows, season 1919-20, R-743 row shape, confidence low).

## Method
- R-750 was not folded yet; its rows were read from `origin/ws/R-R-750` and counted as done.
- List by script: 1919-20 squad men (pack_gate members), no `position` in any `proposed/positions_*.json` (plus R-750), certain dedupe drops removed, names two staged men share at one club removed, men whose staged sources hold their own article removed: 430 men, 220 with a full staged birth. Sorted untried clubs first (Leicester, Lincoln, Port Vale, Hull, Stockport, Huddersfield, Oldham, Middlesbrough, both Bradford, Newcastle, Liverpool, Barnsley, Wolves), then Ardwick, Arsenal, Blackburn, South Shields, Fulham, Newton Heath.
- en.wikipedia search API (name + club + footballer), lead section of the top two hits in one request, one request at a time (about 60 searches). No Wikidata. No site dead.
- Row only where infobox/lead prints a position (or several of one group), the article holds the staged club with a year RANGE covering 1919-20 (end year Y covers season Y-1 only), the title ties the name and the birth agrees. Mapping as R-743.

## Rows by club (44)
leicester-fosse 4, lincoln-city 3, burslem-port-vale 6, stockport-county 4, huddersfield-town 2, middlesbrough 4, bradford-city 3, bradford-park-avenue 1, newcastle-united 3, wolverhampton-wanderers 1, ardwick 2, royal-arsenal 3, blackburn-rovers 4, south-shields 3, fulham 1. Notes: Sam Cookson's article gives birth year 1896 only (agrees with the staged year); William Aitken is `Billy Aitken (footballer)` (infobox Willie, lead William John).

## Read, not written
- Defender / centre back only: Jobey, Pursell, Seth King, Tom Wilson (Huddersfield), Jack Marshall (Middlesbrough), Wally Dickinson.
- Two groups: Blakey (goalkeeper / defender), Norton, Blyth, Cyril Barlow (no years).
- Birth disagrees: Yaffer Ward, Jackie Carr (1891 v 1892), Oscar Fox, Tommy Little, Bishop, Bissett, Fryer (infobox and lead differ).
- Article itself inconsistent on birth year: Jack Swann, McIlvenny (lead agrees with staged, infobox does not).
- Staged club not covered: Poulton (Middlesbrough 1920-21), Kenneth Hunt (Wolves 1907-08), Keetley ("1919?" start).
- Name ties only as Bill/Joseph: Bill Ashurst, Joseph Hodkinson.
- Not found by search: Spittle, Harry King, Bacon, Harrold, Bobby Blood, Bobby Hughes, Charlesworth, Denis-type Liverpool Ken Campbell, Emlyn-type wrong hits. Cecil Kilborn (born 1902) not searched.

## Where I stopped
About 60 searches in the time box. Untried: the men without a full staged birth (about 210), and men with a full birth at Stoke (15), Small Heath (14), Sheffield Wednesday, Sunderland, Newton Heath (Moore, Robinson, Albinson, Spratt), Coventry, Blackpool, Oldham (Gee, Hooper), Hull (Betts), Liverpool beyond Campbell, Barnsley beyond Fryer, the rest of Huddersfield (James Wood, Billy Watson) and Lincoln/Leicester/Fulham/Arsenal remainders (Butler, North, Hopkins, Crockford, Bagge, Cock, Bertram, Charlton, Reynolds). Rebuild the list by the R-750 filter, minus `positions_R-750.json` and `positions_R-753.json`.

## Gate (pack_gate.measure on a scratch copy with both sidecars)
- 1919-20 men with a position: 19.9% (origin/research) -> 26.4% with R-750 -> 32.0% with R-750 and R-753.

## Fold (R-753, 2026-12-04)
- `incoming/R-753/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-753.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
