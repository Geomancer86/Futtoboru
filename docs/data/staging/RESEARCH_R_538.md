# R-538 research: Pack C reference data and season files, 1910-11 and 1911-12

Branch `ws/R-R-538`, 2026-12-04. Files: `docs/data/results_<s>_first/second.csv`, `league_table_<s>_first/second.csv`, `facup_<s>.csv` (s = 1910-11, 1911-12); here `seasons/<s>/season.json` + `history.json`, `clubs.json` (sutton-junction), `era/events.json` (2 events). Method of R-533/R-535.

## Sources (fetch tool only)
- Wikipedia "<s> Football League" (`action=raw`): final tables and both 20x19 grids (`match_HOME_AWAY` cells), read 5 home clubs per call. The fetch tool returns a model summary, so every division was rebuilt from the grid in code and compared with the printed table (P W D L GF GA Pts). First reads that did not match were re-read raw by cell and the printed value used: 1910-11 First (Bristol City v The Wednesday 2-2, Middlesbrough v Nottingham Forest 2-2), 1910-11 Second (Blackpool v Clapton Orient 1-1, Fulham v Leicester Fosse 3-1), 1911-12 Second (Glossop v Leicester Fosse 6-0). 1911-12 First was exact on the first read. After that all four divisions reproduce every row.
- 1911-12 Second Division: the page prints no row order for this division in the text returned; positions follow points then goal average (checked by hand, no tie left unresolved except the champions line: Derby County and Chelsea both 54 points, Derby "Champions" as printed).
- Wikipedia "<s> FA Cup": calendar, rounds 1-4 proper with replays and further replays (R1R..R4R; second/third replays reuse the replay code with the venue printed), semi-finals (SFR replays 1912), final and final replay (FR); progression checked in code (32/16/8/4/2/1 ties, winners = clubs of the next round).
- footballsite.co.uk club pages (`ClubResults/<s>.<Club>.html`, links from `Div1<s>.htm` / `Div2<s>.htm`): dates only. 1910-11: 10 First (Manchester United, Aston Villa, Sunderland, Everton, Newcastle United, Woolwich Arsenal, Liverpool, Tottenham, Manchester City, Nottingham Forest) and 8 Second (Chelsea, Burnley, Wolves, Fulham, Leeds City, Glossop, Leicester Fosse, Gainsborough). 1911-12: 11 First (Blackburn, Everton, Newcastle, Aston Villa, Sunderland, West Brom, Woolwich Arsenal, Tottenham, Manchester United, Manchester City, Liverpool) and 9 Second (Chelsea, Burnley, Wolves, Fulham, Leicester Fosse, Nottingham Forest, Glossop, Leeds City, Gainsborough). Each row checked in code: weekday against the year (Aug-Dec first year): 0 errors; home/away/score against the grid: 1910-11 one row of 686 did not match (Leeds City page "Sat 10 Dec A Burnley 0-4"; the grid and Burnley's own page have Burnley 4-1 Leeds City on 5 Nov) and was dropped; 1911-12 0 of 760; 0 date conflicts between two pages. A row is dated only when a page prints it; the source column carries ` date:<url>`. Abandoned matches (Woolwich Arsenal v Aston Villa, 21 Jan 1911) are not in the grid and not dated.
- thecityground.com/re_election.php (re-election rows 1910-11 and 1911-12), Wikipedia 1910-11 and 1911-12 in English football, Laws of the Game.

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1910-11_first | 380 | 290 | reproduces all 20 rows |
| results_1910-11_second | 380 | 247 | reproduces all 20 rows |
| results_1911-12_first | 380 | 308 | reproduces all 20 rows |
| results_1911-12_second | 380 | 270 | reproduces all 20 rows |
| league_table_* (4) | 20 each | | P=W+D+L, points 2W+D, GF total = GA total (test) |
| facup_1910-11 | 72 (32 R1, 4 R1R, 16 R2, 4 R2R, 8 R3, 4 R4, 2 SF, F, FR) | | progression exact, Bradford City |
| facup_1911-12 | 86 (32 R1, 9 R1R, 16 R2, 5 R2R, 8 R3, 2 R3R, 4 R4, 4 R4R, 2 SF, 2 SFR, F, FR) | | progression exact, Barnsley |

No crowds except the finals. Qualifying rounds are not staged. 1910-11 R1 Grimsby Town v Croydon Common is kept as the printed 3-0 "(Match void)" with a note in the source column; the replay 8-1 on 18 January decides the tie.

## Ids and notes
- Manchester City `ardwick`, Manchester United `newton-heath`, Birmingham `small-heath`, Woolwich Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`, Glossop `glossop-north-end`, Bradford (Park Avenue) `bradford-park-avenue`. New record: `sutton-junction` (table-only; the only 1911-12 R1 club with none).
- 1910-11: Huddersfield Town new in the League; Wikipedia's 1910-11 page is self-contradictory on Grimsby (events text: made way for Huddersfield; a 30 May 1911 Daily Mirror citation headed "Barnsley and Grimsby Re-elected"); the City Ground list has Grimsby failing in 1910 (replaced by Huddersfield) and replacing Lincoln City in 1911. Both are in history.json; the staged era events already carry the 13 June 1910 election.
- 1911-12: Grimsby Town new in the League; Gainsborough Trinity failed re-election (replaced by Lincoln City).
- Christmas Day 1911 (Monday) was a match day: 12-25 bar dropped for 1911-12; 25 Dec 1910 was a Sunday, bar kept.

## What is printed / not
- AGM days, votes (except the Gainsborough 9 v 27 vote of 1912, already in the staged era event), venues: not printed; history entries are year-only. The only printed date near the 1911 meeting is the 30 May 1911 Daily Mirror report date (not the meeting day) and is kept in the notes only.
- Era events (new, unless already staged): `ifab-1912-goalkeeper-handling-penalty-area-only` (year only), `press-1912-kingaby-retain-and-transfer-upheld` (month). League elections, promotions, Charity Shields, FA Cup finals of 1910-12 and Huddersfield (13 Jun 1910) were already staged.

## Gaps
- Undated rows: 90, 133, 72, 110 (matches between clubs with no footballsite page). Crowds none. FA Cup qualifying rounds and attendances of rounds 1-4 and semi-finals.
- `staging.py validate --incoming R-538`: the only error is the `core/pack.json` seasons contiguity check (1908-09 to 1909-10 are R-537's lane, not folded yet). Calendar closing days are the latest dated match (placeholder).

## Next
1. Remaining dates from another free source for the clubs without a footballsite page.
2. Pack C 1912-13 and 1913-14: same method.
3. FA Cup qualifying rounds and crowds of the proper rounds.

## Fold (R-538, 2026-12-04)
- `incoming/R-538/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910-11/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1910-11/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1911-12/history.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1911-12/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
