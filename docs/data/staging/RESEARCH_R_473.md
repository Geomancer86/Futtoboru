# R-473 Irish League results 1890-91 to 1892-93

Files: `docs/data/irish_results_1890-91.csv` (49 rows), `_1891-92.csv` (65), `_1892-93.csv` (26). Columns as results_*.csv.
Club ids are the staged ids (`belfast-ymca`, `lancashire-fusiliers`, `derry-olympic`, ...); `linfield` is a core id. Every club has a record, no slugs.

## Sources
- Wikipedia season pages "1890-91 / 1891-92 / 1892-93 Irish League" (results grids), read from the raw wikitext (`action=raw`, sports-results template, one `match_HOME_AWAY=score` per cell; the rendered page and the wikitext differ in some cells, the wikitext was used). The grids credit the Irish League Archive.
- RSSSF: https://www.rsssf.org/tablesn/nilhist.html has only the final tables of the three seasons, no fixture lists. No dated Irish League season page was found on RSSSF (the guessed `tablesi/...` and `tablesn/nirl18xx` URLs are 404, the directory index is 403). So the Scottish method (RSSSF dated list) is not available for Ireland.
- irishleaguearchive.org (results and tables pages): season data is loaded by script, the fetched pages have no rows. Dead for this lane.
- Result: every row is UNDATED (date and attendance empty). No match date is printed on the season pages (only season start/end).

## What is in the CSV
Only played matches (the printed score). Not in the CSV, kept in code for the table check: unplayed or awarded fixtures (grid cells marked "not played" / "rated as goalless home or away win"): 1890-91 7 awarded goalless wins (Distillery v Milford, Glentoran v Ulster, Oldpark v Clarence, Clarence v Milford, Milford v Cliftonville/Oldpark/Clarence); 1891-92 9 awarded goalless wins (Lancashire Fusiliers v Oldpark, Ulster v Ligoniel, Distillery v Lancashire Fusiliers, Milltown v Cliftonville, Milltown v Oldpark, Ligoniel v Oldpark, Oldpark v Cliftonville/Milltown/YMCA) plus 14 'not played, no rating' cells and Lancashire Fusiliers v Distillery (0-0 point note); 1892-93 4 (Derry Olympic's four).
Row orientation: grid row team = home.

## Check in code (P, W, D, L, GF, GA, Pts against the staged `press-189x-irish-league-table-*` events)
Method: sum the CSV rows, count each awarded fixture as a played goalless win to the opponent (as the staged tables do), apply Distillery 1891-92 -2.
- 1892-93: all 6 clubs reproduce the table exactly.
- 1890-91: Linfield, Cliftonville, Clarence, Milford, Oldpark reproduce fully; W/D/L/points reproduce for all 8. Goal mismatches: Ulster GA 37 (table 39), Distillery GF 45 (46), Glentoran GF 38 (39).
- 1891-92: 8 of 10 reproduce, including Distillery 10 P 7-0-3 40-17 12 pts (with -2), Lancashire Fusiliers 24 pts (the 2-point awarded win counted), YMCA 9 P 1 pt, Linfield P17. Mismatches: Glentoran GF 80 (table 81), Ulster GA 33 (34).
- The Lancashire Fusiliers v Distillery "not played, both a point" (printed in the grid note) is NOT in the table (LAN 24 pts = 11 W + 2 D); the table ignores it. Distillery pts 12 = 14 - 2 as printed.
- Ligoniel v Cliftonville 1891-92: the grid prints 2-2 but its note says "not played, a 0-0 point each"; the printed table counts it as a played 2-2 draw (Ligoniel P16 D1 24-72, Cliftonville D4). Kept as 2-2.

## Conflicts (kept as in the grid; nothing inferred)
1. 1890-91: table goals exceed the grid for three clubs (Ulster GA +2, Distillery GF +1, Glentoran GF +1). Consistent with one grid cell each being short one goal (candidates: Distillery v Ulster 3-5, Ulster v Glentoran 5-2, others), but no source decides. Needs the Irish League Archive or a press report.
2. 1891-92: Glentoran GF +1 / Ulster GA +1 in the table (candidate cell Ulster v Glentoran 7-0, unresolved).
3. 1892-93 and 1890-91 awarded fixtures: the table counts them as played goalless results; the CSV omits them.
4. The 1891-92 staged event lists the Cliftonville v Glentoran draw as "registered 1-1, both a point"; the grid has Cliftonville 1-1 Glentoran and Glentoran 4-4 Cliftonville, both played. Only the 1-1 is noted as odd; not resolved.

## Next
- Date the rows from per-club season pages (Linfield, Glentoran, Cliftonville, Distillery on Wikipedia/clubs' archives) or a Belfast press archive that the fetch tool can read.
- Resolve the three goal conflicts with the Irish League Archive per-match pages when the fetch tool can reach them.

## Fold (R-473, 2026-12-03)
- `incoming/R-473/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
