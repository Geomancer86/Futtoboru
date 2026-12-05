# R-741: positions from StatsCrew rosters (D61 G2, non-Wikipedia source test)

Branch ws/R-R-741, 2026-12-04.

## Step 1: does StatsCrew print a position?
Yes. Roster pages (`statscrew.com/worldfootball/roster/t-<code>/y-<start year>`) have columns Player | Pos. | Birth Date | Height | Weight | Hometown. Pos. is a letter: G, D, M, F, sometimes two (`F, M`, `M, F`, `D, F`) or blank. Team codes come from the league season page `worldfootball/l-ENGPRE/y-1925` (First Division only; no Second Division team list found).

## Result per season
- 1905-06: every roster fetched (Liverpool, Newcastle, Villa, Sunderland, Everton, Sheffield United, Preston, Notts County) is an empty table ("looking for more information on this team"). 0 rows. 4.4% -> 4.4%.
- 1919-20: rosters hold 0-4 men each (22 First Division clubs fetched). 23 rows: aston-villa 3, blackburn-rovers 1, bolton-wanderers 1, bradford-park-avenue 1, burnley 1, derby-county 1, everton 3, ardwick 4, newton-heath 3, middlesbrough 1, notts-county 1, oldham-athletic 1, sunderland 2.
- 1925-26: 22 First Division clubs fetched, 9-17 men each. 105 rows: notts-county 2, huddersfield-town 6, royal-arsenal 4, aston-villa 6, small-heath 3, blackburn-rovers 5, bolton-wanderers 5, burnley 5, bury 6, cardiff-city 7, everton 3, leeds-united 3, leicester-fosse 4, liverpool 6, ardwick 7, newton-heath 5, newcastle-united 2, sheffield-united 4, sunderland 3, tottenham-hotspur 6, west-bromwich-albion 8, west-ham-united 5.

## Method
Staged squad men with no position in any proposed/positions_*.json, per club-season by script. Row only when printed name equals staged firstName+lastName, exactly one staged man has it at that club, and the printed birth equals staged (full date, or staged year-month). Staged placeholder 1865 births and any mismatch skipped (about 25, e.g. Mercer 1892 v 1888, Ferguson 1898 v 1895, Chambers 12 v 11). G -> goalkeeper, F -> forward; D, M and mixed labels not written. Three rows have no printed birth (Johnson Leeds, Byers West Brom, Fern Everton 1919): name and club tie only. Confidence medium (season-specific roster). Source = roster URL. Second Division and lower clubs have no StatsCrew team list found, so not covered.

## Caveat
StatsCrew labels look occasionally odd (Bury Harrison and Richardson as G, Burnley Hampson as G). Spot-check before promotion.

## Result (scratch copy, pack_gate.measure)
G2 positions: 1905-06 4.4% -> 4.4%; 1919-20 0.0% -> 2.9%; 1925-26 0.0% -> 6.7%.

## Fold (R-741, 2026-12-04)
- `incoming/R-741/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `proposed/positions_R-741.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
