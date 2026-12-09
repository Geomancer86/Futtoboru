# R-574 research: Pack E foundation, 1925-26

Branch `ws/R-R-574`, 2026-12-04. Files: `docs/data/results_1925-26_first/second/third_north/third_south.csv` (22-club divisions, 462 rows each), `league_table_1925-26_<div>.csv` (4), `facup_1925-26.csv`; here `seasons/1925-26/season.json` + `history.json` and `clubs.json` (4 table-only records). `tools/data/pack_ready.py` SEASONS now runs to 1938-39; tests `tools/data/test_r574_pack_ready.py`. Method of R-567.

## Sources (fetch tool only)
- Wikipedia "1925-26 Football League" (`action=raw`): final tables (`win_/draw_/loss_/gf_/ga_`) and the 22x21 grids (`match_HOME_AWAY`), read 7-8 home clubs per call; the fetch tool returns a model summary, so each division was rebuilt from the grid in code and compared with the printed table. Cells that failed were re-read raw (one parameter) and the printed value used: First WBA v CAR 3-0 (read 3-2); Second SWA v PNE 4-1 (read 4-2; raw `match_SWA_PNE=4–1`, `match_PNE_SWA=4–2`); Third North SOU v WAL 1-1 (read 2-2; raw `match_SOU_WAL=1-1`, `match_WAL_SOU=2-2`). After the re-reads all four divisions reproduce every table row (88 of 88), and the division goal totals equal the printed infobox totals (1,703 / 1,487 / 1,628 / 1,555). No `table_exceptions.json` entry is needed. Table order checked by points, then goal average. Grid column codes differ from table codes on the page (AST/AVL, BLB/BLA, CLA/LEY, WED/SHW, BRI/BRC, B&BA/BOU): mapped by club, not by code.
- Dates (First Division only): Wikipedia Manchester City and Manchester United season pages (scores club first), thevillablog.co.uk/results/1925-26/ (Villa first), dailyafc.com/results/1925-26/ (home first). Each of the 4 x 42 rows was checked in code against the grid (opponent, venue, score) before a date was taken; where two pages cover a match they agree (no conflict, no mismatch). 156 First Division rows dated (168 page rows, 12 shared); Saturday 29 August 1925 to Saturday 1 May 1926. Weekdays computed, not printed. The source column carries ` date:<url>`.
- Wikipedia "1925-26 FA Cup": rounds 1-6 proper (first season of the modern numbering: R1 76 clubs, R2 38, R3 64, R4 32, R5 16, R6 8), replays, semi-finals (27 March 1926: Manchester City 3-0 Manchester United at Bramall Lane; Bolton 3-0 Swansea Town at White Hart Lane) and the final (Bolton Wanderers 1-0 Manchester City, Wembley, 24 April 1926, attendance 91,447, David Jack 76', referee I. Baker). Progression checked in code (38/19/32/16/8/4/2/1 ties; every winner is a club of the next round; the 45 round-3 entrants are the 40 First/Second Division clubs, Millwall, Bristol City, Crystal Palace, Plymouth Argyle and Corinthian). Second and later replays reuse the replay code (R1R...), the date separates them: round 1 Kettering v Worcester City (two replays), Bradford PA v Lincoln (two), Hartlepools v Blyth Spartans (three), Reading v Torquay (two), round 3 Derby v Portsmouth (two), round 6 Bolton v Nottingham Forest (two). Ties 3, 4, 32 and 38 of round 1 are dated 1-3 December as printed. Qualifying rounds not staged.
- thecityground.com/re_election.php: the 1926 re-elections (Walsall and Barrow in the North, Charlton Athletic and Queens Park Rangers in the South, all Pass, no dates or votes). Wikipedia League page markers: Stoke and Stockport County relegated to the Third North, Coventry City (16th in the North) "Transferred to the Third Division South".

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1925-26_first | 462 | 156 | reproduces all 22 rows |
| results_1925-26_second | 462 | 0 | reproduces all 22 rows |
| results_1925-26_third_north | 462 | 0 | reproduces all 22 rows |
| results_1925-26_third_south | 462 | 0 | reproduces all 22 rows |
| league_table_* (4) | 22 each | | positions as printed |
| facup_1925-26 | 153 (38 R1, 12 R1R, 19 R2, 4 R2R, 32 R3, 10 R3R, 16 R4, 3 R4R, 8 R5, 2 R5R, 4 R6, 2 R6R, 2 SF, F) | | progression exact |

Ids: Manchester City `ardwick`, Manchester United `newton-heath`, Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`, Birmingham `small-heath`, Leicester City `leicester-fosse`, Gillingham `new-brompton`, Port Vale `burslem-port-vale`, Millwall `millwall-athletic`, Bournemouth `afc-bournemouth`, Chesterfield `chesterfield-fc`, Southport `southport-central`, Corinthian `corinthians`, Rotherham United `rotherham-united` (the 1925 merger, a staged record of its own; the 1924-25 files carry `rotherham-county`). Cup-only non-league sides use the existing id of the same name (Clapton, Ilford, Kettering, Northfleet, St Albans, Chatham `chatham-town`, Barnet `barnet-fc`...), an identification by name that no source states; four sides had no id and get table-only records in `clubs.json` (Chilton Colliery Recreation, Lytham, Horden Athletic, Farnham United Breweries).

## Era events and history
- Era events: none added. Grepped core and staging: `ifab-1925-offside-two` (core, 1 June 1925, effective 1 September) and `ifab-1925-offside-two-staged-notes` (8 June 1925), `fa-1925-highbury-offside-trial`, the 1926 champions events (`press-1926-huddersfield-league-champions`, Wednesday, Grimsby, Reading), `fa-1926-cup-final-bolton-manchester-city`, `press-1925-chapman-joins-arsenal` are all there.
- history.json (9 rows): 4 tables, the cup final with semi-finals, promotion/relegation 1926, 2 re-election rows (year only), and the offside effect as printed (First Division goals 1,192 to 1,703; the law is not duplicated). No League or FA meeting day for June 1925 or 1926 was found on a free page read, so no AGM row carries a day.
- `season.json`: four Leagues + `fa-cup-1925-26` (`properClubs` 64 = round 3 proper, exempt count 45 at R3, placeholder exemption round per D30), calendar from the club pages and the FA Cup page (league 29 Aug 1925 to 1 May 1926; final Sat 24 April 1926).

## Gaps
- Dates: Second and Third Division rows undated; 306 of 462 First Division rows undated. No crowds except the final.
- Meeting days for the June 1925 IFAB/League/FA meetings and the 1926 re-elections; votes. The League page infobox says "Failed re-election" for the bottom two of each Third Division while the tables mark them re-elected and the City Ground list Pass (kept Pass).
- FA Cup qualifying rounds, proper-round crowds and replay venues; the six qualifying-round dates are in season.json notes only.
- Identity of the cup-only non-league clubs with the same-name ids is by name only.

## Next
1. Pack E 1926-27 and later (same method).
2. Second Division dates from club season pages (Wikipedia pages of Sheffield Wednesday, Derby, Chelsea, Wolves, Swansea...).
3. Third Division dates and FA Cup qualifying rounds 1925-26.

## Fold (R-574, 2026-12-04)
- `incoming/R-574/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1925-26/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
