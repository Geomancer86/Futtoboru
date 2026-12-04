# R-513 (PACK B): Scottish League results 1898-99..1904-05

## Results files (`docs/data/scottish_results_<season>.csv`, Division One, home team first)
| File | Rows | Dated | Source |
|---|---|---|---|
| 1898-99 | 90 | 17 | Wikipedia Division One grid; 17 dates (and crowds) from the Rangers season page |
| 1899-1900 | 90 | 90 | RSSSF scot1900 (the page prints no year; Aug-Dec 1899, Jan-Mar 1900) |
| 1900-01 | 110 | 110 | RSSSF scot1901 (11 clubs) |
| 1901-02 | 90 | 90 | RSSSF scot1902 |
| 1902-03 | 132 | 132 | RSSSF scot1903 (12 clubs) |
| 1903-04 | 182 | 182 | RSSSF scot1904 (14 clubs) |
| 1904-05 | 182 | 182 | RSSSF scot1905 |
Club ids from `clubs.json` (rangers, celtic, heart-of-midlothian, hibernian, st-mirren, third-lanark, clyde, st-bernards, partick-thistle, dundee, kilmarnock, queens-park, greenock-morton, motherwell, port-glasgow-athletic, airdrieonians); no clubs created. Playoffs (St Mirren v St Bernard's 7 Apr 1900, Celtic v Rangers 6 May 1905) are not table matches and are left out.

## Table checks (in code, each division's results against its printed table: W D L GF GA Pts per club)
1898-99, 1899-1900, 1900-01, 1902-03, 1904-05 reproduce exactly. Conflicts kept as printed:
- 1898-99: the Wikipedia grid prints Rangers 10-1 Hibernian; the same page's table (Rangers GA 18, Hibernian GF 42) and the Rangers season page (24 Dec 1898) print 10-0. The CSV has 10-0. The Rangers page also prints Dundee 9-0 (17 Dec) against the grid's 7-0 (the table fits 7-0); that row stays at 7-0, undated.
- 1901-02: the RSSSF match list differs from its table for Celtic, Hibernian, Kilmarnock and Morton (Celtic v Hibernian 14 Dec prints 2-1 but its scorers list is 2-2; Kilmarnock 2-0 Morton 14 Sep). Match scores kept as printed.
- 1903-04: the RSSSF list has three pairs with the same home side twice (Kilmarnock v Motherwell, Morton v Rangers, Queen's Park v Hibernian: re-fetched, the page prints them so) and Dundee and Kilmarnock each one goal fewer for and against than the table. Kept as printed.

## Division Two
No free full source: Wikipedia's Division Two pages print the table only, RSSSF scot1899..1905 print Division One only, stevesfootballstats has no 1898-1905 pages (404). No `_second.csv` written.

## Staged events
`era/events.json`: 7 events `press-<year>-scottish-league-tables-<season>` (1898-99..1904-05), both divisions, rows checked in code (P = W+D+L, Pts = 2W+D, wins = losses, goals for = goals against). Printed adjustments: Albion Rovers 2 points deducted 1903-04 (Division Two); 1902-03 Division Two prints 464 goals for and 474 against (kept).

## Method note
Pages were read through the fetch tool's summariser, which cannot copy long lists verbatim; every season was therefore re-added in code against the printed table, and one match list was re-fetched for the pairs that failed.

## Next
Division Two results 1895-1905 (no free source found); dates for the 73 undated 1898-99 rows (other clubs' season pages).

## Fold (R-513, 2026-12-04)
- `incoming/R-513/` folded into the top-level staging files by `tools/data/staging.py fold`; the folder is gone.
- `era/events.json`: 7 new, 0 identical, 0 differing, 0 squads unioned
- No conflicts.
