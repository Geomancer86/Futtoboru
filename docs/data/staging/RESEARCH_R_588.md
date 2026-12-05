# R-588 research: Pack E, 1938-39

Branch `ws/R-R-588`, 2026-12-04. Method of R-583. Files: `docs/data/results_1938-39_first/second/third_north/third_south.csv` (462 rows each), `league_table_1938-39_<div>.csv` (22 each), `facup_1938-39.csv` (151 rows); here `seasons/1938-39/season.json` + `history.json` (8 rows), `clubs.json` (2 minimal records), `era/events.json` (1 event).

## Sources (fetch tool only)
- Wikipedia "1938-39 Football League" (`action=raw&section=N`): 2 (First), 5 (Second), 8 (Third North), 11 (Third South). Every division was rebuilt from the `match_X_Y` grid lines in code and compared with the printed table rows: 22 of 22 per division reproduce. Cells where bulk reads and raw single-line reads differed: the raw line was used (First DER v LIV 2-2, bulk gave 2-1; Second NEW v TOT 0-1, bulk gave 1-0; Third North NWB v ROC 3-1, bulk gave 2-0); in the Second Division FUL v SOU 1-1, WHU v MIL 0-0 and WHU v SHU 0-0 the second pair read of the 42 cells among FUL, MIL, NEW, SHU, SOU, TOT, WHU was used (first bulk values differed). No page grid-v-table conflict: `table_exceptions.json` unchanged. Positions: First as printed in the summary of the page (matches history); Second `team_order` line; Thirds by team number (page lists them in position order).
- Markers: First 21-22 relegated (Birmingham, Leicester); Second 1-2 promoted, 21 to the South (Norwich), 22 to the North (Tranmere); Thirds champion promoted, 21-22 re-elected (thecityground.com/re_election.php: all Pass, no votes or days, year only).
- Dates (First and Second only): dailyafc.com/results/1938-39/ (Arsenal), thevillablog.co.uk/results/1938-39/ (Villa), Wikipedia Manchester United (First) and Manchester City (Second) season pages. Each page row checked in code against the grid (opponent, venue, score) before its date was taken; no date conflicts. First 120 dated, Second 41 dated, Thirds none. One mismatch: the Manchester City page prints Sheffield Wednesday three times (8 Oct away, 22 Oct 3-2 home, 26 Apr 1-1 home), the grid has MCI v SHW 1-1 only; the 22 Oct row matches no grid cell as printed, so it is not used (the cell MCI v SHU 3-2 stays undated; not inferred).
- FA Cup: Wikipedia "1938-39 FA Cup" sections 3-10 (R1-R6, SF, final). R1 34 ties (8 replays), R2 17 (6 rows incl. 3 replays of Mansfield v Halifax, told apart by date), R3 32, R4 16, R5 8, R6 4, SF 2, final Portsmouth 4-1 Wolverhampton Wanderers (29 April 1939, Empire Stadium, 99,370). Progression exact in code (every winner is in the next round; 68/34/64/32/16/8/4/2 clubs). Semi-final crowds not printed.

## Ids
League clubs as in R-583/R-579; Gateshead = `south-shields`; Hartlepools = `hartlepools-united`; Ipswich Town = `ipswich-town`. FA Cup non-league (link target of the page read, checked against the staged record's article): stalybridge-celtic, folkestone, colchester-united, lowestoft-town, gainsborough-trinity, scarborough, street, peterborough-united, hayes, corinthians (Corinthian F.C.), lancaster-town (Lancaster City), scunthorpe-united, cheltenham-town, yeovil-town (Yeovil Town F.C.), wellington-town (Wellington Town = Telford United article), walthamstow-avenue, tunbridge-wells-rangers (Tunbridge Wells F.C.), horden-athletic (Horden Community Welfare article: Horden Athletic 1907, Horden Welfare 1928, 1938-39 round 2 lost 3-2 at home to Newport County: ties), chorley, north-shields, kidderminster-harriers, guildford-city, workington, aldershot. New minimal records: `runcorn` (Runcorn F.C. article: Cheshire, 1918), `chelmsford-city` (article: club closed 1938 and reformed as Chelmsford City; the 1878 club stays `chelmsford`).

## Open
- `bromley`: staged record is a table-only 1894-96 Southern League record; the page links Bromley F.C. which was not read: reused, no page ties it.
- `apsley`: staged placeholder; the page links Hemel Hempstead Town F.C. (printed label Apsley); no `hemel-hempstead-town` tie checked: reused, open.
- `scarborough`, `guildford-city`, `workington`, `aldershot`: reused as in R-583/R-587 verdicts, links not re-read for 1938-39 beyond the labels.
- Third Division rows and most First/Second rows undated; no crowds except the final; qualifying rounds not staged.
- The 1939-40 abandonment and regional leagues were already staged (press-1939-0903-football-league-abandoned, press-1939-regional-wartime-leagues), so no new event; new event: numbered shirts ruled mandatory for 1939-40 (year only, from the Wikipedia squad-number article).
- `core/pack.json` seasons-contiguity error in `staging validate --incoming R-588` until R-585 (1934-36) and R-586 (1936-38) fold: expected.

## Next
1. 1939-40 abandoned season pack (3 rounds of fixtures) if wanted.
2. Third Division and more First/Second Division dates from club pages that print them.
3. Link check for `bromley` and `apsley`.

## Fold (R-588, 2026-12-04)
- `incoming/R-588/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1938-39/history.json`: 8 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1938-39/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
