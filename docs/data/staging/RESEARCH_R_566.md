# R-566 research: wartime 1916-17, 1917-18, 1918-19 (Pack D)

Branch `ws/R-R-566`, 2026-12-04. Method of R-563. Files: `docs/data/wartime_tables_<s>.csv` (104 / 97 / 110 rows), `scottish_results_<s>.csv` (380 / 306 / 306), `irish_results_<s>.csv` (30 each); here `seasons/<s>/season.json` (13 / 13 / 15 editions) + `history.json`, `competitions.json` (10 new), `clubs.json` (2), `era/events.json` (21). Tests: `tools/data/test_r566_wartime.py` (10).

## Sources (fetch tool only)
- RSSSF `rsssf.org/tablese/eng17.html`, `eng18.html`, `eng19.html` (Kungler): Lancashire and Midland Sections principal + subsidiary groups A-D, London Combination, 1918-19 Midland and Northern Victory Leagues, Championship Finals. Tables only, no results grids, no dates. The 1918/19 page failed a first summarising read; re-read in two halves.
- Wikipedia raw wikitext "1916-17 / 1917-18 / 1918-19 Scottish Football League" (grid `match_X_Y`, W D L GF GA table, no played/points) and "... Belfast & District League" (grid + table; 1918-19 play-off box with date).
- Wikipedia "Victory Internationals", "1919-20 Football League" (13 Jan 1919), "1917-18 / 1918-19 in English football" (champions, no dates). footballandthefirstworldwar.org domestic page returned no article text; no Wikipedia pages for Scotswood or the Victory Leagues (404).

## Table checks (in code)
- All English tables: P = W+D+L, Pts = 2W+D, total goals for = against, wins = losses: pass, except London Combination 1917-18 (GF 663, GA 666): kept as printed. RSSSF prints Fulham `75;60` (semicolon, read 75:60) and `Queens Rark Rangers 20:48` (re-read twice, same text; the 3-goal gap is not assigned to any row). Noted in the CSV rows; `pack_ready.table_problems` now skips only the goals-total check when a row note says "goals do not balance".
- Scottish: grids of 380 / 306 / 306 matches reproduce every printed row (W D L GF GA) of 20 / 18 / 18 clubs exactly (Morton is `MOR` in the grid, `GMO` in the table). Played and points computed (page prints none); template position overrides noted per row.
- Belfast and District: 1916-17 and 1918-19 grids reproduce the printed table exactly. 1917-18: Linfield (printed 8-2-0, 30-5; grid 7-2-1, 25-6) and Glenavon (printed 2-0-8, 5-30; grid 3-0-7, 6-25) disagree (cell Glenavon 2-0 Linfield re-read raw, same text; page says 87 goals, grid has 83). Kept as printed, noted in the rows.
- RSSSF level pairs: 1917-18 Lancashire Stoke / Liverpool 48 (order as printed; goal average not printed); Midland Birmingham / Hull 34.

## Ids
Port Vale = `burslem-port-vale` (staged, same club), Southport Vulcan (1918-19) = `southport-central` (staged nameHistory 1918), Clydebank = `clydebank`, Birmingham `small-heath`, Manchester City `ardwick`, United `newton-heath`, Arsenal `royal-arsenal`, The Wednesday `sheffield-wednesday`. New: `scotswood`, `darlington-forge` (table-only; no page ties a town; not linked to `darlington`). Competitions: eight subsidiary-group competitions (Lancashire/Midland A-D; groups replaced the 1915-16 North/South divisions), `midland-victory-league`, `northern-victory-league`; the rest reuse R-563 ids.

## Events and history
Events: 15 table events (Lancashire, Midland, London, Victory Leagues 1918-19, Scottish, Belfast per season; season-dated), 4 Victory Internationals of spring 1919 (22 Mar, 19 and 26 Apr, 3 May; day-dated), the 16 April 1919 Belfast and District play-off (Belfast Celtic 1-0 Linfield, 14,000). Existing events left alone (regional champions, Celtic/Rangers champions, Irish Cup finals, 10 Mar 1919 expansion, Irish League resumes, 11 Nov 1918 summary). History: one row per tournament (year only), two Championship Finals, 13 Jan 1919 discussion of expansion (low), Victory Internationals, the play-off.

## Gaps / next
- No free page read prints a dated football decision tied to the 11 Nov 1918 armistice, the League's plan for 1918-19 or a "Victory Cup"; none staged (Wikipedia 1917-18 and 1918-19 in English football print no dates).
- Scottish and Belfast grids have no dates or crowds; section results, players' pay, guest players, Gold Cup / City Cup, London Combination subsidiary tournaments 1916-17..1918-19 not read.
- Two wartime clubs (Scotswood, Darlington Forge) lack towns; Scottish squads for the three seasons not started.

## Fold (R-566, 2026-12-04)
- `incoming/R-566/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `clubs.json`: 2 new, 0 identical, 0 differing, 0 squads unioned
- `competitions.json`: 10 new, 0 identical, 0 differing, 0 squads unioned
- `era/events.json`: 21 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1916-17/history.json`: 13 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1916-17/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1917-18/history.json`: 14 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1917-18/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1918-19/history.json`: 19 new, 0 identical, 0 differing, 0 squads unioned
- `seasons/1918-19/season.json`: 1 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
