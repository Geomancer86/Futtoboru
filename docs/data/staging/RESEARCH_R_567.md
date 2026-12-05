# R-567 research: Pack D reference data and season files, 1923-24 and 1924-25

Branch `ws/R-R-567`, 2026-12-04. Files: `docs/data/results_<s>_first/second/third_north/third_south.csv` (22-club divisions, 462 rows each), `league_table_<s>_<div>.csv` (4 per season), `facup_<s>.csv`; here `seasons/<s>/season.json` + `history.json`. Method of R-537/R-538/R-564/R-565. No new clubs, competitions or era events (see below).

## Sources (fetch tool only)
- Wikipedia "<s> Football League" (`action=raw`): the final tables (`win_/draw_/loss_/gf_/ga_` per team code) and the 22x21 grids (`match_HOME_AWAY`), read 7-8 home clubs per call. The fetch tool returns a model summary, so every division was rebuilt from the grid in code and compared with the printed table (P W D L GF GA Pts). Cells that failed were re-read raw (one `match_X_Y` parameter, or a small row/column) and the printed value used. Corrected cells: 1923-24 First BUR v SHU 2-0 (read 2-1); Second BRA v COV 0-0 (read 1-0); Third North WIG v GRI 4-0 (read 1-1), WIG v LIN 0-0 (read 1-1); Third South NPC v NWC 1-0 (read 3-1), CHA v GIL 0-0 (read 0-1). 1924-25 First SUN v WBA 3-0 (read 2-1), plus rows copied with the wrong BUR/EVE, SHU/WHU cells (BUR v EVE 0-0, SHU v WHU 1-1); Second POR v SOU 1-1, HUL v STK 0-0, OLD v STP 0-0, MID v PTV 0-1, WED v WOL 2-0; Third North TRA v ROT 1-0 (read 2-0); Third South clean first read. After the re-reads seven of the eight divisions reproduce every table row.
- **One exception, kept as printed:** 1924-25 Second Division, Fulham and Crystal Palace. The grid cells read and re-read raw are `match_CRY_FUL=3-1` and `match_FUL_CRY=3-1`, and with them Fulham compute to 14-10-18 40:58 against the printed 15-10-17 41:56, Crystal Palace to 13-10-19 40:54 against 12-10-20 38:54. The mismatch is exactly what `match_CRY_FUL=1-2` would give, but no read printed that and the value that fits the table was not used. Either the Wikipedia grid or its table is wrong for that fixture; the CSVs carry the grid as printed and the table as printed. Every other division, both seasons, reproduces every row.
- Wikipedia "<s> FA Cup": rounds 1-4 proper, replays, semi-finals, final (calendar table, final box). Progression checked in code (32/16/8/4/2/1 ties, winners = clubs of the next round, 64 clubs). Second and later replays reuse the replay code (R1R/R2R...), the date separates them. 1923-24: Round 2 Derby v Newcastle (3 replays) and Crystal Palace v Notts County (3 replays); 1924-25 Round 1 West Ham v Arsenal (2 replays). The 1924-25 final attendance is printed `91.763` (typo for 91,763; staged as 91763); 1923-24 91,695. 1924-25 R1 Southampton v Exeter City and West Ham v Arsenal are printed with the date 14 January 1925 (not 10 January), kept.
- Dates (First and Second Division only): club season pages that print full match lists: Wikipedia Manchester City (both seasons, First) and Manchester United (both seasons, Second), thevillablog.co.uk/results/<s>/ (Aston Villa, scores Villa first), dailyafc.com/results/<s>/ (Arsenal, scores home first, which the page does not state and the grid confirmed). Each row checked in code: opponent, venue and score against the grid; a date only when a page prints it; where two pages cover the same match they agree (no conflict found). Chelsea's 1923-24 and 1924-25 pages have no match table. Weekdays are computed, not printed: 254 of 324 dated rows are Saturdays, the rest Mondays to Fridays (Easter, Christmas, Boxing Day, 1 January, midweek rounds). The source column carries ` date:<url>`.
- thecityground.com/re_election.php (re-election rows 1923-24 and 1924-25, all Pass, no dates or votes), Wikipedia League pages (infobox "New Teams in League" 1923-24 and the table markers).

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1923-24_first | 462 | 120 | reproduces all 22 rows |
| results_1923-24_second | 462 | 42 | reproduces all 22 rows |
| results_1923-24_third_north | 462 | 0 | reproduces all 22 rows |
| results_1923-24_third_south | 462 | 0 | reproduces all 22 rows |
| results_1924-25_first | 462 | 120 | reproduces all 22 rows |
| results_1924-25_second | 462 | 42 | 20 of 22 rows; Fulham, Crystal Palace per the exception above |
| results_1924-25_third_north | 462 | 0 | reproduces all 22 rows |
| results_1924-25_third_south | 462 | 0 | reproduces all 22 rows |
| league_table_* (8) | 22 each | | positions as printed (order checked by points then goal average) |
| facup_1923-24 | 89 (32 R1, 9 R1R, 16 R2, 13 R2R, 8 R3, 2 R3R, 4 R4, 2 R4R, 2 SF, F) | | progression exact |
| facup_1924-25 | 81 (32 R1, 8 R1R, 16 R2, 6 R2R, 8 R3, 4 R3R, 4 R4, 2 SF, F) | | progression exact |

