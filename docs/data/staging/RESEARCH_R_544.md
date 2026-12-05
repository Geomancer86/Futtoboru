# R-544 research: Scottish League Division One and Scottish Cup 1910-11, 1911-12, 1912-13

Branch `ws/R-R-544`, 2026-12-04. Files: `docs/data/scottish_results_<s>.csv`, `scottishcup_<s>.csv` (three seasons each); here `clubs.json` (7), `era/events.json` (3 table events), `proposed/staging_corrections.json` (2 rows, `dunfermline`). Tests: `test_r544_*` in `tools/data/test_pack_ready.py`. R-541 CSV ids fixed: 1905-06 `dunfermline` -> `dunfermline-athletic`; 1906-07 `inverness-clachnacuddin` -> `clachnacuddin`.

## Sources and method
- RSSSF has no per-season League page for 1910-11 to 1912-13 (`tabless/scot1910.html` is 1909-10; 1911/12/13 404). Scores: Wikipedia Division One `{{#invoke:sports results}}` grids (`action=raw`, 6 home clubs per call, rebuilt in code). Dates: Celtic, Rangers and Hearts season pages, filled only where home, away and score equal the grid cell (93 / 96 / 94 of 306 dated).
- Scottish Cup: Wikipedia cup pages 1910-11 and 1912-13 (full); the 1911-12 page has only the semi-finals and the final, so every earlier round is from RSSSF `tabless/scotcuphistfull.html` (fetched at offsets 200400 to 207500: 1910/11, 1911/12, 1912/13 sections, read as structured lists; progression exact). RSSSF prints a round date plus, for some ties, an own date in an extra column: only those and club-page dates are used; the round date is never a tie date.
- Club pages: Maxwelltown Volunteers, Aberdeen University, Clachnacuddin, Dunfermline F.C. (1874), Dunfermline Athletic, 1905-06 and 1888-89 Scottish Cup wikitext (link targets).

## Table checks
| Season | Rows | Dated | Printed table reproduced |
|---|---|---|---|
| 1910-11 | 306 | 93 | all 18 rows exact |
| 1911-12 | 306 | 96 | 17 of 18 exact; Falkirk GA printed 33, grid 43 (the printed table's GF 815 and GA 805 do not balance; the grid balances at 815) |
| 1912-13 | 306 | 94 | all 18 rows exact (after 2 cell fixes below) |

Fetch misreads / cell conflicts (the summarising fetch is not stable; three reads of one cell gave different values):
- 1911-12 `RAN v AIR`: grid text 2-1, Rangers season page 4-1 (24 Feb 1912, home), printed Rangers GF 86 / Airdrieonians GA 41 need 4-1: kept 4-1 (source note on the row).
- 1911-12 `PAR v STM`: reads 0-3, 0-3, 0-0; printed rows of both clubs need 0-0: kept 0-0, marked derived. 1911-12 `MOR v ABE`: three reads 2-1; printed rows of both clubs and the goal total need 1-1: kept 1-1, marked derived.
- 1912-13 `CEL v QPA`: grid 1-1; Celtic page 1-0 (11 Jan 1913): 1-0. `QPA v HIB`: grid 2-5; the only single cell that balances Hibernian GA 54 and Queen's Park GF 34 is 3-5: kept 3-5, marked derived.
- Club-page conflicts left undated: 1910-11 Rangers v St Mirren 20 Aug 1910 (Rangers page 5-0, grid 1-0), Raith v Rangers 4 Feb 1911 (page "A 4-1", grid Rangers 4-1 at home), Hearts v Kilmarnock 17 Sep 1910 (page 1-2 at Rugby Park, grid Kilmarnock 3-1 Hearts); 1912-13 Hearts v Raith 30 Nov 1912 (page 6-0, grid 2-0), Rangers v Third Lanark 16 Nov 1912 (page 3-0, grid 2-1).
- The 1910-11 Rangers page lists two Raith away matches (27 Aug 2-0 and 4 Feb 4-1); the 27 Aug one matches the grid.

## Scottish Cup notes
- 1910-11: progression exact (16/8/4/2/1, Celtic; final and replay Ibrox 8 and 15 April 1911). RSSSF's "25 Jan" beside the Johnstone-Hamilton replay is not usable and not used. `Caledonian` on Wikipedia is `Inverness Caledonian` on RSSSF.
- 1911-12: progression exact; Hearts v Hibernian first replay is "match void" in RSSSF (kept as a row, `R1r`), repeat replay 10 Feb `R1r2`, second replay 14 Feb Ibrox `R1r3`; RSSSF dates East Stirlingshire v Dumbarton "20 jan" (before its round date 27 Jan; kept as printed). Hearts page prints 1-0 for the second-round tie v Dundee on 24 Feb, RSSSF 2-0 (RSSSF kept).
- 1912-13: Wikipedia round 1 has two ties; round 2 has 16 (the 14 other clubs join the two winners); two second replays and a QF second replay.
- The page for the 1912-13 final says "Sunday 12 April 1913" (a Saturday); RSSSF "12 april 1913".

## Clubs
- `maxwelltown-volunteers` (Dumfries, 1897-1908, re-formed 1908 as 5th KOSB), `5th-kosb`, `aberdeen-university` (1872 per infobox and history; categories say 1889), and four printed-name placeholders: `stanley-fc`, `annandale`, `beith`, `broxburn-athletic`.
- `inverness-clachnacuddin`: no new record. The Clachnacuddin F.C. page (Inverness, founded 1885, Grant Street Park, Merkinch) never says "Inverness Clachnacuddin" but name, town and era match the staged `clachnacuddin`: the 1906-07 and 1911-12 rows use `clachnacuddin`.
- `dunfermline`: the 1888-89 Scottish Cup page links "Dunfermline" to Dunfermline F.C. (1874), a separate club from Dunfermline Athletic (the page says the Athletic's founders broke away in April 1885). So `dunfermline` is the 1874 club (correction rows: founded 1874 and the note); the 1905-06 page links its "Dunfermline" to Dunfermline Athletic F.C., so R-541's row is `dunfermline-athletic`.

## Gaps / next
- 213 / 210 / 212 league rows undated (other clubs' season pages); Division Two results (no free grid).
- Cup ties without an own date (most rounds before the quarter-finals); crowds and venues for early rounds.
- Next: Scottish 1913-14 (20-club Division One) and 1914-15, Scottish Cup 1913-15.

## Fold (R-544, 2026-12-04)
- `incoming/R-544/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 6 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 3 new, 0 identical, 0 differing, 0 squads unioned
- `proposed/staging_corrections.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `beith` differs from the top-level record (top-level kept, sources/notes merged)
