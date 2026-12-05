# R-583 research: Pack E, 1932-33 and 1933-34

Branch `ws/R-R-583`, 2026-12-04. Method of R-577/R-579. Files: `docs/data/results_<s>_first/second/third_north/third_south.csv` (462 rows each, 8 files), `league_table_<s>_<div>.csv` (8), `facup_1932-33.csv` (153 rows), `facup_1933-34.csv` (143 rows); here `seasons/<s>/season.json` + `history.json` (8 rows each) and `clubs.json` (13 table-only records). No new era events: grepped first, every one is staged (Arsenal's titles 1933 and 1934, Chapman's death 6 Jan 1934, both Cup finals incl. the numbered shirts of 1933, Charity Shields, the 1932 Newport County/Thames elections).

## Sources (fetch tool only)
- Wikipedia "1932-33 / 1933-34 Football League" (`action=raw&section=N`): sections 2 and 3 (First: table plus grid), 5 and 6 (Second), 8 (Third North), 11 (Third South). The fetch tool returns a model summary; every division was rebuilt from the grid in code and compared with the printed table (88 of 88 rows per season to reproduce). Cells that failed or that two reads gave differently were re-read raw as named `match_X_Y` lines and the raw line used (never the value that fits the table): 1932-33 Second TOT v NTC 3-1 and PNE v SWA 1-0 (first bulk reads gave 3-0 and 3-1); 1932-33 Third North HAR v YOR 4-2 (bulk 2-0); 1932-33 Third South QPR v NPC 6-1 (bulk 5-1); 1933-34 First HUD v LEE 0-0 (bulk 1-1); 1933-34 Second the rows of BUR, GRI, MUN, PLY, PNE, SOU were re-read with opponent codes after a misaligned bulk read, and HUL v PNE 0-1, HUL v SOU 1-0 (bulk had them swapped). After these every table row of all 8 divisions reproduces and the division goal totals equal the printed infobox totals: 1932-33 First 1,645, Second 1,542, Third North 1,691, Third South 1,634; 1933-34 First 1,524, Second 1,441, Third North 1,800, Third South 1,526. No page grid-v-table conflict: `table_exceptions.json` is unchanged. Grid codes differ from table codes (AST/AVL, BLB/BLA, NOT/NFO, PTV/PVL, B&BA/BOU, BRI/BRC, CLA/LEY): mapped by club.
- Dates (First and Second Division only): thevillablog.co.uk/results/<s>/ (Villa first), dailyafc.com/results/<s>/ (home first), Wikipedia Manchester City and Manchester United season pages (club first; City in the First, United in the Second Division). Each page row was checked in code against the grid (opponent, venue, score) before a date was taken; no date conflicts between pages. Dated: 1932-33 First 120, Second 42; 1933-34 First 119, Second 42; Third Divisions none. One mismatch: the City page prints Tottenham 4-1 Manchester City on 14 April 1934, the grid (read raw: `match_TOT_MCI=5-1`) and the table agree on 5-1, so that row is undated and the page score is not used. Weekdays are computed, not printed. The source column carries ` date:<url>`.
- Wikipedia "1932-33 / 1933-34 FA Cup" by section: rounds 1-6 proper, replays (date printed on each replay row), semi-finals and final. 1932-33: R1 34 ties (68 clubs), R2 17, R3 32, R4 16, R5 8, R6 4, SF 2, final Everton 3-0 Manchester City (29 April 1933, Wembley, 92,950). Brighton & Hove Albion went from the extra preliminary round to round 5 (qualifying rounds not staged). 1933-34: same shape; final Manchester City 2-1 Portsmouth (28 April 1934, Wembley, 93,258). Progression checked in code (every winner is a club of the next round; 64 clubs in round 3; no undecided tie). Second replays reuse the replay code (R1R, R2R), told apart by the date (1932-33 Torquay v Bournemouth 30 Nov and 5 Dec; Coventry v Reading 15 and 19 Dec).
- thecityground.com/re_election.php: 1933 (New Brighton, Darlington; Newport County, Swindon Town: all Pass) and 1934 (Rotherham United, Rochdale; Bournemouth & Boscombe Athletic, Cardiff City: all Pass); no dates, votes or replacements printed (year only).

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1932-33 first / second / third_north / third_south | 462 each | 120 / 42 / 0 / 0 | 22 of 22 each |
| results_1933-34 first / second / third_north / third_south | 462 each | 119 / 42 / 0 / 0 | 22 of 22 each |
| league_table_* (8) | 22 each | | positions as printed; points = 2W+D |
| facup_1932-33 | 153 (34 R1, 9 R1R, 17 R2, 7 R2R, 32 R3, 7 R3R, 16 R4, 2 R4R, 8 R5, 2 R5R, 4 R6, 1 R6R, 2 SF, F) | | progression exact |
| facup_1933-34 | 143 (34 R1, 7 R1R, 17 R2, 3 R2R, 32 R3, 9 R3R, 16 R4, 5 R4R, 8 R5, 1 R5R, 4 R6, 2 SF, F) | | progression exact |

## Ids
League clubs as in R-579 (`ardwick`, `newton-heath`, `royal-arsenal`, `small-heath`, `leicester-fosse`, `new-brompton`, `afc-bournemouth`, `chesterfield-fc`, `southport-central`, `burslem-port-vale`, `millwall-athletic`, `clapton-orient`, `stoke`). Gateshead = `south-shields` (the staged record's page, Gateshead A.F.C., says South Shields moved to Gateshead in 1930 and was renamed). Chester = `chester` (the 1885 club of Chester City F.C.). Cup non-league: the ids earlier lanes used for the same names (barnet-fc, bath-city, corinthians, crook-town, dartford, denaby-united, dulwich-hamlet, folkestone, gainsborough-trinity, guildford-city, ilford, kettering, kingstonian, lancaster-town, margate, newark-town, northfleet, scarborough, scunthorpe-united, spennymoor, stalybridge-celtic, workington, yeovil-and-petters-united) and article-backed staged records of the club (cheltenham-town, darwen, hereford-united, oxford-city, mansfield-town); 13 sides get table-only records in `clubs.json` with the name as printed (altrincham-1933, boston-town-1932, epsom-town, hayes, london-paper-mills, lloyds-sittingbourne, marine, north-shields, romford-1932, ryde-sports, south-bank-st-peters, sutton-town, wycombe-wanderers-1932), because the older same-name records are table-only or placeholder records for another era or club.

## Gaps
- Third Division rows undated; 342 of 462 First and 420 of 462 Second Division rows undated per season (other club season pages exist, not read). No crowds except the finals.
- Meeting days for the June League/FA meetings and the 1933/1934 re-elections; votes.
- FA Cup qualifying rounds, proper-round crowds and replay venues.
- Cup-only club identity by name for the reused ids (open: romford, wycombe-wanderers, altrincham, ryde, boston records for the older same-name ids).
- `core/pack.json` seasons-contiguity error in `staging validate --incoming` until R-581 (1930-32) folds: expected.

## Next
1. Pack E 1934-35 onwards (same method; `&section=N` reads from the start, re-read failing rows raw with opponent codes).
2. Second Division dates from more club season pages; Third Division dates from club pages that print them.
3. FA Cup qualifying rounds 1932-34 and cup-only club ties by page link.

## Fold (R-583, 2026-12-04)
- `incoming/R-583/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 1 differing, 0 squads unioned
- `seasons/1932-33/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1932-33/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933-34/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1933-34/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `hayes` differs from the top-level record (top-level kept, sources/notes merged)
