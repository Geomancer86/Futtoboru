# R-541 research: Pack C reference data, 1914-15 and Scottish League/Cup 1905-06 and 1906-07

Branch `ws/R-R-541`, 2026-12-04. Files: `docs/data/results_1914-15_first/second.csv`, `league_table_1914-15_first/second.csv`, `facup_1914-15.csv`, `scottish_results_1905-06.csv`, `_1906-07.csv`, `scottishcup_1905-06.csv`, `_1906-07.csv`; here `seasons/1914-15/season.json` + `history.json`, `clubs.json` (goole-town), `era/events.json` (2 Scottish table events). Tests: `test_r541_*` in `tools/data/test_pack_ready.py`.

## 1914-15 (method of R-537/R-538)
- Sources (fetch tool only): Wikipedia "1914-15 Football League" (`action=raw`, both 20x19 grids read 5 home clubs per call, rebuilt in code and compared with the printed table); "1914-15 FA Cup"; "1914-15 in English football" (3 Apr 1915 Middlesbrough v Oldham, war facts); footballsite.co.uk club pages (dates only): 10 First (Everton, Burnley, Man City, Sunderland, Liverpool, Aston Villa, Newcastle, Man United, Chelsea, Tottenham) and 7 Second (Wolves, Arsenal, Fulham, Leeds City, Forest, Leicester, Glossop) - the only clubs the site has for 1914-15; thecityground.com re-election list.
- Misreads re-read raw: First: Bolton v Middlesbrough (first read 0-0, raw 4-0 for `match_BOL_MID`); Second: Bristol City v Clapton Orient (read 2-0, raw 3-0), Derby v Grimsby (read 1-2 twice, raw `match_DER_GRI=1-1` on a third query; the table fixed it first: Derby 23-7-8 GA 33). After that all 40 table rows reproduce. All 289 + 224 footballsite rows agree with the grid (score and home/away) in code; weekday checked; one row dropped: Liverpool page "Sat Apr 12 | H | Sheffield United 2-1" (12 Apr 1915 was a Monday; undated).
- Dated from Wikipedia: Middlesbrough 4-1 Oldham 3 Apr 1915 (abandoned after 55 minutes, result stood).

| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1914-15_first | 380 | 290 | reproduces all 20 rows |
| results_1914-15_second | 380 | 224 | reproduces all 20 rows |
| league_table_1914-15_first/second | 20 each | | P=W+D+L, Pts=2W+D |
| facup_1914-15 | 78 (32 R1, 6 R1R, 16 R2, 4 R2R, 8 R3, 3 R3R, 4 R4, 2 R4R, 2 SF, F) | per-tie dates as printed | progression exact (32/16/8/4/2/1), Sheffield United |

Ids: Man City `ardwick`, Man United `newton-heath`, Birmingham `small-heath`, Arsenal `royal-arsenal`, Wednesday `sheffield-wednesday`, Gillingham `new-brompton`, Millwall `millwall-athletic`; new minimal club `goole-town`. FA Cup R1 Bristol Rovers v Southend is printed 16 Jan, replay 23 Jan (others 9 Jan). Final and SF venues from the page (Old Trafford, Ewood Park, Villa Park). Qualifying rounds not staged.
Season file: 8 qualifying stages, R1 9 Jan 1915 (36 League clubs + 16 Southern byes + 12 sixth-round winners). History: both tables, final, 1915 re-election (year only), the 3 Apr 1915 match, the Liverpool-United betting allegation (year only: no match date printed), Charity Shield 1914 not contested (year only).
Not printed anywhere read: the day of the 1915 AGM, the decision date to stop football, Arsenal's 1919 election.

## Scottish League Division One 1905-06 and 1906-07
- No RSSSF page exists for 1905-06..1908-09 (`scot1905.html` links 1904 and 1910; `scot1906.html` is 404). Scores: Wikipedia Division One grids (16 and 18 clubs, `match_X_Y` cells, 4-5 home clubs per call, rebuilt in code). Dates (R-513 1898-99 method): Celtic, Rangers and Hearts season pages, filled only where home, away and score equal the grid cell.

