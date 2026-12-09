# R-546 research (PACK C): Scottish Division One 1913-14 and 1914-15, Scottish Cup 1913-14; Irish League and Cup 1905-06 to 1909-10

Branch `ws/R-R-546`, 2026-12-04. Files in `docs/data/`: `scottish_results_1913-14.csv` (380), `scottish_results_1914-15.csv` (380), `scottishcup_1913-14.csv` (10), `irish_results_<s>.csv` 1905-06..1909-10 (56, 56, 56, 54, 56), `irishcup_<s>.csv` (12, 11, 14, 15, 10). Staged: `era/events.json` 2 table events (Scottish Division One 1913-14, 1914-15). Tests `test_r546_*` in `tools/data/test_pack_ready.py`.

## Sources and checks
- 1914-15 Division One: RSSSF `tabless/scot15.html` (dated list, 380 lines). The fetch summariser dropped 6 matches on the first pass; they were found by code (missing home-away pairs) and asked for by name (28 Sep and 21 Sep 1914 lines). All 20 rows W D L GF GA rebuild from the grid.
- 1913-14 Division One: Wikipedia grid (RSSSF has no 1913-14 page: `scot14`, `scot1914`, `scot1915` 404). Undated. All 20 rows rebuild. Queen's Park v Rangers cell is a wikilink (`0-6`).
- Scottish Cup 1913-14: the Wikipedia page prints only the "fourth round" (4 ties, no dates), the semi-finals and the final with replay; rounds 1-3 are not on the page and no free source found. Third Lanark v Stevenston United cell prints `1-1 0-0 1-0` unlabelled: staged as QF, QFr, QFr2 in printed order (home side per game not printed). Staged `press-1914-scottish-cup-final-celtic-hibernian` agrees with the F/Fr rows.
- Scottish Cup 1914-15: not played (RSSSF scotcuphist: "1915-19 no competition due to war"); no file.
- Irish League 1905-06 to 1909-10: Wikipedia season grids; undated. All five tables rebuild (1908-09: Bohemians v Belfast Celtic and Cliftonville v Bohemians not played, 54 rows; the page's grid still carries the reverse fixtures). The staged `press-190x-irish-league-*` events (champion, points) agree; no new Irish events needed.
- Irish Cup: Wikipedia season pages; dates only for finals; crowds from the staged final events (season pages print none, except 1906-07 replay 10,000), said in the source cell.

## Oddities kept as printed
1. Irish Cup 1905-06: Royal Irish Regiment beat Bohemians 2-1 in the first-round replay, yet the page puts Bohemians in the quarter-final on a bye and Royal Irish Regiment nowhere; the test lists this as a known break.
2. 1908-09 Irish Cup semi-final: Cliftonville 2-0 Distillery (replay ordered after a protest), replay Cliftonville 2-3 Distillery (page does not bold the winner), second replay Cliftonville 3-2. The summarising tool gave different home/away orders and a Linfield-Distillery QF score twice; the raw wikitext rows were requested again (Linfield 0-4 Distillery, Cliftonville 2-3 Distillery, Derry Celtic 0-1 Glentoran in the first-round replay).
3. 1909-10 Irish Cup: Cliftonville 2-0 Shelbourne void (replay ordered after a pitch protest); the page starts at the quarter-finals.
4. Walkover rows (1907-08 Belfast Celtic v Reginald, 1908-09 Cliftonville v Dublin University) have empty goals; the winner is in the source cell.
5. 1914-15 RSSSF spellings Airdrie, Hearts, Morton, Hamilton Ac are read as Airdrieonians, Heart of Midlothian, Greenock Morton, Hamilton Academical (the table lists them in full).

## Club ids
Reused: all Division One clubs (`ayr-united` for the 1913+ club, staged record); `bohemians`, `belfast-celtic`, `cliftonville`, `distillery`, `linfield`, `glentoran`, `shelbourne`, `dublin-university`, `freebooters`, `cameron-highlanders`, `st-jamess-gate` (founded 1902). No record, slug of the printed name (none created): `derry-celtic`, `royal-irish-regiment`, `reginald`, `stevenston-united` (not linked to `stevenston-thistle`), `cork-celtic-1905` (the staged `cork-celtic` is the 1959 club; the page's link is not read as the same side).

## Next
1. Scottish Cup 1913-14 rounds 1-3 (RSSSF has no season page; a club history site could give them).
2. Scottish Division Two 1913-15 and Division One dates for 1913-14.
3. Irish League dates (club season pages) and Irish Cup early-round dates; Irish cup 1910-11 onward.

## Fold (R-546, 2026-12-04)
- `incoming/R-546/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
