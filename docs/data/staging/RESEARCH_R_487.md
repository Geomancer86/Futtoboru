# R-487: Scottish Division Two 1895-98 results; dates for undated 1897-98 Division One rows

## Part 1: Division Two 1895-96, 1896-97, 1897-98 results: NOT written (no free full source)
- stevesfootballstats.uk: `scottish_league_division_two_1895-96/1896-97/1897-98.html` and `scottish_league_1895-96.html` all 404 (redirect to a freeola error page). Its index pages (`scottish_league_football.html`, `scottish_league_champions_season_by_season.html`) link Division Two for 1893-94 and 1894-95 only.
- sfha.org.uk: certificate error (host not in cert altnames) = dead.
- Wikipedia `1895-96/1896-97/1897-98 Scottish Division Two` raw wikitext: table only, no results grid. RSSSF scot1896: Division Two final table only, no fixtures. londonhearts `scores/allg/1898.html`: season statistics only, no match list.
- Wikipedia Dumbarton 1897-98 page: Dumbarton had no league fixtures that season.
- Partick Thistle Archive (ptearlyyears.net): season pages carry only the final table, but each season links a spreadsheet `http://ptearlyyears.net/<season>.xls` with every Thistle match (date, opponent, home = upper case, score Thistle first, scorers, crowd). Available for 1895-96 and 1896-97 (Thistle in Division Two, 18 league games each) and 1897-98. That is one club of ten, so no partial Division Two file was written.
- NEXT idea: write the Thistle Division Two rows 1895-97 as a clearly marked partial file if the PM wants one; look for equivalent per-club archives (Kilmarnock, Motherwell, Airdrieonians, Leith, Abercorn) - none found by search.
- Division Two 1895-98 therefore has no results CSV; staged table events unchanged.

## Part 2: `docs/data/scottish_results_1897-98.csv` (Division One)
Sources (fetched this session; page text transcribed by the fetch tool, spreadsheet parsed in code):
- Wikipedia "1897-98 Hibernian F.C. season" and "1897-98 Dundee F.C. season" (18 league rows each: date, venue, score, crowd).
- Partick Thistle Archive spreadsheet http://ptearlyyears.net/1897-98.xls (18 league rows, parsed with xlrd).

Method: a row is filled only where home, away and both goals match the CSV row exactly. Existing dates were never overwritten (no date conflict arose: every page date agreed with the other pages and with already-dated rows). Crowds were filled only when the cell was empty; existing crowds kept where a page differs (listed below). The source URL is appended as `date:<url>`.
Check in code: all 90 rows keep home/away/goals; only date (empty to filled), attendance (empty to filled) and source (appended) changed.

Result: 31 of 43 undated rows dated (Hibernian, Dundee, Partick Thistle games), 29 empty crowds filled; 12 rows still undated.
- Still undated (no source: Wikipedia season pages for St Mirren, St Bernard's, Third Lanark, Clyde, Partick return 404): Clyde-St Bernard's 4-2, Clyde-St Mirren 2-3, Clyde-Third Lanark 1-1, St Bernard's-Clyde 3-1, St Bernard's-St Mirren 1-2, St Bernard's-Third Lanark 1-3, St Mirren-Clyde 4-0, St Mirren-St Bernard's 7-2, St Mirren-Third Lanark 0-1, Third Lanark-Clyde 6-1, Third Lanark-St Bernard's 6-0, Third Lanark-St Mirren 2-0.
- Crowd differences, CSV value kept (page figure in brackets): Hibernian-Partick 6000 (Thistle archive 5000), Partick-Hibernian 3000 (5000), Partick-Dundee 2500 (4000), Dundee-Partick 4000 (6000), Hearts-Dundee 4500 (Dundee page 7000), Celtic-Dundee 7000 (6000), Dundee-Rangers 11000 (10000), Hearts-Partick 2000 (6000), Celtic-Partick 4500 (6000). Dates agreed in all of them.
- Score conflict: Wikipedia "1897-98 Rangers F.C. season" prints Rangers 7-1 Partick Thistle (3 Jan 1898, 4,000); the CSV (Wikipedia League page grid) and the Thistle spreadsheet both say 6-1. CSV kept at 6-1; date 1898-01-03 and crowd 4000 taken (Rangers page and Thistle archive agree on both).

## Fold (R-487, 2026-12-03)
- `incoming/R-487/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- No conflicts.
