# R-543 research (PACK C): 1912-13 Second Division hunt; Scottish League and Cup 1907-08 to 1909-10

Branch `ws/R-R-543`, 2026-12-04. Files: `docs/data/scottish_results_<s>.csv` and `scottishcup_<s>.csv` for 1907-08, 1908-09, 1909-10 (Division One only); here `era/events.json` (3 league-table events, both divisions). Method of R-513 / R-489 / R-422's Scottish lanes. The Scottish Cup finals 1908, 1909 and 1910 were already staged as events (R-77) and agree with the CSV rows (date, score, crowd, ground).

## (a) 1912-13 Second Division results: not staged (nothing complete found)
- RSSSF `engpaul/FLA/1912-13.html`: Division 1 cross-table and both final tables; the Division 2 section is a table only.
- Wikipedia "1912-13 Football League": standings only for Division Two (R-540). Club season pages (checked 12 of the 20 clubs): only Birmingham and Huddersfield Town have a page ("1912-13 Birmingham F.C. season", "1912-13 Huddersfield Town A.F.C. season", each listing its own Division Two matches with dates and scores); Preston North End, Burnley, Wolves, Barnsley, Leeds City, Bury, Fulham, Hull City, Nottingham Forest and Bristol City return 404. Two clubs cover 2 x 38 = 76 of the 380 matches, so no complete grid can be assembled from this route.
- footballsite.co.uk (7 of 20 Second Division clubs per R-540): the index returned 403 twice (second try later); stopped, per the brief.
- Next: the Birmingham and Huddersfield pages could give 74 of the 380 rows (the Birmingham v Huddersfield pair twice) if a lane wants a partial file, but `pack_ready.py` needs all 380; a source printing the whole grid (a reprint of the 1912-13 fixture list, or a newspaper-derived site that is not dead) is still missing.

## (b) Scottish League Division One (306 matches each, 18 clubs)
| Season | Rows | Dated | Source | Table check |
|---|---|---|---|---|
| 1909-10 | 306 | 306 | RSSSF `scot1910.html` (match list, dates, home first) | all 18 rows (W D L GF GA Pts) equal the RSSSF and Wikipedia tables |
| 1907-08 | 306 | 0 | Wikipedia "1907-08 Scottish Division One" results grid | 17 of 18 rows; Clyde GF 36 (grid) vs 38 (printed) |
| 1908-09 | 306 | 0 | Wikipedia "1908-09 Scottish Division One" results grid | 16 of 18 rows; Motherwell and Partick Thistle differ (below) |

RSSSF has no match-list pages for 1905-06 to 1908-09 (`scot1905` links straight to `scot1910`; `scot1908`, `scot1909` return 404), so 1907-08 and 1908-09 come from the Wikipedia grid and carry no dates (the pages print none). Dates for these two would need club season pages.

Conflicts (grid kept, the printed table kept in the event):
1. 1907-08 Clyde: the table prints GF 38 and the grid's 34 Clyde matches give 36. The printed table's GF column sums to 1008 against 1006 for GA, so the grid value is the consistent one.
2. 1908-09: the grid prints Partick Thistle 2-0 Motherwell (raw `match_PAR_MOT=2-0`); the same page's table (Motherwell W11 L17 GF47 GA73; Partick Thistle W2 L28 GF38 GA102) fits a 0-2 result, which would reproduce it exactly. The CSV keeps the printed 2-0 (no score inferred); a third source would settle it.
3. 1909-10 RSSSF spellings "Hamilton A", "Port Glasgow", "Partick Thsitle", "st Mirren" are read as the clubs of the table; Falkirk's printed 11 draws in the summarised table were a reading error (22 W 8 D 4 L = 52 pts, as the Wikipedia table and the grid).

## (b) Scottish Cup (Division clubs plus the smaller ones)
| Season | Rows | By round |
|---|---|---|
| 1907-08 | 39 | R1 16 + 2 replays + 1 second replay, R2 8 + 3 + 1, QF 4, SF 2 + 1 replay, F 1 |
| 1908-09 | 42 | R1 16 + 5 replays (incl. the Partick walkover) + r2, r3, r4 (Beith v Broxburn), R2 8 + 1, QF 4, SF 2 + 1, F + replay |
| 1909-10 | 45 | R1 15 + 5 replays + 1 second replay, R2 8 + 1 + 1, QF 4 + 2 + 1, SF 2 + 1 + 1, F + replay + second replay |