Third Division North is 22 clubs in both seasons (Doncaster Rovers and New Brighton joined in 1923-24, Bournemouth & Boscombe Athletic in the South; Stalybridge Celtic had resigned). Ids: Manchester City `ardwick`, Manchester United `newton-heath`, Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`, Birmingham `small-heath`, Leicester City `leicester-fosse`, Gillingham `new-brompton`, Port Vale `burslem-port-vale`, Millwall `millwall-athletic`, Bournemouth `afc-bournemouth`, Corinthian `corinthians`. All ids exist in core or staging; no new club records.

## Competitions and era events
- Competition ids `football-league-third-north` and `football-league-third-south` are staged by R-565 (`incoming/R-565/competitions.json`, not folded yet); R-567 adds none, so `staging.py validate --incoming R-567` shows 4 `unknown competition` errors until R-565 is folded (with R-565's file copied in, the only error left is the `core/pack.json` seasons contiguity one).
- Era events: none added. Grepped core and staging: champions and cup finals of both seasons (`press-1924-huddersfield-league-champions`, `fa-1924-cup-final-newcastle-aston-villa`, `fa-1925-cup-final-sheffield-united-cardiff`...), Maine Road opening, Wembley opening, the new Third North members (`league-1923-new-members-third-north`), the Highbury offside trial (30 March 1925), `ifab-1925-offside-two` (core, 1 June 1925; 8 June 1925 staged notes) and `ifab-1924-goal-from-corner` are already there.

## Validation
`staging.py validate --incoming R-567`: 5 errors: the `core/pack.json` seasons contiguity check (R-563/R-564/R-565/R-566 not folded) and the 4 competition ids above. `tools/data/validate.py`: 0 errors (PLACEHOLDERS.md side effect reverted). `pytest -q tools/data -k "results or csv or facup"`: 27 passed.

## Gaps
- Dates: Second Division rows other than Manchester United's 42 games per season (and Third Division rows) undated; 342 of 462 First Division rows per season undated (no free fixture list found beyond the four club pages). No crowds except the two finals.
- Meeting days and votes for the 1924 and 1925 re-elections (year-only history entries); Rotherham County to Rotherham United is printed as a table note only ("Re-elected as Rotherham United"), no date.
- FA Cup qualifying rounds, proper-round crowds and venues for replays are not staged (only the semi-final and final venues are printed on the page). The exact count of non-league qualifiers in 1923-24 is not printed (exempt count 41 = 40 League clubs + Corinthian).
- The Wikipedia League infobox says "Failed re-election" for the Third Division bottom two while the tables mark them re-elected and the City Ground list marks Pass: kept Pass.

## Next
1. Third Division dates from club season pages (Wikipedia pages of Darlington, Swansea, Portsmouth, Wolves, Nelson...).
2. Pack D 1925-26 (offside law change season) and later.
3. FA Cup qualifying rounds and replay venues.

## Fold (R-567, 2026-12-04)
- `incoming/R-567/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `seasons/1923-24/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1923-24/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924-25/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1924-25/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
