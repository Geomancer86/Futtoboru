# R-586 research: Pack E, 1936-37 and 1937-38

Branch `ws/R-R-586`, 2026-12-04. Method of R-583. Files: `docs/data/results_<s>_first/second/third_north/third_south.csv` (462 rows each, 8 files), `league_table_<s>_<div>.csv` (8), `facup_1936-37.csv` (133 rows), `facup_1937-38.csv` (144 rows); here `seasons/<s>/season.json` + `history.json`, `clubs.json` (4 table-only records) and `era/events.json` (1 event). Era events grepped first: both Cup finals (incl. the first televised final, 30 Apr 1938), both Charity Shields and the six champions' events are already staged; only Ipswich Town's election of 30 May 1938 (date printed on the Ipswich Town page) was missing.

## Sources (fetch tool only)
- Wikipedia "1936-37 / 1937-38 Football League" (`action=raw&section=N`): 1936-37 sections 1/2 (First table, grid), 4 (Second), 7/8 (Third North), 10/11 (Third South); 1937-38 sections 2 (First), 5 (Second), 8 (Third North), 11 (Third South). The fetch tool returns a model summary; each division was rebuilt from the grid in code and compared with the printed table (22 of 22 rows per division).
- Cells that two reads gave differently were re-read raw as named `match_X_Y` lines and the raw line used (never the value that fits the table): 1936-37 Second CHF v FUL 4-1 (bulk 3-1); Third North MAN v STP 0-2, NWB v HAR 4-0, NWB v SOU 3-1, NWB v STP 1-1 (bulk misaligned), NWB v YOR 4-1 kept (a list read gave 2-1, two other reads 4-1); Third South SWI v WAT 1-1 (bulk 2-2); 1937-38 Second TOT v WHU 2-0 (bulk 1-3) and PLY v LUT 2-4 (bulk 1-1); Third South SWI v WAL 1-1 (bulk 2-3), MIL v CLA 3-0 (bulk 3-1), QPR v SWI 3-0 (bulk 3-1).
- Grid-v-table conflicts kept as printed and declared in `docs/data/table_exceptions.json`: 1937-38 Second (Tottenham Hotspur GF 75 v printed 76, Blackburn Rovers GA 79 v 80; cell BLB v TOT 2-0 read raw three times) and 1937-38 Third South (Clapton Orient GF 41 v 42, Bournemouth GA 56 v 57; cell CLA v B&BA 3-0 read raw three times). Division totals: the printed tables sum to the grid plus one goal in both.
- Dates (First and Second Division only): dailyafc.com/results/<s>/ (Arsenal), thevillablog.co.uk/results/<s>/ (Aston Villa), Wikipedia Manchester City and Manchester United season pages. Each page row was checked in code against the grid (opponent, venue, score) before a date was taken; no date conflicts between pages. Two page rows disagree with the grid score and are left undated: 1937-38 First Grimsby Town v Manchester City (page 2-1, grid 3-1, 27 Dec 1937) and 1937-38 Second Sheffield United v Manchester United (page 2-1, grid 1-2, 17 Feb 1938). The abandoned Manchester City v Brentford (28 Nov 1936) is not a result. Dated: 1936-37 First 120, Second 42; 1937-38 First 81, Second 81; Third Divisions none. The source column carries ` date:<url>`.
- Wikipedia "1936-37 / 1937-38 FA Cup" by section: rounds 1-6 proper, replays (date printed on each replay row), semi-finals and final. 1936-37: R1 34 ties, R2 17, R3 32, R4 16, R5 8, R6 4 (Wolverhampton v Sunderland had two replays, 10 and 15 March), SF 2, final Sunderland 3-1 Preston North End (1 May 1937, 93,495). 1937-38: R1 34 ties (Accrington v Lancaster Town second replay 6 Dec), R2 17 (page prints 15 December for two ties), R3 32 (Bradford City v Chesterfield second replay 17 Jan), R4 16, R5 8 (Aston Villa v Charlton second replay 21 Feb), R6 4, SF 2, final Preston North End 1-0 Huddersfield Town aet (30 April 1938, 93,497). Progression checked in code (every winner is a club of the next round; 64 clubs in round 3; no undecided tie). Second replays reuse the replay code, told apart by the date.
- thecityground.com/re_election.php: 1937 (Gateshead, Darlington; Exeter City, Aldershot: all Pass) and 1938 (Barrow, Accrington Stanley; Walsall: Pass; Gillingham: Fail, Ipswich Town elected); no dates or votes printed (year only). Ipswich Town page: "elected to the Football League on 30 May 1938". Gillingham page: the 1938 re-election bid failed, returned to the Southern League.

