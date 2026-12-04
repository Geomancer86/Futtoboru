# R-537 research: Pack C reference data and season files, 1908-09 and 1909-10

Branch `ws/R-R-537`, 2026-12-04. Files: `docs/data/results_<s>_first/second.csv`, `league_table_<s>_first/second.csv`, `facup_<s>.csv` (s = 1908-09, 1909-10); here `seasons/<s>/season.json` + `history.json`, `era/events.json` (1 news event). Method of R-533/R-535.

## Sources (fetch tool only)
- Wikipedia "<s> Football League" (`action=raw`): final tables and the 380-cell grids per division, read 5 home clubs per call. The fetch tool returns a model summary, so every division was rebuilt from the grid in code and compared with the printed table (W D L GF GA Pts per club). First reads that failed the check (1908-09 First: Preston v Chelsea, Manchester United v Manchester City; 1908-09 Second: Tottenham v West Brom, Blackpool v Fulham; 1909-10 First: Bolton v The Wednesday, Liverpool v The Wednesday, Preston v Manchester United) were re-read as raw parameters (`match_X_Y`) and the printed value used: PNE 6-0 CHE, MUN 3-1 MCI, TOT 1-3 WBA, BLP 2-0 FUL, BOL 0-2 WED, LIV 3-1 WED, PNE 1-0 MUN. After that all four divisions reproduce every row.
- Wikipedia "<s> FA Cup": rounds 1-4 proper, replays, semi-finals, final (venues, crowds). Progression checked in code (winners of each round = clubs of the next, 32/16/8/4/2, final clubs = semi-final winners). Abandoned ties (1908-09 Burnley v Manchester United 5 Mar, 72 minutes; Bradford City v Workington 16 Jan) have no row; the replayed match is coded as the round (R4 / R1) with the replay date.
- footballsite.co.uk club season pages (`Statistics/Seasons/<s>/ClubResults/`; 11 First + 7 Second Division clubs 1908-09, 10 + 8 in 1909-10): dates only. Every row checked in code: weekday against the year (Sep-Dec first year), home/away/score against the grid. A row is dated only when a page prints it and the three checks pass; the source column carries ` date:<url>`.
- thecityground.com/re_election.php (re-election results and replacements), Wikipedia Professional Footballers' Association (1909 dispute).

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1908-09_first | 380 | 305 | reproduces all 20 rows |
| results_1908-09_second | 380 | 223 | reproduces all 20 rows |
| results_1909-10_first | 380 | 290 | reproduces all 20 rows |
| results_1909-10_second | 380 | 248 | reproduces all 20 rows |
| league_table_* (4) | 20 each | | notes as printed |
| facup_1908-09 | 85 (32 R1, 11 R1R, 16 R2, 6 R2R, 8 R3, 2 R3R, 4 R4, 2 R4R, 2 SF, 1 SFR, 1 F) | | progression exact |
| facup_1909-10 | 80 (32 R1, 11 R1R, 16 R2, 3 R2R, 8 R3, 1 R3R, 4 R4, 2 SF, 1 SFR, 1 F, 1 FR) | | progression exact |

No crowds for league rows (footballsite prints none); crowds only for the two finals (71,401; 77,747 and 60,000). Qualifying rounds are not staged.

## Dating conflicts and page errors (rows left undated)
1908-09 pages with a printed row that failed a check were dropped, never corrected: Everton (Sat 5 Dec v Manchester City H 3-2 and Sat 12 Dec v Sheffield United H 1-0 do not match the grid cells), Leicester Fosse (Fri 3 Apr and Sat 9 Apr: weekday wrong for the year), Tottenham (Sat 17 Apr v Barnsley A 2-1, grid 1-1), Wolves (Sat 14 Nov v "Bradford City": no such fixture). 1909-10: no failures; the Manchester City page prints "Hill City" for Hull City and the Burnley page "Oldham" for Oldham Athletic (read as the clubs, pair and score matching the grid), Leicester City = Leicester Fosse.

## Ids and notes
- Manchester City `ardwick`, Manchester United `newton-heath`, Birmingham `small-heath`, Woolwich Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`, Glossop `glossop-north-end`, Chesterfield `chesterfield-town`, Bradford (Park Avenue) `bradford-park-avenue`, Millwall `millwall-athletic`. No new club records needed.
- 1908-09 Second Division: Tottenham (2nd, 51) and West Brom (3rd, 51) level on points: order as printed. Bottom three: Stockport (Pass), Chesterfield (Fail, replaced by Lincoln City), Blackpool (Pass). Table CSV carries the note only for Chesterfield.
- 1909-10 Second Division: Hull City and Derby County finished on 53 like Oldham (2nd); order as printed. Grimsby failed re-election (replaced by Huddersfield Town, elected 13 June 1910 per staged event); Birmingham re-elected; Gainsborough Pass (City Ground) but no table note.
- 1909-10 Wikipedia infobox quirks seen (not used): promoted field blank; Lincoln City listed as new team; main infobox names Grimsby as relegated.
- The FA Cup final of 1909-10 needed a replay (code FR, Goodison Park, 28 Apr 1910); 1908-09 semi-final replay is SFR.

## Gaps
- AGM days, votes, venues for 1909 and 1910: not printed on any page read here (history entries year-only; the Huddersfield election day is the staged event). 
- Undated rows: 75, 157 (1908-09), 90, 132 (1909-10) (clubs with no footballsite page). Qualifying rounds, crowds of proper-round ties.
- FA Cup `format.exempt` counts and qualifying rounds carried from the 1907-08 pack as placeholders (not read).
- Rule changes: no new ones staged; offside own half 1907, 1908 fee cap, its 1909 withdrawal, 1909 keeper colour, 1910 maximum wage and 1912 keeper handling are already core events. Only the 1909 Players' Union dispute (year only) was missing.

## Era events (new, news only)
`press-1909-fa-withdraws-recognition-players-union` (year only).

## Next
1. Remaining dates from stevesfootballstats.uk or club pages once found.
2. Qualifying rounds and proper-round crowds for 1905-1912.
3. Check Gainsborough 1910 re-election and Stockport/Blackpool 1909 against a second free source.

## Fold (R-537, 2026-12-04)
- `incoming/R-537/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1908-09/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1908-09/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1909-10/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1909-10/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
