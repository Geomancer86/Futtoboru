# R-568 research (PACK D): Scottish Division One 1919-20 to 1921-22, Scottish Cup 1919-20 to 1921-22

Branch `ws/R-R-568`, 2026-12-04. Files in `docs/data/`: `scottish_results_<s>.csv` (462 rows each, 1919-20 / 1920-21 / 1921-22), `scottishcup_<s>.csv` (61, 69, 77). Staged: `clubs.json` (9 printed-name placeholders), `era/events.json` (1: the 1920 Scottish Cup final). Tests `test_r568_*` in `tools/data/test_pack_ready.py`.

## Sources and checks
- Division One: RSSSF has no page for these seasons (`scot20`, `scot1920`, `scot21`, `scot22` 404). Scores: Wikipedia `sports results` grids (`action=raw`, 11 home blocks per call, rebuilt in code; 1921-22 page is `1921-22_Scottish_Division_One`). Dates: Celtic and Rangers season pages, filled only where home, away and score equal the grid cell (82 / 82 / 81 of 462 dated; one Celtic 1921-22 row, "20 Aug 1921 Hamilton H 3-1", matches no cell and is not used).
- Printed tables: all 22 rows rebuild except the known gaps in the test. 1919-20: the printed table does not balance (GF 1412, GA 1421); Clydebank prints 79-65 (grid 78-54; the 65 repeats Dundee's) and Kilmarnock GA 73 (grid 74); raw cells for both clubs re-read, grid kept. 1920-21: Celtic prints 89-31, grid 86-35 (printed GF 1330 / GA 1323 do not balance). 1921-22: printed Raith 19-13-10 66-43 and St Mirren 17-12-13 71-61 differ from the grid by one cell (St Mirren v Raith, raw wikitext 1-2 kept; a 1-1 would reproduce both rows).
- Division Two 1921-22: Wikipedia prints the table only (20 clubs; table balances, GF = GA = 1019), no grid, RSSSF has no page: no `scottish_results_1921-22_second.csv`; the table is checked in a test. Alloa Athletic champions.
- Scottish Cup: RSSSF `scotcuphistfull.html` (fetched at offset 212000), a dated list with replays. Only own dates (extra "(date)" column) and the final header are used; the round header date is never a tie date. Semi-final and final dates, venues and crowds from the Wikipedia season pages where they agree with the RSSSF header. 1920-21 and 1921-22 "(*)/(#)" venue marks resolved from the page footnotes.

## Oddities kept as printed
1. 1919-20 first round: Dundee 1-1 Airdrieonians, RSSSF prints "(?)" and no replay; Dundee are in round 2 (test lists the break). Albion Rovers v Huntingtower is "wo" (no goals).
2. 1920-21: RSSSF has East Stirlingshire 1-2 Partick Thistle (round 3); the Wikipedia prose says Partick won 2-0 (the staged final event repeats 2-0). RSSSF kept, noted on the row. The second replay Partick v Hibernian: RSSSF "(15 feb)", Wikipedia "Tuesday 21 February 1921 at Parkhead" (a Monday); RSSSF kept.
3. 1921-22 final crowd left blank: season page 70,000, final page (staged event) 75,000.
4. Celtic 1921-22 page lists Hamilton H twice (20 Aug 3-1 and 1 Mar 4-0): the second matches the grid.

## Club ids
Reused: all Division One clubs (`greenock-morton`, `clydebank` = the 1914 club, `dumbarton-harp`, `clachnacuddin` for Inverness Clachnacuddin, `boness`, `east-stirlingshire`, `peterhead-fc`, `stranraer-fc`, `elgin-city-fc`, `douglas-wanderers`, `dundee-hibernian`). New printed-name placeholders (`clubs.json`): `blairgowrie-amateurs`, `buckie-thistle`, `fraserburgh` (not `fraserburgh-wanderers`, dissolved 1905), `forres-mechanics`, `gala-fairydean`, `huntingtower`, `mid-annandale`, `inverness-citadel`, `vale-of-leithen`.

## Next
1. Division Two 1921-22 results (no free grid found); Division One dates for clubs other than Celtic and Rangers (other season pages).
2. Scottish Cup crowds and venues for rounds before the semi-finals.
3. Scottish League 1922-23 onward (Division Three from 1923-24).

## Fold (R-568, 2026-12-04)
- `incoming/R-568/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 8 new, 0 identical, 1 differing, 0 squads unioned
- `era/events.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- Conflicts (top-level record kept, sources unioned, notes appended):
  - clubs.json: `mid-annandale` differs from the top-level record (top-level kept, sources/notes merged)
