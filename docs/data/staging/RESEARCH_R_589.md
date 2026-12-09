# R-589 research (PACK E): Scottish League and Cup 1925-26 to 1931-32

Branch `ws/R-R-589`, 2026-12-04. Files in `docs/data/`: `scottish_results_<s>.csv` (Division One, 380 rows each, seven seasons), `scottishcup_<s>.csv` (80, 74, 69, 76, 79, 77, 55 rows). Staged here: `clubs.json` (12 printed-name placeholders + `edinburgh-city-1928`), `era/events.json` (7 table events, one per season, both divisions). Tests `test_r589_*` in `tools/data/test_pack_ready.py`. No season.json files.

## Scottish League (Wikipedia season pages, raw wikitext `section=1` table / `section=2` grid through the summarising fetch tool)
- Division One grids rebuilt in code against the printed tables. Exact (20 of 20 rows): 1927-28, 1930-31, 1931-32. Page inconsistencies kept as printed (grid kept in the CSV, gaps pinned in the test): 1925-26 eight rows (St Mirren, Motherwell, Rangers, Cowdenbeath, Hamilton, Hibernian, St Johnstone, Clydebank; the printed GF total 1,338 also differs from GA 1,337); 1926-27 Falkirk (printed W15 D12 L11, grid W16 D10 L12; the Falkirk row and column were re-read and agree); 1928-29 Dundee (printed GA 59, grid 69; printed GA total 1,411 v GF 1,421); 1929-30 St Mirren, Ayr United, Queen's Park (printed totals balance at 1,392, the grid sums to 1,386).
- Cell reads: one cell differs between two reads (1929-30 Queen's Park v Partick Thistle 4-1 in the full-grid read, 1-0 in a second read of the row); the first read is kept and pinned. The header codes of the 1929-30 grid list DNU before DND; the printed rows show the first of the pair is Dundee (the grid rows then rebuild both clubs' printed rows).
- Division Two: no results grid on any of the seven pages, so no `_second.csv`; the printed tables are in the test (20 clubs, 38 games each, W = L, GF = GA) except 1928-29 (Bathgate resigned and expunged, Arthurlie resigned with fixtures standing at 32 games, Bo'ness 35, the rest 36) and 1931-32 (printed GF 1,643, GA 1,635). Both are in the table events.
- Dates were not added to the grids (Celtic/Rangers date pages not read this batch); `date` blank.
- Division Three 1925-26 is in the staged `press-1926-scottish-third-division-abandoned` event; not repeated.

## Scottish Cup (RSSSF scotcuphistfull.html, offset 232000, one read for all seven seasons)
- Method of R-570: a round header date is never a tie's date; own "(date)" columns are used; finals (and replays) take the date printed in their header (all agree with the staged final events). Semi-final dates and crowds are not printed on RSSSF: blank (venues from the page's legend).
- Codes: `R1`..`R3`, `QF`, `SF`, `F`; replays `r`, `r2`, `r3` (`Fr` the replayed final); `rep` = a "Repeat" round for an abandoned tie (1926-27 Dykehead v Montrose, 1930-31 Bo'ness v Alloa Athletic and Montrose v Civil Service Strollers; the abandoned rows keep their printed score and say so).
- "wo" walkovers (1927-28 Hibernian v Dykehead, 1928-29 Dunkeld and Birnam v Clackmannan): no score; the club that plays the next round is named in the row note. "!" marks (big wins) kept in the note.
- Checked in code: every tie is decided; each winner is in the next printed round; no loser plays later (no printed breaks this batch). 1931-32 third round: four byes printed (Airdrieonians, Hamilton, Partick Thistle, Dunfermline).
- Ids: R-570 precedents. `arbroath-athletic` (printed "Arbroath Athletic(NL)" 1926-27) stays apart from `arbroath`. 12 new printed-name placeholders (Burntisland Shipyard, Elgin City, Falkirk Amateurs, Huntly, Inverness Clachnacuddin, Keith, Leith Amateurs, Murrayfield Amateurs, Nairn County, Peterhead, Stranraer, Tarff Rovers). `edinburgh-city-1928`: the 1928 club (Wikipedia page "Edinburgh City F.C. (1928)": founded 1928, stopped 1955), separate from the staged 1966 `edinburgh-city-fc`; used in 1931-32 Division Two and the 1928-29, 1930-31 and 1931-32 cup rows.

## Next
1. Division One dates (Celtic and Rangers season pages) and semi-final dates/crowds (Wikipedia season pages).
2. Scottish League 1932-33 onward; Division Two 1925-26 to 1931-32 dated lists if RSSSF prints them.

## Fold (R-589, 2026-12-04)
- `incoming/R-589/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 12 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
