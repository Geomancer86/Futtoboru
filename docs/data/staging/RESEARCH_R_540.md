# R-540 research: Pack C reference data and season files, 1912-13 and 1913-14

Branch `ws/R-R-540`, 2026-12-04. Files: `docs/data/results_<s>_first/second.csv` (1912-13 First, 1913-14 First and Second), `league_table_<s>_first/second.csv` (4), `facup_<s>.csv` (2); here `seasons/<s>/season.json` + `history.json`, `era/events.json` (1 news event). Method of R-535/R-537.

## Sources (fetch tool only)
- Wikipedia "<s> Football League" (`action=raw`): final tables and the 380-cell First Division grids (both seasons) and the 1913-14 Second Division grid, read 10 home clubs per call. The fetch tool returns a model summary, so every division was rebuilt from the grid in code and compared with the printed table (W D L GF GA Pts per club). 1912-13 First: four rows first failed (Manchester City GA, Bradford City GA, Sheffield United GF, Chelsea GF); two cells were re-read as raw `match_X_Y` parameters (MCI v CHE 2-0, BRA v SHU 3-1) and the printed value used; after that all rows reproduce. 1913-14 First and Second: exact on the first read.
- **1912-13 Second Division results: not staged.** The Wikipedia page has no results grid for this division (standings only), RSSSF (`rsssf.org/engpaul/FLA/1912-13.html`) has only the table, and footballsite lists 7 of 20 clubs for it (Burnley, Leeds City, Fulham, Wolves, Leicester Fosse, Nottingham Forest, Glossop). No full source was found, so only `league_table_1912-13_second.csv` exists (table checked against RSSSF; two cells differ, see below). `pack_ready.py` will therefore list the 1912-13 Second results as a blocker, as it should.
- Wikipedia "<s> FA Cup": rounds 1-4 proper, replays (second replays reuse the code), semi-final and final venues, final crowds. Progression checked in code (winners of each round = clubs of the next, 32/16/8/4/2, final clubs = semi-final winners; non-final matches of a tie are draws). 1912-13 R1: the first summary lacked three ties (Chesterfield v Forest, Liverpool v Bristol City, South Shields v Gainsborough Trinity), found by the progression check and re-read; printed dates of six odd-looking ties (Stoke v Reading 16 Jan, Derby v Villa 15 Jan, ...) re-read raw: as printed. The "+" after 3-0 in the 1912-13 R1 second replay (West Ham v WBA) and the R2 second replay (Bristol Rovers v Norwich) is read as extra time, not a neutral venue: venue left blank.
- footballsite.co.uk club season pages (`Statistics/Seasons/<s>/ClubResults/`; 11 First Division clubs per season on the index, 7 Second Division clubs in 1913-14): dates only. Every row checked in code: weekday against the year (Sep-Dec first year), home/away/score against the grid: 0 weekday errors, 0 pair/score mismatches, 0 date conflicts. Source column carries ` date:<url>`. Page quirks: the Blackburn 1913-14 page prints "Astyon Villa" (read as Aston Villa, pair and score match); the Notts County 1912-13 page's abandoned Sat 12 Oct 1912 match at Tottenham (the match was played Mon 4 Nov) has no row; the Tottenham 1913-14 page prints the year in the date.
- thecityground.com/re_election.php (re-election results 1911-12 to 1914-15), Wikipedia infoboxes (champions, relegated, records).

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1912-13_first | 380 | 308 | reproduces all 20 rows |
| results_1912-13_second | none (no source) | | table only: Wikipedia vs RSSSF, 18 of 20 rows agree |
| results_1913-14_first | 380 | 308 | reproduces all 20 rows |
| results_1913-14_second | 380 | 224 | reproduces all 20 rows |
| league_table_* (4) | 20 each | | notes as printed |
| facup_1912-13 | 83 (32 R1, 10 R1R, 16 R2, 5 R2R, 8 R3, 2 R3R, 4 R4, 2 R4R, 2 SF, 1 SFR, 1 F) | | progression exact |
| facup_1913-14 | 76 (32 R1, 7 R1R, 16 R2, 1 R2R, 8 R3, 1 R3R, 4 R4, 3 R4R, 2 SF, 1 SFR, 1 F) | | progression exact |

No crowds for league rows (footballsite prints none); crowds only for the two finals (121,919; 72,778). Qualifying rounds are not staged.

## Ids and notes
- Manchester City `ardwick`, Manchester United `newton-heath`, Birmingham `small-heath`, Woolwich Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`, Glossop `glossop-north-end`, Gillingham `new-brompton`, Chesterfield `chesterfield-town`, Millwall `millwall-athletic`, Port Vale `burslem-port-vale`, Chatham `chatham-town`, Bradford (Park Avenue) `bradford-park-avenue`. No new club records needed.
- 1912-13 Second table: Wikipedia raw has Hull City GA 55 and Leicester Fosse GF 49; the RSSSF page (read through the fetch summary) prints 56 and 50. Wikipedia raw used (column sums balance 1122-1122); the true values are unresolved.
- 1912-13 table notes: Stockport County and Blackpool "re-elected" as marked on the Wikipedia table; the City Ground lists Glossop (18th) as a Pass too (not in the CSV note). Same for 1913-14 (Lincoln City, Nottingham Forest marked; Leicester Fosse 18th a Pass on the City Ground).
- Wikipedia infobox quirk (not used): both seasons' Second Division infobox shows a "Failed re-election" field with no club; the City Ground lists no failure in 1912-13 or 1913-14.
- 1913-14 Second: Notts County (champions) and Bradford (Park Avenue) promoted; Woolwich Arsenal third on 49 as printed.

## Gaps
- 1912-13 Second Division results (380), AGM days, votes, venues for 1913 and 1914 (history entries year-only; staged events carry month placeholders), qualifying rounds, FA Cup crowds of proper-round ties, `format.exempt` counts (carried placeholder 52).
- Undated rows: 72 (1912-13 First), 72 (1913-14 First), 156 (1913-14 Second): matches between clubs with no footballsite page.
- `staging.py validate --incoming R-540`: the only error is the pack contiguity check (1910-11 to 1911-12 belong to R-538, not folded yet).

## Era events (new, news only)
`press-1912-aston-villa-10-0-the-wednesday` (5 Oct 1912, day certain). The league re-election/promotion events for 1912, 1913 and 1914, Lincoln City's election, the FA Cup finals 1913 and 1914, the 1913 Charity Shield and Arsenal's move to Highbury were already staged.

## Next
1. A source for the 1912-13 Second Division results (club season pages on Wikipedia or a reprint of the fixtures).
2. Remaining dates from stevesfootballstats.uk or club pages once found.
3. Qualifying rounds and proper-round crowds for 1905-1914; AGM days from a free printed source.

## Fold (R-540, 2026-12-04)
- `incoming/R-540/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912-13/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1912-13/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913-14/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1913-14/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
