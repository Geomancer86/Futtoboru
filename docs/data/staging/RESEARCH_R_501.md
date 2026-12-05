# R-501 (PACK B, D56): reference data 1898-99 and 1899-1900, pack-ready tooling to 1904-05

Branch `ws/R-R-501`. Files: `docs/data/results_1898-99_first/second.csv`, `results_1899-1900_first/second.csv`, matching `league_table_*` (4 files), `facup_1898-99.csv`, `facup_1899-1900.csv`; `tools/data/pack_ready.py`, `test_pack_ready.py`.

## Sources (fetch tool only)
- Wikipedia "1898-99 / 1899-1900 Football League" (`action=raw` wikitext, one page per season, both divisions): final tables and the full home/away results grids (306 matches per division). The fetch tool returns a model summary, not the wikitext, and refuses to quote a whole grid, so each grid was read row by row (3-6 home clubs per call). The summary misread three cells; each was re-read by asking for the raw cell (`match_<HOME>_<AWAY>`) and the printed raw value is used: 1898-99 Wolverhampton 0-2 Nottingham Forest (first read 3-0), 1899-1900 Glossop 1-1 West Brom (first read 3-3), 1899-1900 Preston 3-0 Stoke (first read 3-1). Without the table check these would have stayed wrong: every division was rebuilt from the grid and compared with the printed table in code.
- Wikipedia "1898-99 / 1899-1900 FA Cup": first round proper to the final, replays as `R1R`.. `R3R`/`SFR` (second replays reuse the code, as in 1893-98), venue of semi-finals and replays where printed, final attendance and venue.
- footballsite.co.uk club season pages `Statistics/Seasons/<1898-99|1899-00>/ClubResults/<season>.<Club>.html` (weekday, month, day, H/A, opponent, score club first; no year): dates. 1898-99 First 9 clubs, Second 12 clubs; 1899-1900 First 10 clubs; 1899-1900 Second not read (budget). Year taken from the season and every weekday checked in code (0 mismatches). A row is dated only when a page prints the same home team, away team and score, and every page that prints it gives the same date; the footballsite URL is appended as ` date:<url>`.
- Dead: stevesfootballstats.uk has no 1898-99 First Division page (`football_league_division_one_1898-99.html` 302 to a 404); footballsite `Div11899-1900.htm` 404 (the 1899-1900 folder is `1899-00`, files `1899-1900.<Club>.html`).

## Rows per file and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1898-99_first | 306 | 234 | reproduces all 18 rows |
| results_1898-99_second | 306 | 276 | reproduces all 18 rows |
| results_1899-1900_first | 306 | 249 | reproduces all 18 rows |
| results_1899-1900_second | 306 | 0 | reproduces all 18 rows |
| league_table_* (4 files) | 18 each | | P=W+D+L, points 2W+D, GF total = GA total (test) |
| facup_1898-99 | 39 (16 R1, 4 R1R, 8 R2, 2 R2R, 4 R3, 2 SF, 2 SFR, 1 F) | | |
| facup_1899-1900 | 47 (16 R1, 7 R1R, 8 R2, 3 R2R, 4 R3, 4 R3R, 2 SF, 2 SFR, 1 F) | | |

Table checks in code (`pack_ready.table_from_results` vs the printed table: P W D L GF GA Pts per club): all four divisions exact. Notes column: champions, promoted, relegated, re-elected, failed re-election as printed on the pages; test-match results (the 1898-99 test matches were on the 1898-99 page, not staged here).

## Ids and notes
- Manchester City = `ardwick` (as 1894-98), Woolwich Arsenal = `royal-arsenal`, The Wednesday = `sheffield-wednesday`, Glossop = `glossop-north-end`, Chesterfield Town = `chesterfield-town` (the 1867 club; `chesterfield-fc` is the 1919 club), Burslem Port Vale = `burslem-port-vale`, Heanor Town, Kettering, South Shore, Jarrow, Stalybridge Rovers, QPR, Reading, Chorley, Portsmouth, Millwall Athletic, Tottenham Hotspur, Southampton, New Brompton, Bristol City: ids already in staging/core clubs.
- Clubs in the 1898-1900 tables that the staged 1893-98 seasons did not have: `glossop-north-end`, `new-brighton-tower`, `barnsley`, `burslem-port-vale`, `chesterfield-town`, `middlesbrough` (all in staging clubs; core does not have them: the usual "clubs not in core" blocker).
- Not in the CSVs: FA Cup qualifying rounds (the Wikipedia pages print the round dates but no ties); 1899-1900 second round Southampton v Newcastle United was abandoned (snow, 10 Feb) after 55 minutes and replayed on 17 Feb: only the 17 Feb match is listed; the 1899-1900 semi-final prose says 24 April, the match boxes and calendar say 24 March (March used).
- 1898-99 Sheffield Wednesday v Aston Villa: footballsite prints an abandoned 26 Nov 1898 match (Wednesday 3-1) and the completed game on Mon 13 Mar 1899 (4-1); the CSV score is 4-1 and the date is 13 Mar.

## Date conflicts and gaps (rows left undated)
- 1899-1900 first, Sunderland 1-0 Liverpool: Liverpool page Mon 1 Jan 1900, Sunderland page Sat 6 Jan 1900 (two pages differ): undated.
- Undated: 72 of 306 (1898-99 first: matches between the nine clubs without a footballsite page), 30 (1898-99 second: Small Heath, Grimsby, Barnsley, Lincoln, Burslem Port Vale, Blackpool among themselves), 57 (1899-1900 first), all 306 of 1899-1900 second (pages not read; the page mapping of `Div21899-00.htm` links was unreliable, hrefs show Newton Heath, Leicester, Chesterfield, Woolwich Arsenal, New Brighton Tower, Gainsborough, Luton, Loughborough). No attendance printed on those pages; `attendance` empty.

## Tooling (`tools/data/pack_ready.py`)
- `SEASONS` now 1889-90 .. 1904-05 (16). A season from 1892-93 without a staged `season.json` defaults to two Leagues (`_first`/`_second`); with a `season.json` the editions decide, as in R-410. A division with no table yet reports "not staged yet" (was "NOT reproduced").
- Same checks as 1893-98 (table adds up, results reproduce the table, members, clubs in core, squads, season.json, cup csv). Tests: `tools/data/test_pack_ready.py` 40 passed (seasons list, default divisions for 1892-1905, 1898-1900 tables rebuilt from the results, report has no results/table blocker, FA Cup shape, a season with no table).

## `--pack-ready 1898-99` (and 1899-1900)
3 blockers each: clubs not in core (20), no season.json (staging has none for 1898-99 onward), no squad record for 27 clubs. Results and tables of both divisions "reproduced". 8 of 36 clubs have 11+ sourced men (1898-99); the 1899-1900 report is the same shape.

## Next
1. 1899-1900 Second Division dates (footballsite pages, 8 clubs) and the remaining undated rows with a second source.
2. `season.json` + `history.json` for 1898-99 and 1899-1900 (League editions with participants, test matches 1898, re-election of Loughborough/Luton).
3. 1900-01 .. 1904-05 reference CSVs (tools already accept the seasons).

## Fold (R-501, 2026-12-04)
- `incoming/R-501/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
