# R-470 Scottish League results 1890-91 to 1892-93

Files: `docs/data/scottish_results_1890-91.csv` (91 rows), `_1891-92.csv` (132), `_1892-93.csv` (90). Columns as results_*.csv.
Club ids are the staged ids (`third-lanark` for "3rd LRV", `heart-of-midlothian`, ...).

## Sources
- Wikipedia season pages (results grids): 1890-91, 1891-92, 1892-93 Scottish Football League. Grids have NO dates or attendances.
- Dates/crowds only where the page text prints them: 1892-04-23 Dumbarton 1-0 Celtic (about 12,000, Boghead); 1892-05-07 Abercorn 1-1 Dumbarton (title-deciding, date from the page); 1891-05-21 Dumbarton 2-2 Rangers play-off (10,000, Cathkin Park; extra row, not a league fixture, left out of the table check). All other rows are undated (date empty), per the never-infer rule.
- londonhearts.com: only per-match pages `scores/games/<YYYYMMDD>1.html` for Hearts games; no index of the three seasons was found from the home page, so no dates were filled. RSSSF, Celtic and Rangers season pages were not reached. Next: date every row from per-club season pages (Hearts, Celtic, Rangers, Dumbarton) and RSSSF.

## Check in code (every row of the staged tables: P, W, D, L, GF, GA, Pts)
- 1890-91: all 10 clubs match on P/W/D/L/GF/GA. Pts: Celtic, 3rd LRV, Cowlairs are each 4 below 2W+D, exactly the printed 4-point deductions; the other 7 match. The play-off 2-2 is as printed.
- 1891-92: 10 clubs match. MISMATCH Abercorn and St Mirren: the grid gives Abercorn 5W 5D 12L 43-61 (15 pts) and St Mirren 6W 5D 11L 45-58 (17 pts); the staged (printed) table says Abercorn 6W 5D 11L 45-59 (17) and St Mirren 5W 5D 12L 43-60 (15). One Abercorn v St Mirren result (grid: Abercorn 1-1 at home, St Mirren 2-1 at home) seems to differ between grid and table; not resolved (needs a third source such as RSSSF).
- 1892-93: 8 clubs match. MISMATCH Third Lanark GA 40 (table 39) and Clyde GF 26 (table 25): the grid cell Third Lanark 4-1 Clyde probably reads 4-0 in the table; W/D/L and points agree. Kept as in the grid.
- Fixture counts are complete: 90 / 132 / 90.

## Conflicts list
1. 1891-92 Abercorn/St Mirren grid vs table.
2. 1892-93 Third Lanark v Clyde one goal.

## Fold (R-470, 2026-12-03)
- `incoming/R-470/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
