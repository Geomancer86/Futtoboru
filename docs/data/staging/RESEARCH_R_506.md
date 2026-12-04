# R-506 (PACK B, D56): reference data 1900-01 and 1901-02, dates for 1899-1900 Second Division

Branch `ws/R-R-506`. Files: `docs/data/results_1900-01_first/second.csv`, `results_1901-02_first/second.csv`, matching `league_table_*` (4 files), `facup_1900-01.csv`, `facup_1901-02.csv`; dates filled in `results_1899-1900_second.csv`.

## Sources (fetch tool only)
- Wikipedia "1900-01 / 1901-02 Football League" (`action=raw`): final tables and the home/away grids, read row by row (6 home clubs per call, 3 calls per division). Table notes as printed (1900-01: Liverpool champions, Preston and West Bromwich relegated; Grimsby champions/promoted, Small Heath promoted, New Brighton Tower "dissolved", Walsall failed re-election, Stockport and Burton Swifts re-elected; 1901-02: Sunderland champions, Small Heath and Manchester City relegated; West Bromwich champions/promoted, Middlesbrough promoted, Chesterfield, Stockport, Gainsborough re-elected). The 1901-02 page prints no position/points columns (a table module): the tables were rebuilt by the fetch tool and then checked in code against the grid.
- Wikipedia "1900-01 / 1901-02 FA Cup": intermediate round, round 1 proper to the final, replays, venues of semi-finals and replays where printed, final crowds.
- footballsite.co.uk club pages `Statistics/Seasons/<1899-00|1900-01|1901-02>/ClubResults/<season>.<Club>.html` (weekday, month, day, H/A, opponent, score; no year): dates. Pages exist only for: 1900-01 First 8 clubs (Liverpool, Sunderland, Forest, Newcastle, Everton, Man City, Wolves, Villa), Second 9 (Burnley, New Brighton Tower, Glossop, Woolwich Arsenal, Newton Heath, Leicester, Gainsborough, Chesterfield, Stockport); 1901-02 First the same 8, Second 7 (Woolwich Arsenal, Glossop, Burnley, Leicester, Newton Heath, Chesterfield, Gainsborough); 1899-1900 Second 8 (Newton Heath, Leicester, Chesterfield, Woolwich Arsenal, New Brighton Tower, Gainsborough, Luton, Loughborough; the Div2 index page lines the links up against the wrong rows, the file names are right). A row is dated only when a page prints the same home team, away team and score, the printed weekday matches the calendar and all pages agree; dated rows carry ` date:<url>` per page. Checked in code: 0 weekday mismatches, 0 score mismatches, 0 date conflicts across all the pages used.
- Dead: stevesfootballstats.uk has no 1899-1900, 1900-01 or 1901-02 pages (404): no crowds; `attendance` is empty in every results file.
- Fetch-tool misreads caught by the checks: the Sunderland 1901-02 page's first row came back as "Sat Sep 2" (the page prints "Mon Sep 2"; re-fetched and corrected); the Wolves 1901-02 page's Manchester City row came back as a placeholder code.

## Rows per file and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1900-01_first | 306 | 216 | reproduces all 18 rows (P W D L GF GA Pts) |
| results_1900-01_second | 306 | 234 | reproduces all 18 rows |
| results_1901-02_first | 306 | 216 | reproduces all 18 rows |
| results_1901-02_second | 306 | 196 | reproduces all 18 rows |
| results_1899-1900_second | 306 | 216 (was 0) | still reproduces |
| league_table_* (4 files) | 18 each | | |
| facup_1900-01 | 52 (10 I1, 2 I1R, 16 R1, 4 R1R, 8 R2, 1 R2R, 4 R3, 2 R3R, 2 SF, 1 SFR, 1 F, 1 FR) | | |
| facup_1901-02 | 56 (9 I1, 2 I1R, 16 R1, 9 R1R incl. 2 second replays, 8 R2, 4 R3, 2 R3R, 2 SF, 2 SFR (replay and second replay), 1 F, 1 FR) | | |

Table check in code: P W D L GF GA Pts per club from the grid vs the printed table, all four divisions exact. `validate_staging.py --pack-ready 1899-1900 / 1900-01 / 1901-02`: results and tables "reproduced"; blockers only the usual clubs-not-in-core, squads, and (1901-02) no season.json yet. `validate.py` 0 errors; `pytest tools/data -k "results or csv or facup or pack_ready"` 49 passed.

## Ids and notes
- Round codes: `I1`/`I1R` = the new intermediate round (5 Jan 1901; 14 Dec 1901); `R1`.. = proper rounds as in 1898-1900; `FR` = final replay (27 Apr 1901 Burnden Park; 26 Apr 1902 Crystal Palace); second replays reuse the replay code (`I1R`, `R1R`, `SFR`), as in 1893-98.
- Ids: Manchester City `ardwick`, Woolwich Arsenal `royal-arsenal`, Newton Heath `newton-heath`, Small Heath `small-heath`, The Wednesday `sheffield-wednesday`, Glossop `glossop-north-end`, Chesterfield `chesterfield-town`, Burton United `burton-united`, Doncaster Rovers `doncaster-rovers`, Bristol City `bristol-city`, New Brompton `new-brompton`, plus Bishop Auckland, Oxford City, Northampton Town; all exist in staging.
- 1900-01 FA Cup: intermediate round of 10 ties; the Reading v Bristol City second replay venue (County Ground, Swindon) is "per text" on the page; qualifying rounds not on the page. Final 20 Apr 1901 Crystal Palace 2-2 (114,815), replay 3-1 (20,470).
- 1901-02 FA Cup: Oxford City v New Brighton Tower in the intermediate round was a walkover (Tower withdrew): no match, not listed; Blackburn v Derby in round 1 is printed 1 Feb 1902 (others 25 Jan); Newcastle v Sunderland in round 2 is 12 Feb (others 8 Feb); semi-final Sheffield United v Derby took two replays (Molineux 20 Mar 1-1, City Ground 27 Mar 1-0); final 19 Apr 1-1 (76,914), replay 26 Apr 2-1 (33,068).
- Tied clubs in the tables are in the order the pages print (goal average); the check compares totals per club.

## Gaps
- Undated rows: 90 of 306 (1900-01 first), 72 (1900-01 second), 90 (1901-02 first), 110 (1901-02 second), 90 (1899-1900 second): matches between clubs without a footballsite page. No crowds anywhere.
- FA Cup qualifying/preliminary rounds not staged.

## Next
1. `seasons/1901-02/season.json` + `history.json` (R-504 covers 1901-05); squads for Burton United, Doncaster Rovers, Bristol City.
2. Remaining dates need another free source (none found for 1899-1902; stevesfootballstats stops at 1896-97).
3. Reference CSVs 1902-03 to 1904-05.

## Fold (R-506, 2026-12-04)
- `incoming/R-506/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