| File | Rows | Dated | Table check |
|---|---|---|---|
| scottish_results_1905-06 | 240 | 82 | 14 of 16 rows exact; Aberdeen (36-48 vs printed 37-49) and Falkirk (52-68 vs 53-69) one goal short each: the Aberdeen v Falkirk (2-0) and Falkirk v Aberdeen (1-1) cells are the only matches between them; re-read raw twice, same text; kept as printed. The printed table totals (773 goals) are consistent; the grid has 771. |
| scottish_results_1906-07 | 306 | 95 | all 18 rows exact |
| scottishcup_1905-06 | 40 (16 R1, 8+6 R2 incl. replays to a third, 4+1 QF, 2+2 SF, F) | SF, SF replays, F + 10 ties from club pages | progression exact (16/8/4/2/1), Hearts |
| scottishcup_1906-07 | 51 | club-page dates + final | progression exact, Celtic |

Conflicts kept as printed (dates NOT filled): 1905-06 Airdrieonians v Celtic 13 Jan 1906 (Celtic page 0-2, grid 2-5), Hearts v Queen's Park 17 Feb 1906 (Hearts page 0-1, grid 4-1); 1906-07 St Mirren v Hearts 22 Dec 1906 (Hearts page 2-0, grid 0-2), Hearts page row "11 May 1907 Hearts 3-3 Aberdeen" (the Celtic page has Hearts 3-3 Celtic that day; grid Hearts-Aberdeen 1-1). Rangers' own score is printed first on the Rangers pages (read that way). Division Two grids: no free results source (R-513); tables only.
Cup oddities: 1905-06 the page prints a "Second round third replay" Hibernian 2-1 Partick Thistle after the second replay with the same score: left out (the tie was decided; noted in the source column). 1906-07 first round: the page has "repeat" and "repeat replay" sections (Galston-Motherwell, Kilmarnock-Inverness Clachnacuddin, Partick-Dundee, Airdrie-Hearts): coded `R1r`/`R1r2` in page order with a source note, no reason printed. Round dates (27 Jan, 10 Feb 1906; 26 Jan, 9 Feb, 9 Mar 1907) are first-match dates and are not used as tie dates; 1906-07 SF replays dated from the Celtic page only. Finals agree with the staged events (28 Apr 1906 Ibrox 30,000; 20 Apr 1907 Hampden 50,000); Hearts page prints Hampden for 1906 and Tynecastle for the 1906 semi-final: main page kept.
Ids: club ids as R-527 (`boness` for both "Bo'ness" and "Bo'ness United", `dunfermline` for "Dunfermline", `dumfries-fc`, `ayr`); no staged record: `maxwelltown-volunteers`, `inverness-clachnacuddin`, `aberdeen-university`.
Staged events: `press-1906-scottish-league-tables-1905-06`, `press-1907-scottish-league-tables-1906-07` (both divisions as printed; Cowdenbeath 2-point deduction and Raith/East Stirlingshire play-off noted); final events 1906 and 1907 already staged.

## Checks
`python tools/data/validate.py`: 0 errors (PLACEHOLDERS.md reverted). `staging.py validate --incoming R-541`: 1 error, the expected `core/pack.json` seasons-contiguity check (1912-13 and 1913-14 are R-540's lane). pytest `-k "results or csv or facup or pack_ready or scottish"`: 75 passed.

## Gaps / next
- 1914-15: 91 First and 156 Second rows undated (clubs with no footballsite page: Bradford, Blackburn, Bolton, Boro, Notts, Oldham, Sheffield, Wednesday, Albion; Derby, Preston, Barnsley, Birmingham, Hull, Huddersfield, Orient, Blackpool, Bury, Bristol City, Stockport, Lincoln, Grimsby). FA Cup qualifying rounds, crowds.
- Scottish: 158 and 211 league rows undated (other clubs' season pages), Division Two results, the two grid cells.
- Next: Scottish Division One 1907-08 and 1908-09 (same method), Scottish Cup 1907-09.

## Fold (R-541, 2026-12-04)
- `incoming/R-541/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914-15/history.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1914-15/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
