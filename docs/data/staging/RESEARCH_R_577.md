# R-577 research: Pack E, 1926-27 and 1927-28

Branch `ws/R-R-577`, 2026-12-04. Files: `docs/data/results_<s>_first/second/third_north/third_south.csv` (462 rows each, 8 files), `league_table_<s>_<div>.csv` (8), `facup_1926-27.csv` (150 rows), `facup_1927-28.csv` (131 rows); here `seasons/<s>/season.json` + `history.json`, `clubs.json` (13 table-only records) and `era/events.json` (4). `docs/data/table_exceptions.json` gets three 1926-27 `conflict` entries (and `test_r571_pack_ready.py` pins them). Method of R-574.

## Sources (fetch tool only)
- Wikipedia "1926-27 / 1927-28 Football League" (`action=raw`): final tables and 22x21 grids. The fetch tool returns a model summary and misreads cells now and then (the same cell came back as 8-2 and 2-2, 2-0 and 2-1 in different calls), so every division was rebuilt from the grid in code and compared with the printed table (88 of 88 rows per season to reproduce); every cell of a failing row was re-read by itself and, from then on, with `&section=N` (the Results section only: 3, 6, 9, 12; tables 2, 5, 8, 11), which returned stable verbatim lines. Grid codes differ from table codes (AST/AVL, BLB/BLA, WED/THW, CLA/LEY, BRI/BRC, B&BA/BOU): mapped by club.
- Results of the re-reads: 1927-28 reproduces all four divisions (division goals 1,765 / 1,607 / 1,676 / 1,680 = the printed infobox totals); one cell fixed (SHU v MUN read 2-3 in a bulk call, 2-1 verbatim by section). 1926-27: Third South reproduces fully (1,592); First, Second and Third North each keep one grid cell that disagrees with the printed table, read raw several times and kept as printed (declared in `table_exceptions.json`): First ARS v WHU 8-2 (table implies 2-2; dailyafc.com prints 2-2), Second SSH v NOT 1-0 (table implies 1-1), Third North CHF v NWB 3-4 (table implies 3-1). One more Third North cell read wrongly in bulk (HAR v LIN 1-2 read, 1-1 by section) and two Second cells (FUL v NOT, FUL v SWA) were fixed by section reads. Stockport County 1926-27: `adjust_points_STP=-2`, so 49 points (history `adjustment`).
- Dates (First and Second Division only): Wikipedia Manchester City season pages (City were in the Second Division in both seasons; 42 rows each, club first), Manchester United season pages (club first), thevillablog.co.uk/results/<s>/ (Villa first), dailyafc.com/results/<s>/ (home first). Each page row was checked in code against the grid (opponent, venue, score) before a date was taken; 1 mismatch (dailyafc ARS v WHU 16 Oct 1926 printed 2-2, grid 8-2: left undated), no date conflicts between pages. Dated: 1926-27 First 119, Second 42; 1927-28 First 120, Second 42; Third Divisions none. Weekdays computed, not printed. The source column carries ` date:<url>`.
- Wikipedia "1926-27 / 1927-28 FA Cup" by section: rounds 1-6 proper, replays, semi-finals and final. 1926-27: R1 38 ties (76 clubs), R2 19, R3 32, R4 16, R5 8, R6 4, SF 2, final Cardiff City 1-0 Arsenal (23 April 1927, Wembley, 91,206, Ferguson 74', referee W. F. Bunnell; the only time the Cup left England). 1927-28: R1 34 ties (68 clubs; as the page prints them, Barrow and Torquay United absent, Torquay "did not enter"), R2 17, R3 32, R4 16, R5 8, R6 4, SF 2 plus two replays (Huddersfield v Sheffield United 2-2, 0-0, 1-0), final Blackburn Rovers 3-1 Huddersfield Town (21 April 1928, 92,041, referee T. G. Bryan). Progression checked in code (every winner is a club of the next round; semi-final winners are the finalists; R3 entrants 45 and 47). Second replays reuse the replay code (R3R, R4R), SF replays are `SFR`; the date separates them.
- thecityground.com/re_election.php: 1927 (Accrington Stanley and Barrow pass; Watford passes; Aberdare Athletic fail, replaced by Torquay United) and 1928 (Durham City fail, replaced by Carlisle United; Nelson, Merthyr Town, Torquay United pass). No dates or votes printed.
- Era events (grepped core and staging first: none for 1927/1928 England): `fa-1927-cup-final-cardiff-city-arsenal` (Wikipedia "1927 FA Cup final": line-ups, the goalkeeper incident, Abide with Me, first cup final on BBC radio), `press-1927-first-league-match-radio-commentary` (Teddy Wakelam page prints Arsenal v Sheffield United 1-1 and "a week after" 15 January 1927 but no date; 22 January 1927 is the Arsenal season page / dailyafc date of that fixture, flagged in the notes), `press-1928-dixie-dean-60-league-goals` (Dean page prints 60 League goals, 63 in all competitions, no date of the 60th: season certainty), `fa-1928-cup-final-blackburn-rovers-huddersfield-town`.

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1926-27_first | 462 | 119 | 20 of 22 rows (ARS, WHU: printed conflict) |
| results_1926-27_second | 462 | 42 | 20 of 22 (SSH, NOT: printed conflict) |
| results_1926-27_third_north | 462 | 0 | 20 of 22 (CHF, NWB: printed conflict) |
| results_1926-27_third_south | 462 | 0 | 22 of 22 |
| results_1927-28 (4) | 462 each | 120 / 42 / 0 / 0 | 22 of 22 each |
| league_table_* (8) | 22 each | | positions as printed; Stockport points 49 with note |
| facup_1926-27 | 150 (38 R1, 13 R1R, 19 R2, 3 R2R, 32 R3, 5 R3R, 16 R4, 6 R4R, 8 R5, 1 R5R, 4 R6, 2 R6R, 2 SF, F) | | progression exact |
| facup_1927-28 | 131 (34 R1, 6 R1R, 17 R2, 2 R2R, 32 R3, 3 R3R, 16 R4, 3 R4R, 8 R5, 1 R5R, 4 R6, 2 SF, 2 SFR, F) | | progression exact |

Ids: Manchester City `ardwick`, Manchester United `newton-heath`, Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`, Birmingham `small-heath`, Leicester City `leicester-fosse`, Gillingham `new-brompton`, Port Vale `burslem-port-vale`, Stoke `stoke`, Millwall `millwall-athletic`, Bournemouth `afc-bournemouth`, Chesterfield `chesterfield-fc`, Southport `southport-central`, Corinthian `corinthians`, Rotherham United `rotherham-united`, Clapton Orient `clapton-orient`.
Cup-only non-league clubs: an existing id is reused where the staged record is an article-backed club record of that name (Clapton, Lowestoft Town, Weymouth, Bishop Auckland, Crook Town, Rhyl, Kettering, London Caledonians, Dulwich Hamlet, Gainsborough Trinity, Sittingbourne, Bath City, Poole (also "Poole Town"), Spennymoor, Wellington Town, Barnet, Denaby United...) or a table-only record that is itself the name as printed (Woking, Ilford, Southall, Dartford, Desborough Town, Oswestry Town, Chilton Colliery Recreation); 13 sides get new table-only placeholder records in `clubs.json` (Mexborough Athletic, Barking Town, St Albans City, Boston, Bedlington United, Northfleet United, Nunhead, Kingstonian, Annfield Plain, Shildon, Shirebrook, Botwell Mission, Peterborough & Fletton United) because the older records are another club (Mexborough wound up 1900, St Albans folded 1899, Boston 1878 club dissolved 1892, `boston-town` the 1964 club, "Shildon United") or a different name. Still by name only, no source states them: the reused ids Stockton, Leyton, Worksop Town, Mansfield Town, Workington, Aldershot, and the existing placeholders above.

## Gaps
- Dates: Third Division rows undated everywhere; 343 of 462 First and 420 of 462 Second Division rows undated (Wikipedia season pages for other clubs exist but were not read in the time). No crowds except the finals.
- Meeting days for the June IFAB/League/FA meetings and the 1927/1928 elections; votes.
- FA Cup qualifying rounds, proper-round crowds and replay venues; 1927-28 round 1 shows 34 ties only (Barrow, Torquay United not in the tables).
- The era events' line-ups for later rounds; the radio event date is inferred from the match date on two pages (flagged `unverified`).
- Three printed grid-vs-table conflicts in 1926-27 (kept as printed).

## Next
1. Pack E 1928-29 onwards (same method; use `&section=N` reads from the start, they were far steadier than whole-page reads).
2. Second Division dates from more club season pages (Wolves, Swansea, Southampton, Chelsea...), Third Division dates from club pages that print them.
3. FA Cup qualifying rounds 1926-27 and 1927-28.

## Fold (R-577, 2026-12-04)
- `incoming/R-577/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926-27/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1926-27/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927-28/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1927-28/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `st-albans-city` differs from the top-level record (top-level kept, sources/notes merged)
