# R-564 research: Pack D reference data and season files, 1919-20 and 1920-21

Branch `ws/R-R-564`, 2026-12-04. Files: `docs/data/results_<s>_first/second.csv` (22-club divisions), `results_1920-21_third.csv`, `league_table_<s>_<div>.csv`, `facup_<s>.csv` (s = 1919-20, 1920-21); here `seasons/<s>/season.json` + `history.json`, `competitions.json` (football-league-third), `clubs.json` (west-stanley, castleford-town, thornycrofts-woolston, eccles-united), `era/events.json` (1 news event). Method of R-537/R-538.

## Sources (fetch tool only)
- Wikipedia "<s> Football League" (`action=raw`): final tables and the 22x21 grids (`match_HOME_AWAY`), read 5-6 home clubs per call. The fetch tool returns a model summary, so every division was rebuilt from the grid in code and compared with the printed table (P W D L GF GA Pts). Cells that failed the check were re-read raw as one `match_X_Y` parameter and the printed value used: 1919-20 First SHU v SUN 3-1 (summary read 3-2); 1919-20 Second WHU v LIN 1-1 (read 1-4, a neighbouring cell); 1920-21 First PNE v SHU 2-0 (read 1-0); 1920-21 Second STP-WOL row: WOL v STP 2-0 (read 1-2), CAR v STK 0-1 (read 0-0), SSH v BLP 1-0 (read 3-2); 1920-21 Third MIL v GRI 0-1 (read 0-2). The summary slipped one value in a row each time; after the re-reads all five divisions reproduce every table row (462 results each).
- Leeds City 1919-20 (Second Division): the grid has separate Leeds City and Port Vale columns; Leeds City's 8 played matches (BLP, COV, HUL, WOL home and away) are kept under `leeds-city` with a note, the other cells are `null` (Port Vale's 34 games are under `burslem-port-vale`). The printed row is "Port Vale (Leeds City)" 42 games; the table CSV carries one row for Port Vale with that note and the test adds Leeds City's games to Port Vale before comparing. No Leeds City dates were found.
- Wikipedia "<s> FA Cup": rounds 1-4 proper, replays, semi-finals, final. Progression checked in code (32/16/8/4/2/1 ties, winners = clubs of the next round, final winner Aston Villa 1920, Tottenham Hotspur 1921). Second replays use the replay code again (1920-21 R1 Chelsea-Reading, R3 Chelsea-Plymouth), the date separates them.
- Dates (First Division only): club season pages that print full match lists: Wikipedia season pages of Manchester United and Manchester City (both seasons) and Chelsea (1919-20 only; the 1920-21 Chelsea page has no match table), thevillablog.co.uk/results/<s>/ (Aston Villa), dailyafc.com/results/<s>/ (Arsenal). footballsite.co.uk is dead (brief). Each row checked in code: opponent, venue and score against the grid (score order of each page read from its header: club-first for the Wikipedia and Villa pages, home-first for the Arsenal page); date a real date inside the season; no two pages disagree (where two clubs' pages cover the same match they agree). The pages print no weekday: the weekday is computed, 143 of 190 dated 1919-20 rows are Saturdays, the others fall on Monday 1 and 8 September, Christmas, Boxing Day, 1 January, Easter 1920 and a few midweek days; most of them are printed by two clubs' pages that agree. A row is dated only when a page prints it; the source column carries ` date:<url>`.
- thecityground.com/re_election.php (re-election rows 1915, 1920, 1921), Wikipedia Leeds United (31 May 1920 election, 17 October 1919 formation), Sky Sports "How Arsenal were voted into the top flight over Tottenham in 1919" (10 March 1919, votes).

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1919-20_first | 462 | 190 | reproduces all 22 rows |
| results_1919-20_second | 462 | 0 | reproduces all 22 rows (Port Vale + Leeds City) |
| results_1920-21_first | 462 | 156 | reproduces all 22 rows |
| results_1920-21_second | 462 | 0 | reproduces all 22 rows |
| results_1920-21_third | 462 | 0 | reproduces all 22 rows |
| league_table_* (5) | 22 each | | notes as printed |
| facup_1919-20 | 72 (32 R1, 8 R1R, 16 R2, 1 R2R, 8 R3, 4 R4, 2 SF, F) | | progression exact |
| facup_1920-21 | 79 (32 R1, 7 R1R, 16 R2, 5 R2R, 8 R3, 2 R3R, 4 R4, 1 R4R, 2 SF, 1 SFR, F) | | progression exact |

Crowds only for the two finals (50,018 and 72,805). Qualifying rounds are not staged. The 1920-21 Manchester City v Everton match of 9 February 1921 (Man City page: "Abandoned, 0-0") is not in the grid and not a row; the replayed fixture is the 23 February row.

## Ids and notes
- Manchester City `ardwick`, Manchester United `newton-heath`, Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`, Birmingham `small-heath`, Leicester City `leicester-fosse`, Gillingham `new-brompton`, Port Vale `burslem-port-vale`, Millwall `millwall-athletic`, Brighton & Hove Albion `brighton-and-hove-albion`. New: `football-league-third` (competition), clubs `west-stanley`, `castleford-town`, `thornycrofts-woolston`, `eccles-united` (table/cup only, placeholder).
- 1920-21 Second Division: Birmingham and Cardiff City level on 58; order as the page's derived order (goal average, Birmingham 2.08, Cardiff 1.84).
- Conflicts kept as printed: Wikipedia "nine applicants" for the 1919 First Division places (including Chelsea and Stockport County) versus seven named by the staged event/Sky Sports; Chelsea "re-elected" (Wikipedia) versus included unanimously (Sky); Lincoln City replaced by Cardiff City (City Ground) versus replaced by Leeds United (Wikipedia League page, which also has Cardiff taking the second place); the 1920-21 League page prints Gillingham as re-elected and no label for Brentford (City Ground: both Pass).

## Gaps
- Dates: Second and Third Division rows undated (no free page found that prints a fixture list; only Wikipedia club season pages for a few clubs exist, not read); 272 undated First Division rows in 1919-20 and 306 in 1920-21; Leeds City's 8 games undated. Crowds none, qualifying rounds, proper-round crowds, Third Division clubs' pages.
- AGM days, votes for 1920 and 1921 (year-only entries); the expulsion day of Leeds City (printed only as "after 4 October 1919"). Vote counts of the 10 March 1919 meeting on expansion beyond the Arsenal vote.
- The 1920-21 Round 3 second replay venue (Ashton Gate, Bristol) is in the page prose, the table prints none: venue column left empty, noted in the source column.

## Validation
`staging.py validate --incoming R-564`: the only error is the `core/pack.json` seasons contiguity check (1915-16 to 1918-19 are R-563's lane, not folded yet): `[... '1914-15', '1919-20', '1920-21']`.

## Next
1. Dates for the Second and Third Divisions from club season pages (Wikipedia 1919-20/1920-21 season pages of Tottenham, Huddersfield, Birmingham, Cardiff, Crystal Palace and others; titles vary).
2. Pack D 1921-22 and later (Third Division North created 1921).
3. FA Cup qualifying rounds and proper-round crowds.

## Fold (R-564, 2026-12-04)
- `incoming/R-564/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `competitions.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1919-20/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920-21/history.json`: 6 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1920-21/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
