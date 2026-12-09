# R-579 research: Pack E, 1928-29 and 1929-30

Branch `ws/R-R-579`, 2026-12-04. Method of R-574 (RESEARCH_R_574.md). Files: `docs/data/results_<s>_first/second/third_north/third_south.csv` (462 rows each, 8 files), `league_table_<s>_<div>.csv` (8), `facup_1928-29.csv` (136 rows), `facup_1929-30.csv` (145 rows); here `seasons/<s>/season.json` + `history.json` (8 rows each), `clubs.json` (24 table-only records), `era/events.json` (1 event).

## Sources (fetch tool only)
- Wikipedia "1928-29 / 1929-30 Football League" (`action=raw`): final tables (`win_/draw_/loss_/gf_/ga_`) and the 22x22 grids (`match_HOME_AWAY`), read 10-11 home clubs per call as one line of 21 scores in a fixed away order, then every division rebuilt in code and compared with the printed table. The fetch tool returns a model summary and the one-line form misplaced single cells (about 25 across the 8 divisions); every club row that failed the table check was re-read as raw named `match_X_Y` parameters and the named value used (Second 1928-29 PTV row, Third North 1928-29 DON/LIN/SSH/ROC rows, Third South 1928-29 CRY/PLY/FUL/QPR/LUT/WAT/WAL rows, Second 1929-30 CHE/OLD/BRY/WOL/NOT/MIL/PNE rows; First 1929-30 LEI v MCI re-read 3-1). Grid column codes differ from table codes (AST/AVL, BLB/BLA, WED/THW, BRI/BRC, CLA/LEY, B&BA/BOU, NOT/NFO): mapped by club.
- After the re-reads every table row reproduces except the printed page conflicts below (declared in `docs/data/table_exceptions.json`, grid kept as printed): First 22/22 both seasons; Second 1928-29 20/22 (PNE GF, OLD GA), 1929-30 22/22; Third North 1928-29 20/22 (SSH GA, ROC GF), 1929-30 18/22 (HAR GF, PTV GA, NWB GF, CRL GA); Third South 1928-29 20/22 (FUL GF, WAT GA, 3 goals), 1929-30 18/22 (TOR v NWC 2-0, FUL v CRY 1-1). Division goal totals printed v grid: First 1,688 = 1,688 and 1,758 = 1,758; Second 1,576 v 1,575 and 1,513 = 1,513; Third North 1,696 v 1,695 and 1,681 v 1,679; Third South 1,614 v 1,611 and 1,632 v 1,629. In each conflict the cell was read raw twice and the printed value kept; the table and the infobox total agree with each other.
- Wikipedia "1928-29 / 1929-30 FA Cup": rounds 1-6 proper (R1 68 clubs, 34 ties; R2 17; R3 32; R4 16; R5 8; R6 4), replays with the date printed on each replay row (the home club of a replay row as printed), semi-finals (1929: Bolton 3-1 Huddersfield at Anfield, Portsmouth 1-0 Villa at Highbury; 1930: Huddersfield 2-1 Wednesday at Old Trafford, Arsenal 2-2 Hull at Elland Road, replay 1-0 on 26 March at Villa Park round `SFR`) and finals (27 April 1929 Bolton 2-0 Portsmouth, 92,576; 26 April 1930 Arsenal 2-0 Huddersfield, 92,488). Progression checked in code (every winner is a club of the next round; 64 clubs in round 3; no undecided tie). Doncaster v Stoke (R3 1930) is dated 16 January as printed; all other ties carry the round date.
- thecityground.com/re_election.php: 1929 (Hartlepools Pass, Ashington Fail replaced with York City; Exeter, Gillingham Pass) and 1930 (Halifax, Barrow Pass; Gillingham Pass, Merthyr Fail replaced with Thames); no dates or votes.

## Ids
League clubs as in R-574 (`ardwick`, `newton-heath`, `royal-arsenal`, `small-heath`, `leicester-fosse`, `new-brompton`, `afc-bournemouth`, `chesterfield-fc`, `southport-central`, `burslem-port-vale`, `millwall-athletic`, `clapton-orient`, Carlisle `carlisle-united`, York `york-city`, Bradford City `bradford-city`). Cup non-league: reused only the ids verified by a club article in R-578 (ilford, northfleet = Northfleet United, southall, worcester-city, wellington-town, bath-city, folkestone, leyton (open per R-578), kettering, chatham-town, corinthians, mansfield-town, dulwich-hamlet, sittingbourne) and the staged records whose own sources are the club article (gainsborough-trinity, poole, scarborough, grantham-town, spennymoor, york-city). The 1928-29 and 1929-30 cup pages' link targets were not re-read (the fetch summary does not print them): those reuses rest on the staged records' articles and the printed name. No page read ties an existing record to the 24 other names: they are table-only placeholder records in `clubs.json` with the name as printed (a `-1928` / `-1929` suffix where the bare slug is an older different record: rhyl-athletic, wellingborough-town, woking, tunbridge-wells-rangers, barry, aldershot).

## Era events and history
- Era events grepped: carlisle 1928 and thames 1930 elections, both champions rows, relegation of Cardiff, the 1929 and 1930 Charity Shields and Cup finals are staged. Added `league-1929-new-member-york-city` (placeholder month date, no source prints a day).
- history.json: 4 tables, cup final with semi-finals, promotion/relegation, 2 re-election rows (year only) per season. No League or FA meeting day found on a free page.
- `season.json`: four Leagues + `fa-cup-<s>` (properClubs 64, exempt count 47 placeholder), calendar: cup dates from the page; league opening/closing Saturdays are placeholders (no season dates printed, no club season page read).

## Gaps
- Dates: every League row undated (no club season pages read in this batch); no crowds except the finals.
- The unlocated cells of the five goal conflicts; FA Cup qualifying rounds; replay venues; cup-only club identity by name for the reused ids.
- `core/pack.json` seasons-contiguity error in `staging validate --incoming` (1926-27 and 1927-28 come with R-577): expected.

## Next
1. First Division dates for 1928-29 and 1929-30 from the Manchester City / Manchester United / Aston Villa / Arsenal season pages, as in R-574.
2. Cup non-league ids of 1928-30 by the R-578 page-link method.
3. Pack E 1930-31 and later.

## Fold (R-579, 2026-12-04)
- `incoming/R-579/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 18 new, 0 identical, 6 differing, 0 squads unioned
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928-29/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1928-29/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929-30/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1929-30/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `annfield-plain` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `shirebrook` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `barking-town` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `peterborough-and-fletton-united` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `shildon` differs from the top-level record (top-level kept, sources/notes merged)
  - clubs.json: `nunhead` differs from the top-level record (top-level kept, sources/notes merged)