Round codes of R-489 (`R1`, `R1r`, `R1r2`..., `QF`, `QFr`, `SF`, `SFr`, `F`, `Fr`, `Fr2`). Round dates (25 Jan, 8 Feb, 22 Feb 1908; 23 Jan, 6 Feb, 20 Feb 1909; 22 Jan, 5 Feb, 19 Feb 1910) are the pages' first-match dates and are not copied onto the rows (the rows' source cell says the tie's own date is not printed); semi-finals and finals carry their printed dates, crowds and grounds. Progression checked in code in every season: winners of R1, R2, QF, SF equal the clubs of the next round (32 to 16 to 8 to 4 to 2); voided and abandoned games are excluded from the winner test.

Oddities kept as printed:
- 1908-09 R1 Vale of Leven 8-0 Airdrieonians, then a replay Airdrieonians 1-0 Vale of Leven (Airdrie play R2): the page marks neither game; the reason for the replay is not printed.
- 1908-09 R1r walkover Partick Thistle v West Calder Swifts: no score; Partick Thistle advanced.
- 1908-09 final 2-2, replay 1-1 with a riot, no winner (cup not awarded); the final tie has no winner in the progression check.
- 1909-10: the page's first round lists 15 ties in the main table; the Dundee v Beith tie appears only as a replay (Dundee 1-0), so the original game is missing on the page. Aberdeen 2-2 Bo'ness, Third Lanark 6-1 Kilmarnock (replay) and Hibernian 0-1 Hearts (QF) are struck through (void or abandoned) and replayed; the voided games are kept as rows with a note. R2r2 Hearts v St Mirren: the page's link label names St Mirren home; the table cell lists Hearts first (Hearts 4-0). Second final replay 2-1 (match box) against 2-0 in the lead; 2-1 used (as the staged event).
- 1909-10 final scorer lines are not copied (team attribution not read); the staged final event has them.

## Method
Pages were read through the fetch tool's summariser, which cannot quote long lists; each list was therefore asked for in chunks as data rows and rebuilt in code (306 rows each) against the printed table before staging. Scratch files stayed in `.scratch/`.

## Club ids
Reuse of core/staged ids: `aberdeen`, `falkirk`, `hamilton-academical`, `airdrieonians`, `greenock-morton`, `queens-park`, `heart-of-midlothian`, `st-bernards`, `boness`, `ayr`, `ayr-parkhouse`, `albion-rovers`, `peebles-rovers`, `dumfries`, `dunblane`, `elgin-city-fc`, `galston`, `uphall-1892`, `st-johnstone`, `abercorn`, `vale-of-atholl`, `vale-of-leven`, `dykehead`, `east-stirlingshire`, `leith-athletic`, `brechin-city`, `alloa-athletic`, `beith`, `dumbarton`, `east-fife`, `hurlford`, `forfar-athletic`, `bathgate`, `inverness-thistle`, `raith-rovers`. Slugs with no club record (none created): `broxburn-1902` (the page's "Broxburn F.C. (1902)"; the staged `broxburn` is the 1888-90s club), `west-calder-swifts` (staged `west-calder` is the 1878 club), `kirkcaldy-united`, `douglas-wanderers`.

## Staged events
`era/events.json`: 3 new events `press-1908/1909/1910-scottish-league-tables-<s>`: both divisions, Division Two from the Wikipedia wikitext (P and Pts derived W+D+L and 2W+D, which the wikitext lacks); checks in code (P, Pts, wins = losses, goals for = goals against for Division Two). 1907-08 Division Two: Dumbarton 2 points deducted (as noted on the page). 1909-10 Division Two: Leith Athletic and Raith Rovers joint champions (no play-off).

## Next
1. Dates for 1907-08 and 1908-09 Division One (club season pages), and 1905-06/1906-07 (R-541 area).
2. Division Two results 1905-10 (no free full source known).
3. 1912-13 Second Division: Birmingham and Huddersfield pages as partial rows only if a complete source never appears.

## Fold (R-543, 2026-12-04)
- `incoming/R-543/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