## Rows and checks
| File | Rows | Dated | Table check |
|---|---|---|---|
| results_1936-37 first / second / third_north / third_south | 462 each | 120 / 42 / 0 / 0 | 22 of 22 each |
| results_1937-38 first / third_north | 462 each | 81 / 0 | 22 of 22 each |
| results_1937-38 second / third_south | 462 each | 81 / 0 | 20 of 22 each (conflict declared) |
| league_table_* (8) | 22 each | | positions as printed; points = 2W+D; GF = GA in total |
| facup_1936-37 | 133 | | progression exact |
| facup_1937-38 | 144 | | progression exact |

## Ids
League clubs as in R-583 (`ardwick`, `newton-heath`, `royal-arsenal`, `small-heath`, `leicester-fosse`, `new-brompton`, `afc-bournemouth`, `chesterfield-fc`, `southport-central`, `burslem-port-vale`, `millwall-athletic`, `south-shields` for Gateshead). Ipswich Town `ipswich-town`. Cup non-league: the ids earlier lanes used for the same names (dartford, bath-city, ilford, dulwich-hamlet, corinthians, folkestone, southall, burton-town, ryde-sports, walthamstow-avenue, shildon, spennymoor, tunbridge-wells-rangers-fc, yeovil-and-petters-united, scarborough, lancaster-town, guildford-city, kettering, gainsborough-trinity, enfield, workington, scunthorpe-united for "Scunthorpe & Lindsey United" and "Scunthorpe United", wellington-town, blyth-spartans, stalybridge-celtic) and records whose staged notes tie name and era (peterborough-united 1934, morecambe-fc 1920, wigan-athletic 1932, boston-united 1933, worthing, cheltenham-town, kidderminster-harriers). Four sides get table-only records in `clubs.json` because no slug exists for the 1930s club: frickley-colliery, south-liverpool (the 1890s club is the separate `south-liverpool-1890s`), walker-celtic, westbury-united.

## Open (existing placeholder reused, no page ties it)
- `harwich-and-parkeston` (placeholder from 1900-02), `bromley` and `kings-lynn` (records of other eras), `chester` for "Chester City" (the 1885 club), `kidderminster-harriers`, `wellington-town`, `tunbridge-wells-rangers-fc`, `shildon`, `spennymoor`, `folkestone`, `enfield`: the 1930s side is the same name; no page read ties town and era.

## Gaps
- Third Division rows undated; 342 and 381 First and 381 Second Division rows undated (1936-37 First 342, Second 420; 1937-38 First 381, Second 381). No crowds except the finals and two semi-finals.
- Meeting days for the June League/FA meetings and the 1937/1938 re-elections (only Ipswich 30 May 1938); votes.
- FA Cup qualifying rounds, proper-round crowds and replay venues; scorers and the 1938 final referee's county.
- `core/pack.json` seasons-contiguity error in `staging validate --incoming` until R-585 (1934-36) folds: expected.

## Next
1. Pack E 1938-39 (same method).
2. Second Division dates from more club season pages; Third Division dates from club pages that print them.
3. FA Cup qualifying rounds 1936-38 and cup-only club ties by page link.

## Fold (R-586, 2026-12-04)
- `incoming/R-586/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 4 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936-37/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1936-37/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1937-38/history.json`: 9 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1937-38/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
